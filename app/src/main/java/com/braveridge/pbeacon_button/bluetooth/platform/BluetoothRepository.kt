package com.braveridge.pbeacon_button.bluetooth.platform

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanSettings
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import com.braveridge.pbeacon_button.shared.model.BeaconField
import com.braveridge.pbeacon_button.shared.model.BeaconScanDevice
import com.braveridge.pbeacon_button.shared.model.BleCandidate
import com.braveridge.pbeacon_button.shared.model.CharacteristicUUID
import com.braveridge.pbeacon_button.shared.model.ConnectionPhase
import com.braveridge.pbeacon_button.shared.model.FoundIBeacon
import com.braveridge.pbeacon_button.shared.model.GattConfig
import com.braveridge.pbeacon_button.shared.model.beaconIdentityMajor
import com.braveridge.pbeacon_button.shared.persistence.AppPreferences
import com.braveridge.pbeacon_button.shared.support.TxPowerMapper
import com.braveridge.pbeacon_button.shared.support.hexToBytes
import com.braveridge.pbeacon_button.shared.support.isTargetBeaconLocalName
import com.braveridge.pbeacon_button.shared.support.littleEndian
import com.braveridge.pbeacon_button.shared.support.parseIBeacon
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

class BluetoothRepository(
    private val context: Context,
    private val preferences: AppPreferences
) {
    private companion object {
        const val CONNECT_TAG = "CONNECTLOG"
        const val FW_TAG = "FWLOG"
    }

    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val scanner get() = bluetoothManager.adapter?.bluetoothLeScanner
    private var gatt: BluetoothGatt? = null
    private val characteristicMap = mutableMapOf<UUID, BluetoothGattCharacteristic>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val readQueue = ArrayDeque<BluetoothGattCharacteristic>()
    private var readInFlight = false
    private data class PendingWrite(val uuid: UUID, val data: ByteArray, val label: String, val disconnectAfter: Boolean = false)
    private val writeQueue = ArrayDeque<PendingWrite>()
    private var activeWrite: PendingWrite? = null

    val foundBeacons = mutableStateListOf<FoundIBeacon>()
    val candidates = mutableStateListOf<BleCandidate>()
    val scanning = mutableStateOf(false)
    val scanStatus = mutableStateOf("Scan停止中")
    val connectionState = mutableStateOf("未接続")
    val connectionPhase = mutableStateOf(ConnectionPhase.Idle)
    val connectionReady = mutableStateOf(false)
    val connectionError = mutableStateOf<String?>(null)
    val connectedName = mutableStateOf("")
    val connectedAddress = mutableStateOf("")
    val gattConfig = mutableStateOf(GattConfig())
    val writeBusy = mutableStateOf(false)
    val writeStatus = mutableStateOf<String?>(null)
    val writeQueueCount = mutableStateOf(0)

    fun startScan() {
        if (scanning.value) return
        if (!canScan()) {
            scanStatus.value = "Bluetooth Scan権限がありません"
            return
        }
        if (scanner == null) {
            scanStatus.value = "Bluetooth LE Scannerを開始できません。BluetoothがOFFの可能性があります"
            return
        }
        foundBeacons.clear()
        candidates.clear()
        startLowLatencyScan()
        scanning.value = true
        scanStatus.value = "Scanning..."
    }

    fun stopScan() {
        if (!scanning.value) return
        if (canScan()) scanner?.stopScan(scanCallback)
        scanning.value = false
        scanStatus.value = "Scan停止中"
    }

    fun toggleScan() {
        if (scanning.value) stopScan() else startScan()
    }

    fun scanDevices(searchText: String, showUnregistered: Boolean = true): List<BeaconScanDevice> {
        val keyword = searchText.lowercase()
        val now = SystemClock.elapsedRealtime()
        val liveCandidates = candidates.filter { now - it.lastSeen < 10_000 }
        val liveBeacons = foundBeacons.filter { now - it.lastSeen < 10_000 }
        val beaconDevices = liveBeacons.mapNotNull { beacon ->
            val candidate = liveCandidates.firstOrNull { it.address == beacon.address } ?: return@mapNotNull null
            BeaconScanDevice(candidate, beacon, null, false)
        }
        val beaconAddresses = beaconDevices.map { it.candidate.address }.toSet()
        val candidateOnlyDevices = liveCandidates
            .filterNot { it.address in beaconAddresses }
            .map { candidate ->
                BeaconScanDevice(candidate, null, null, false)
        }
        return (beaconDevices + candidateOnlyDevices)
            .distinctBy { it.candidate.address }
            .filter { showUnregistered || it.isRegistered }
            .filter {
                keyword.isBlank() ||
                    it.candidate.name.lowercase().contains(keyword) ||
                    it.candidate.address.lowercase().contains(keyword) ||
                    it.registeredName?.lowercase()?.contains(keyword) == true ||
                    it.beacon?.uuid?.lowercase()?.contains(keyword) == true ||
                    it.beacon?.major?.toString()?.contains(keyword) == true ||
                    it.beacon?.minor?.toString()?.contains(keyword) == true
            }
            .sortedWith(
                compareByDescending<BeaconScanDevice> { it.beacon != null }
                    .thenByDescending { it.candidate.rssi }
            )
    }

    fun connect(candidate: BleCandidate, pincode: String) {
        Log.d(
            CONNECT_TAG,
            "connect requested address=${candidate.address} name=${candidate.name} rssi=${candidate.rssi} canConnect=${canConnect()} adapterState=${bluetoothManager.adapter?.state} currentGatt=${gatt != null}"
        )
        if (!canConnect()) {
            connectionPhase.value = ConnectionPhase.Failed
            connectionError.value = "Bluetooth Connect権限がありません"
            Log.w(CONNECT_TAG, "connect blocked: missing BLUETOOTH_CONNECT permission")
            return
        }
        stopScan()
        Log.d(CONNECT_TAG, "scan stopped before connect")
        disconnect(closeOnly = true)
        Log.d(CONNECT_TAG, "previous gatt closed")
        pendingPincode = pincode
        gattConfig.value = gattConfig.value.copy(pincode = pincode.uppercase())
        connectionReady.value = false
        connectionError.value = null
        connectionPhase.value = ConnectionPhase.Connecting
        connectionState.value = "接続中"
        connectedName.value = candidate.name
        connectedAddress.value = candidate.address
        val device = bluetoothManager.adapter?.getRemoteDevice(candidate.address) ?: run {
            connectionPhase.value = ConnectionPhase.Failed
            connectionError.value = "BluetoothDeviceを取得できません"
            Log.e(CONNECT_TAG, "connect failed: getRemoteDevice returned null")
            return
        }
        gatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, gattCallback)
        }
        Log.d(CONNECT_TAG, "connectGatt invoked deviceAddress=${device.address}")
    }

    fun disconnect() {
        disconnect(closeOnly = false)
    }

    private fun disconnect(closeOnly: Boolean) {
        Log.d(CONNECT_TAG, "disconnect closeOnly=$closeOnly canConnect=${canConnect()} gatt=${gatt != null}")
        if (!canConnect()) return
        readQueue.clear()
        readInFlight = false
        clearWriteQueue()
        gatt?.disconnect()
        gatt?.close()
        gatt = null
        if (!closeOnly) {
            connectionPhase.value = ConnectionPhase.Idle
            connectionReady.value = false
            connectionState.value = "未接続"
        }
    }

    fun readAll() {
        val bluetoothGatt = gatt ?: return
        if (!canConnect()) return
        readQueue.clear()
        val priority = setOf(CharacteristicUUID.FwVersion.uuid, CharacteristicUUID.BvDeviceId.uuid)
        val fwCharacteristic = characteristicMap[CharacteristicUUID.FwVersion.uuid]
        Log.d(
            FW_TAG,
            "readAll requested fwUuid=${CharacteristicUUID.FwVersion.uuid} exists=${fwCharacteristic != null} properties=${fwCharacteristic?.properties} mapSize=${characteristicMap.size}"
        )
        readQueue.addAll(characteristicMap.values
            .filter { it.properties and BluetoothGattCharacteristic.PROPERTY_READ != 0 }
            .sortedWith(
                compareBy<BluetoothGattCharacteristic> { if (it.uuid in priority) 0 else 1 }
                    .thenBy { it.uuid.toString() }
            ))
        readInFlight = false
        Log.d(FW_TAG, "readAll queueContainsFw=${readQueue.any { it.uuid == CharacteristicUUID.FwVersion.uuid }} queueSize=${readQueue.size}")
        Log.d(CONNECT_TAG, "readAll queued count=${readQueue.size}")
        readNext(bluetoothGatt)
    }

    fun register() {
        Log.d(CONNECT_TAG, "register write requested")
        enqueueWrite(CharacteristicUUID.Register.uuid, byteArrayOf(0x01), "登録", disconnectAfter = true)
    }

    fun writeField(field: BeaconField, value: String) {
        val uuid = when (field.key) {
            "uuid0" -> CharacteristicUUID.Beacon0Uuid.uuid
            "major0" -> CharacteristicUUID.Beacon0Major.uuid
            "minor0" -> CharacteristicUUID.Beacon0Minor.uuid
            "uuid1" -> CharacteristicUUID.Beacon1Uuid.uuid
            "major1" -> CharacteristicUUID.Beacon1Major.uuid
            "minor1" -> CharacteristicUUID.Beacon1Minor.uuid
            "uuid2" -> CharacteristicUUID.Beacon2Uuid.uuid
            "major2" -> CharacteristicUUID.Beacon2Major.uuid
            "minor2" -> CharacteristicUUID.Beacon2Minor.uuid
            BeaconField.Interval.key -> CharacteristicUUID.AdInterval.uuid
            BeaconField.Time.key -> CharacteristicUUID.AdSendTime.uuid
            BeaconField.Power.key -> CharacteristicUUID.TxPower.uuid
            BeaconField.Pincode.key -> CharacteristicUUID.PincodeSetting.uuid
            else -> null
        } ?: return
        val data = when (field) {
            BeaconField.Interval -> value.toIntOrNull()?.littleEndian(2) ?: return
            BeaconField.Time -> value.toIntOrNull()?.littleEndian(4) ?: return
            BeaconField.Pincode -> pincodeLittleEndianBytes(value) ?: return
            BeaconField.Power -> TxPowerMapper.rawBle(value).hexToBytes()
            else -> {
                val normalized = when {
                    field.isUuid -> value.replace("-", "")
                    field.isMajor || field.isMinor -> value.toIntOrNull()?.toString(16)?.padStart(4, '0') ?: value
                    else -> value
                }
                normalized.hexToBytes()
            }
        }
        Log.d(CONNECT_TAG, "writeField field=${field.key} uuid=$uuid bytes=${data.size}")
        enqueueWrite(uuid, data, field.title)
    }

    private var pendingPincode: String = preferences.pincodeOrInitial()

    private fun startLowLatencyScan() {
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setReportDelay(0)
            .build()
        scanner?.startScan(null, settings, scanCallback)
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) = handleScan(result)
        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            results.forEach(::handleScan)
        }
        override fun onScanFailed(errorCode: Int) {
            scanning.value = false
            scanStatus.value = "Scan開始に失敗しました(error=$errorCode)"
        }
    }

    private fun handleScan(result: ScanResult) {
        val localName = result.scanRecord?.deviceName
        if (!isTargetBeaconLocalName(localName)) return

        parseIBeacon(result)?.let { beacon ->
            foundBeacons.removeAll { it.uuid == beacon.uuid && it.major.beaconIdentityMajor == beacon.major.beaconIdentityMajor && it.minor == beacon.minor }
            foundBeacons += beacon
        }

        val item = BleCandidate(result.device.address, localName ?: "Unknown", result.rssi, SystemClock.elapsedRealtime())
        candidates.removeAll { it.address == item.address }
        candidates += item
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            Log.d(CONNECT_TAG, "onConnectionStateChange status=$status newState=$newState device=${gatt.device?.address}")
            if (newState == BluetoothAdapter.STATE_CONNECTED) {
                connectionPhase.value = ConnectionPhase.DiscoveringServices
                connectionState.value = "サービス探索中"
                gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH)
                Log.d(CONNECT_TAG, "connected; requested high priority; discoverServices scheduled after 500ms")
                mainHandler.postDelayed({ gatt.discoverServices() }, 500)
            } else {
                connectionPhase.value = if (connectionReady.value) ConnectionPhase.Idle else ConnectionPhase.Failed
                connectionReady.value = false
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    connectionError.value = "接続に失敗しました(status=$status)"
                    Log.e(CONNECT_TAG, "connection failed/disconnected status=$status")
                }
                connectionState.value = "未接続"
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            Log.d(CONNECT_TAG, "onServicesDiscovered status=$status serviceCount=${gatt.services?.size ?: 0}")
            if (status != BluetoothGatt.GATT_SUCCESS) {
                connectionPhase.value = ConnectionPhase.Failed
                connectionError.value = "サービス探索に失敗しました(status=$status)"
                Log.e(CONNECT_TAG, "service discovery failed status=$status")
                return
            }
            characteristicMap.clear()
            gatt.services.forEach { service ->
                Log.d(CONNECT_TAG, "service uuid=${service.uuid} characteristicCount=${service.characteristics?.size ?: 0}")
                service.characteristics.forEach { characteristicMap[it.uuid] = it }
                service.characteristics.forEach { characteristic ->
                    Log.d(CONNECT_TAG, "characteristic uuid=${characteristic.uuid} properties=${characteristic.properties}")
                    if (characteristic.uuid == CharacteristicUUID.FwVersion.uuid) {
                        Log.d(FW_TAG, "FW characteristic discovered service=${service.uuid} uuid=${characteristic.uuid} properties=${characteristic.properties}")
                    }
                }
            }
            Log.d(FW_TAG, "services discovered fwExists=${characteristicMap.containsKey(CharacteristicUUID.FwVersion.uuid)} mapSize=${characteristicMap.size}")
            connectionPhase.value = ConnectionPhase.SendingPincode
            connectionState.value = "Pincode送信中"
            Log.d(CONNECT_TAG, "characteristicMap size=${characteristicMap.size}; writing pincode uuid=${CharacteristicUUID.PincodeInput.uuid}")
            val pinBytes = pincodeLittleEndianBytes(pendingPincode)
            if (pinBytes == null) {
                connectionPhase.value = ConnectionPhase.Failed
                connectionError.value = "Pincodeの形式が不正です"
                Log.e(CONNECT_TAG, "pincode parse failed value=$pendingPincode")
                return
            }
            Log.d(CONNECT_TAG, "pincode bytes littleEndian=${pinBytes.toHexString()}")
            if (!writeGatt(CharacteristicUUID.PincodeInput.uuid, pinBytes)) {
                connectionPhase.value = ConnectionPhase.Failed
                connectionError.value = "Pincode書き込みを開始できません"
                Log.w(CONNECT_TAG, "pincode characteristic write could not start")
            }
        }

        override fun onCharacteristicWrite(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            Log.d(CONNECT_TAG, "onCharacteristicWrite uuid=${characteristic.uuid} status=$status")
            if (characteristic.uuid == CharacteristicUUID.PincodeInput.uuid) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    beginInitialRead()
                } else {
                    connectionPhase.value = ConnectionPhase.Failed
                    connectionError.value = "Pincode書き込みに失敗しました(status=$status)"
                    Log.e(CONNECT_TAG, "pincode write failed status=$status")
                }
            } else {
                completeQueuedWrite(characteristic.uuid, status)
            }
        }

        override fun onCharacteristicRead(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray, status: Int) {
            Log.d(CONNECT_TAG, "onCharacteristicRead uuid=${characteristic.uuid} status=$status bytes=${value.size}")
            if (status == BluetoothGatt.GATT_SUCCESS) applyGattValue(characteristic.uuid, value)
            readInFlight = false
            readNext(gatt)
        }

        @Suppress("DEPRECATION")
        @Deprecated("Deprecated in Android API")
        override fun onCharacteristicRead(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            Log.d(CONNECT_TAG, "onCharacteristicRead(deprecated) uuid=${characteristic.uuid} status=$status bytes=${characteristic.value?.size ?: 0}")
            if (status == BluetoothGatt.GATT_SUCCESS) applyGattValue(characteristic.uuid, characteristic.value ?: ByteArray(0))
            readInFlight = false
            readNext(gatt)
        }
    }

    private fun beginInitialRead() {
        Log.d(CONNECT_TAG, "beginInitialRead")
        connectionPhase.value = ConnectionPhase.ReadingInitialConfig
        connectionState.value = "設定読み込み中"
        readAll()
    }

    private fun readNext(bluetoothGatt: BluetoothGatt) {
        if (readInFlight) return
        val next = readQueue.removeFirstOrNull()
        if (next == null) {
            if (connectionPhase.value == ConnectionPhase.ReadingInitialConfig) {
                connectionPhase.value = ConnectionPhase.Ready
                connectionReady.value = true
                connectionState.value = "接続済み"
                Log.d(CONNECT_TAG, "initial read completed; connection ready")
            }
            return
        }
        readInFlight = true
        Log.d(CONNECT_TAG, "readNext uuid=${next.uuid} remaining=${readQueue.size}")
        if (next.uuid == CharacteristicUUID.FwVersion.uuid) {
            Log.d(FW_TAG, "readNext FW uuid=${next.uuid} properties=${next.properties} remaining=${readQueue.size}")
        }
        if (!bluetoothGatt.readCharacteristic(next)) {
            readInFlight = false
            Log.w(CONNECT_TAG, "readCharacteristic returned false uuid=${next.uuid}; retry after 80ms")
            if (next.uuid == CharacteristicUUID.FwVersion.uuid) {
                Log.w(FW_TAG, "readCharacteristic returned false for FW")
            }
            mainHandler.postDelayed({ readNext(bluetoothGatt) }, 80)
        }
    }

    private fun writeGatt(uuid: UUID, data: ByteArray): Boolean {
        val bluetoothGatt = gatt ?: run {
            Log.w(CONNECT_TAG, "writeGatt blocked: gatt is null uuid=$uuid")
            return false
        }
        if (!canConnect()) {
            Log.w(CONNECT_TAG, "writeGatt blocked: missing connect permission uuid=$uuid")
            return false
        }
        val characteristic = characteristicMap[uuid] ?: run {
            Log.w(CONNECT_TAG, "writeGatt blocked: characteristic missing uuid=$uuid mapSize=${characteristicMap.size}")
            return false
        }
        val writeType = if (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        }
        val started = writeCharacteristicCompat(bluetoothGatt, characteristic, data, writeType)
        Log.d(CONNECT_TAG, "writeGatt uuid=$uuid bytes=${data.size} value=${data.toHexString()} started=$started properties=${characteristic.properties} writeType=$writeType")
        return started
    }

    @Suppress("DEPRECATION")
    private fun writeCharacteristicCompat(
        bluetoothGatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        data: ByteArray,
        writeType: Int
    ): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            bluetoothGatt.writeCharacteristic(characteristic, data, writeType) == BluetoothStatusCodes.SUCCESS
        } else {
            characteristic.writeType = writeType
            characteristic.value = data
            bluetoothGatt.writeCharacteristic(characteristic)
        }

    private fun enqueueWrite(uuid: UUID, data: ByteArray, label: String, disconnectAfter: Boolean = false) {
        writeQueue += PendingWrite(uuid, data, label, disconnectAfter)
        writeQueueCount.value = writeQueue.size + if (activeWrite != null) 1 else 0
        writeStatus.value = "${label}を書き込み待ちです"
        writeBusy.value = true
        processNextWrite()
    }

    private fun processNextWrite() {
        if (activeWrite != null) return
        val next = writeQueue.removeFirstOrNull() ?: run {
            writeBusy.value = false
            writeQueueCount.value = 0
            writeStatus.value = "書き込みが完了しました"
            return
        }
        activeWrite = next
        writeQueueCount.value = writeQueue.size + 1
        writeStatus.value = "${next.label}を書き込み中です"
        if (!writeGatt(next.uuid, next.data)) {
            activeWrite = null
            writeQueue.clear()
            writeQueueCount.value = 0
            writeBusy.value = false
            writeStatus.value = "${next.label}の書き込みを開始できませんでした"
        }
    }

    private fun completeQueuedWrite(uuid: UUID, status: Int) {
        val completed = activeWrite ?: return
        if (completed.uuid != uuid) {
            Log.w(CONNECT_TAG, "unexpected write callback uuid=$uuid active=${completed.uuid}")
        }
        activeWrite = null
        if (status != BluetoothGatt.GATT_SUCCESS) {
            writeQueue.clear()
            writeQueueCount.value = 0
            writeBusy.value = false
            writeStatus.value = "${completed.label}の書き込みに失敗しました(status=$status)"
            return
        }
        writeStatus.value = "${completed.label}を書き込みました"
        if (completed.disconnectAfter) {
            writeQueue.clear()
            writeQueueCount.value = 0
            writeBusy.value = false
            writeStatus.value = "書き込みが完了しました。切断します"
            disconnect()
            return
        }
        processNextWrite()
    }

    private fun clearWriteQueue() {
        writeQueue.clear()
        activeWrite = null
        writeQueueCount.value = 0
        writeBusy.value = false
    }

    private fun pincodeLittleEndianBytes(pin: String): ByteArray? {
        val value = pin.trim()
            .removePrefix("0x")
            .removePrefix("0X")
            .toUIntOrNull(16)
            ?: return null
        return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value.toInt()).array()
    }

    private fun ByteArray.toHexString(): String = joinToString("") { "%02X".format(it) }

    private fun applyGattValue(uuid: UUID, data: ByteArray) {
        fun hex() = data.joinToString("") { "%02x".format(it) }
        fun bigEndianDecimal() = hex().toLongOrNull(16)?.toString() ?: hex()

        val current = gattConfig.value
        val slots = current.beacon.slots.toMutableList()
        when (uuid) {
            CharacteristicUUID.Beacon0Uuid.uuid -> slots[0] = slots[0].copy(uuid = hex())
            CharacteristicUUID.Beacon0Major.uuid -> slots[0] = slots[0].copy(major = hex())
            CharacteristicUUID.Beacon0Minor.uuid -> slots[0] = slots[0].copy(minor = hex())
            CharacteristicUUID.Beacon1Uuid.uuid -> slots[1] = slots[1].copy(uuid = hex())
            CharacteristicUUID.Beacon1Major.uuid -> slots[1] = slots[1].copy(major = hex())
            CharacteristicUUID.Beacon1Minor.uuid -> slots[1] = slots[1].copy(minor = hex())
            CharacteristicUUID.Beacon2Uuid.uuid -> slots[2] = slots[2].copy(uuid = hex())
            CharacteristicUUID.Beacon2Major.uuid -> slots[2] = slots[2].copy(major = hex())
            CharacteristicUUID.Beacon2Minor.uuid -> slots[2] = slots[2].copy(minor = hex())
            CharacteristicUUID.AdInterval.uuid -> gattConfig.value = current.copy(beacon = current.beacon.copy(interval = bigEndianDecimal()))
            CharacteristicUUID.BleMode.uuid -> gattConfig.value = current.copy(beacon = current.beacon.copy(mode = hex()))
            CharacteristicUUID.AdSendTime.uuid -> gattConfig.value = current.copy(beacon = current.beacon.copy(time = bigEndianDecimal()))
            CharacteristicUUID.TxPower.uuid -> gattConfig.value = current.copy(beacon = current.beacon.copy(power = hex()))
            CharacteristicUUID.MeasuredPower.uuid -> gattConfig.value = current.copy(measuredPower = hex())
            CharacteristicUUID.BatteryThreshold.uuid -> gattConfig.value = current.copy(batteryThreshold = hex())
            CharacteristicUUID.FwVersion.uuid -> {
                val rawHex = hex()
                val version = parseFirmwareVersion(data)
                Log.d(FW_TAG, "apply FW bytes=${data.size} hex=$rawHex version=$version")
                gattConfig.value = current.copy(
                    fwVersion = version,
                    beacon = current.beacon.copy(version = version)
                )
            }
            CharacteristicUUID.BvDeviceId.uuid -> gattConfig.value = current.copy(bvDeviceId = hex())
        }
        if (uuid in setOf(
                CharacteristicUUID.Beacon0Uuid.uuid, CharacteristicUUID.Beacon0Major.uuid, CharacteristicUUID.Beacon0Minor.uuid,
                CharacteristicUUID.Beacon1Uuid.uuid, CharacteristicUUID.Beacon1Major.uuid, CharacteristicUUID.Beacon1Minor.uuid,
                CharacteristicUUID.Beacon2Uuid.uuid, CharacteristicUUID.Beacon2Major.uuid, CharacteristicUUID.Beacon2Minor.uuid
            )
        ) {
            gattConfig.value = gattConfig.value.copy(beacon = gattConfig.value.beacon.copy(slots = slots))
        }
    }

    private fun parseFirmwareVersion(data: ByteArray): String {
        if (data.size >= 3) {
            return "${data[0].toInt() and 0xff}.${data[1].toInt() and 0xff}.${data[2].toInt() and 0xff}"
        }
        val text = data.toString(Charsets.UTF_8).trim('\u0000', ' ', '\n', '\r')
        return text.ifBlank { data.toHexString() }
    }

    private fun canScan(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED

    private fun canConnect(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
}
