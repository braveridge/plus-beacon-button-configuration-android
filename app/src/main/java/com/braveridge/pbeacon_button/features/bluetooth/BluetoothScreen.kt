package com.braveridge.pbeacon_button.features.bluetooth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.braveridge.pbeacon_button.shared.model.AdvertisingIntervalOptions
import com.braveridge.pbeacon_button.shared.model.AdvertisingTimeOptions
import com.braveridge.pbeacon_button.shared.model.BeaconField
import com.braveridge.pbeacon_button.shared.model.BeaconOption
import com.braveridge.pbeacon_button.shared.model.TxPowerOptions
import com.braveridge.pbeacon_button.shared.model.beaconIdentityMajor
import com.braveridge.pbeacon_button.shared.model.optionTitle
import com.braveridge.pbeacon_button.shared.support.BLEModeMapper
import com.braveridge.pbeacon_button.shared.support.TxPowerMapper
import com.braveridge.pbeacon_button.shared.support.hexToDecimalString
import com.braveridge.pbeacon_button.shared.support.normalizeUuid
import com.braveridge.pbeacon_button.ui.components.CurrentValuePanel
import com.braveridge.pbeacon_button.ui.components.KeyValueRow
import com.braveridge.pbeacon_button.ui.components.OptionPicker
import com.braveridge.pbeacon_button.ui.components.SectionCard

@Composable
fun BluetoothScreen(viewModel: BluetoothViewModel, pincode: String) {
    val isConnected = viewModel.connectionReady.value
    val isConnecting = viewModel.isConnecting

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SectionCard("操作") {
                KeyValueRow("Pincode", pincode)
                KeyValueRow("接続状態", viewModel.connectionState.value)
                if (isConnected) {
                    Button(onClick = { viewModel.disconnect() }, modifier = Modifier.fillMaxWidth()) { Text("切断") }
                } else {
                    Button(onClick = { viewModel.startScan() }, enabled = !isConnecting, modifier = Modifier.fillMaxWidth()) {
                        Text(if (viewModel.scanning.value) "再スキャン" else "スキャン開始")
                    }
                }
                viewModel.connectionError.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                viewModel.writeStatus.value?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            }
        }

        if (!isConnected && !isConnecting) {
            item {
                SectionCard("接続候補(RSSI順)") {
                    val devices = viewModel.scanDevices()
                    if (devices.isEmpty()) {
                        Text("接続候補はまだ見つかっていません。", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        devices.forEach { device ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        device.candidate.name + if (device.beacon != null) " (iBeacon)" else "",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("RSSI ${device.candidate.rssi}", style = MaterialTheme.typography.bodyMedium)
                                }
                                device.beacon?.let { beacon ->
                                    Text(
                                        beacon.uuid,
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text("Major ${beacon.major.beaconIdentityMajor}", style = MaterialTheme.typography.bodySmall)
                                        Text("Minor ${beacon.minor}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Button(onClick = { viewModel.connect(device.candidate, pincode) }, modifier = Modifier.fillMaxWidth()) { Text("接続") }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }

        if (isConnected) {
            item { ConnectedBasicInfo(viewModel) }
            item { RegisterSection(viewModel) }
            item { ConnectedWritableSettings(viewModel) }
        }
    }
}

@Composable
private fun ConnectedBasicInfo(viewModel: BluetoothViewModel) {
    val gatt = viewModel.gattConfig.value
    SectionCard("基本情報") {
        KeyValueRow("Name", viewModel.connectedName.value)
        KeyValueRow("Device ID", gatt.bvDeviceId)
        KeyValueRow("FW Version", gatt.fwVersion)
        KeyValueRow("Mode", BLEModeMapper.label(gatt.beacon.mode))
        KeyValueRow("Measured Power", measuredPowerLabel(gatt.measuredPower))
        KeyValueRow("Battery Threshold", batteryThresholdLabel(gatt.batteryThreshold))
        OutlinedButton(onClick = { viewModel.readConnectedConfiguration() }, modifier = Modifier.fillMaxWidth()) { Text("全設定を読み込む") }
    }
}

@Composable
private fun RegisterSection(viewModel: BluetoothViewModel) {
    SectionCard("変更内容の確定") {
        Text("registerコマンドで書き込んだ内容を確定させるまでビーコンに値が反映されません", style = MaterialTheme.typography.bodySmall)
        Button(onClick = { viewModel.registerPendingChanges() }, modifier = Modifier.fillMaxWidth()) { Text("書き込み内容を確定する") }
    }
}

@Composable
private fun ConnectedWritableSettings(viewModel: BluetoothViewModel) {
    val config = viewModel.gattConfig.value.beacon
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SectionCard("Advertising Interval") {
            PickerWriteRow(
                currentValue = "${config.interval.ifBlank { "-" }}ms",
                options = AdvertisingIntervalOptions,
                selectedRaw = config.interval,
                onRead = { viewModel.readConnectedConfiguration() },
                onWrite = { viewModel.writeField(BeaconField.Interval, it) }
            )
        }
        SectionCard("Advertising Time") {
            PickerWriteRow(
                currentValue = optionTitle(config.time, AdvertisingTimeOptions, config.time),
                options = AdvertisingTimeOptions,
                selectedRaw = config.time,
                onRead = { viewModel.readConnectedConfiguration() },
                onWrite = { viewModel.writeField(BeaconField.Time, it) }
            )
        }
        SectionCard("Tx Power") {
            PickerWriteRow(
                currentValue = TxPowerMapper.label(config.power),
                options = TxPowerOptions,
                selectedRaw = config.power.trimStart('0').ifBlank { "0" },
                onRead = { viewModel.readConnectedConfiguration() },
                onWrite = { viewModel.writeField(BeaconField.Power, optionTitle(it, TxPowerOptions)) }
            )
        }
        config.slots.forEachIndexed { index, slot ->
            SectionCard("Beacon$index") {
                BleWriteRow("UUID", normalizeUuid(slot.uuid) ?: slot.uuid, BeaconField.uuid(index), viewModel)
                BleWriteRow("Major", hexToDecimalString(slot.major), BeaconField.major(index), viewModel)
                BleWriteRow("Minor", hexToDecimalString(slot.minor), BeaconField.minor(index), viewModel)
            }
        }
    }
}

@Composable
private fun PickerWriteRow(
    currentValue: String,
    options: List<BeaconOption>,
    selectedRaw: String,
    onRead: () -> Unit,
    onWrite: (String) -> Unit
) {
    var selected by remember(selectedRaw) { mutableStateOf(options.firstOrNull { it.raw == selectedRaw }?.raw ?: options.first().raw) }
    CurrentValuePanel(currentValue)
    OptionPicker("設定値", selected, options) { selected = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = onRead, modifier = Modifier.weight(1f)) { Text("読み込む") }
        Button(onClick = { onWrite(selected) }, modifier = Modifier.weight(1f)) { Text("書き込む") }
    }
}

@Composable
private fun BleWriteRow(label: String, initialValue: String, field: BeaconField, viewModel: BluetoothViewModel) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }
    CurrentValuePanel(initialValue)
    OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Button(onClick = { viewModel.writeField(field, value) }, modifier = Modifier.fillMaxWidth()) { Text("書き込む") }
}

private fun measuredPowerLabel(rawHex: String): String {
    val byte = rawHex.trim().takeIf { it.isNotBlank() }?.toIntOrNull(16) ?: return "-"
    return byte.toByte().toInt().toString()
}

private fun batteryThresholdLabel(rawHex: String): String {
    val raw = rawHex.trim().takeIf { it.isNotBlank() } ?: return "-"
    val threshold = raw.toIntOrNull(16) ?: return rawHex
    return "%.1fV".format(threshold / 10.0)
}
