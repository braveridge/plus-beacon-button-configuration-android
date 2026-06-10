package com.braveridge.pbeacon_button.features.nfc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.braveridge.pbeacon_button.shared.model.AdvertisingIntervalOptions
import com.braveridge.pbeacon_button.shared.model.AdvertisingTimeOptions
import com.braveridge.pbeacon_button.shared.model.BeaconConfig
import com.braveridge.pbeacon_button.shared.model.BeaconSlot
import com.braveridge.pbeacon_button.shared.model.TxPowerOptions
import com.braveridge.pbeacon_button.shared.support.BLEModeMapper
import com.braveridge.pbeacon_button.shared.support.hexToDecimalString
import com.braveridge.pbeacon_button.ui.components.ConfigText
import com.braveridge.pbeacon_button.ui.components.KeyValueRow
import com.braveridge.pbeacon_button.ui.components.OptionPicker
import com.braveridge.pbeacon_button.ui.components.SectionCard

@Composable
fun NfcScreen(viewModel: NfcViewModel, pincode: String) {
    val config = viewModel.config.value
    var newPincode by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SectionCard("NFCコマンド") {
                Button(onClick = { viewModel.readCurrentConfiguration() }, modifier = Modifier.fillMaxWidth()) { Text("RABコマンド 全設定読み込み") }
                Button(onClick = { viewModel.writeCurrentConfiguration() }, modifier = Modifier.fillMaxWidth()) { Text("WABコマンド 全設定書き込み") }
                Button(onClick = { viewModel.startAdvertising() }, modifier = Modifier.fillMaxWidth()) { Text("WSS 動作中にする") }
                Button(onClick = { viewModel.stopAdvertising() }, modifier = Modifier.fillMaxWidth()) { Text("WSE 停止中にする") }
                viewModel.message.value?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            }
        }
        item {
            SectionCard("Pincode変更") {
                OutlinedTextField(
                    value = newPincode,
                    onValueChange = { newPincode = normalizePinInput(it) },
                    label = { Text("新しいPincode (16進数8桁)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { viewModel.changePincode(pincode, newPincode) }, modifier = Modifier.fillMaxWidth()) {
                    Text("WPCコマンド Pincodeを変更する")
                }
            }
        }
        item {
            SectionCard("読み込んだデバイスの設定情報") {
                KeyValueRow("Device ID", config.deviceId)
                KeyValueRow("FW Version", config.version)
                KeyValueRow("Init State", config.mainState)
                KeyValueRow("BLE Mode", BLEModeMapper.label(config.mode))
            }
        }
        item {
            ConfigEditor(config, onChange = viewModel::updateConfigurationDraft)
        }
    }
}

@Composable
fun NfcSessionDialog(viewModel: NfcViewModel) {
    val session = viewModel.session.value ?: return
    AlertDialog(
        onDismissRequest = { viewModel.endSession() },
        title = { Text("NFC読み取り待機中") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(session.command.alertMessage)
                Text(session.status)
                Text("タグ検出後、NDEFコマンドを書き込み、応答NDEFを再度かざして読み出します。")
            }
        },
        confirmButton = {
            TextButton(onClick = { viewModel.endSession() }) { Text("閉じる") }
        }
    )
}

@Composable
private fun ConfigEditor(config: BeaconConfig, onChange: (BeaconConfig) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard("読み込んだデバイスの設定情報(可変)") {
            OptionPicker("Advertising Interval", config.interval, AdvertisingIntervalOptions) {
                onChange(config.copy(interval = it))
            }
            OptionPicker("Advertising Time", config.time, AdvertisingTimeOptions) {
                onChange(config.copy(time = it))
            }
            OptionPicker("Tx Power", config.power, TxPowerOptions) {
                onChange(config.copy(power = it))
            }
        }
        SectionCard("読み込んだビーコンの設定情報(可変)") {
            config.slots.forEachIndexed { index, slot ->
                Text("Beacon$index", fontWeight = FontWeight.Bold)
                ConfigText("UUID(16進数)", slot.uuid) {
                    onChange(config.copy(slots = config.slots.replace(index, slot.copy(uuid = it))))
                }
                ConfigText("Major(10進数)", hexToDecimalString(slot.major)) {
                    onChange(config.copy(slots = config.slots.replace(index, slot.copy(major = decimalToHex4(it)))))
                }
                ConfigText("Minor(10進数)", hexToDecimalString(slot.minor)) {
                    onChange(config.copy(slots = config.slots.replace(index, slot.copy(minor = decimalToHex4(it)))))
                }
                HorizontalDivider()
            }
        }
    }
}

private fun List<BeaconSlot>.replace(index: Int, value: BeaconSlot): List<BeaconSlot> =
    mapIndexed { currentIndex, current -> if (currentIndex == index) value else current }

private fun normalizePinInput(value: String): String =
    value.filter { it.isDigit() || it.lowercaseChar() in 'a'..'f' }.uppercase().take(8)

private fun decimalToHex4(value: String): String =
    value.toIntOrNull()?.coerceIn(0, 65_535)?.toString(16)?.padStart(4, '0') ?: value
