package com.braveridge.pbeacon_button.features.bluetooth

import com.braveridge.pbeacon_button.bluetooth.platform.BluetoothRepository
import com.braveridge.pbeacon_button.bluetooth.usecases.ConnectBeaconButtonUseCase
import com.braveridge.pbeacon_button.bluetooth.usecases.DisconnectBeaconButtonUseCase
import com.braveridge.pbeacon_button.bluetooth.usecases.ListScanDevicesUseCase
import com.braveridge.pbeacon_button.bluetooth.usecases.ReadConnectedConfigurationUseCase
import com.braveridge.pbeacon_button.bluetooth.usecases.RegisterPendingChangesUseCase
import com.braveridge.pbeacon_button.bluetooth.usecases.StartBleScanUseCase
import com.braveridge.pbeacon_button.bluetooth.usecases.WriteConnectedFieldUseCase
import com.braveridge.pbeacon_button.shared.model.BeaconField
import com.braveridge.pbeacon_button.shared.model.BleCandidate
import com.braveridge.pbeacon_button.shared.model.ConnectionPhase

class BluetoothViewModel(private val repository: BluetoothRepository) {
    val connectionReady = repository.connectionReady
    val connectionPhase = repository.connectionPhase
    val connectionState = repository.connectionState
    val connectionError = repository.connectionError
    val writeStatus = repository.writeStatus
    val scanning = repository.scanning
    val connectedName = repository.connectedName
    val gattConfig = repository.gattConfig

    private val startScan = StartBleScanUseCase(repository)
    private val connect = ConnectBeaconButtonUseCase(repository)
    private val disconnect = DisconnectBeaconButtonUseCase(repository)
    private val readConfiguration = ReadConnectedConfigurationUseCase(repository)
    private val registerChanges = RegisterPendingChangesUseCase(repository)
    private val writeField = WriteConnectedFieldUseCase(repository)
    private val listDevices = ListScanDevicesUseCase(repository)

    val isConnecting: Boolean
        get() = connectionPhase.value == ConnectionPhase.Connecting ||
            connectionPhase.value == ConnectionPhase.DiscoveringServices ||
            connectionPhase.value == ConnectionPhase.SendingPincode ||
            connectionPhase.value == ConnectionPhase.ReadingInitialConfig

    fun scanDevices() = listDevices.execute()
    fun startScan() = startScan.execute()
    fun connect(candidate: BleCandidate, pincode: String) = connect.execute(candidate, pincode)
    fun disconnect() = disconnect.execute()
    fun readConnectedConfiguration() = readConfiguration.execute()
    fun registerPendingChanges() = registerChanges.execute()
    fun writeField(field: BeaconField, value: String) = writeField.execute(field, value)
}
