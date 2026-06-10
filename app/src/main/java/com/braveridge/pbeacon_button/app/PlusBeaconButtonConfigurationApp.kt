package com.braveridge.pbeacon_button.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.braveridge.pbeacon_button.features.bluetooth.BluetoothScreen
import com.braveridge.pbeacon_button.features.bluetooth.BluetoothViewModel
import com.braveridge.pbeacon_button.features.home.HomeScreen
import com.braveridge.pbeacon_button.features.nfc.NfcScreen
import com.braveridge.pbeacon_button.features.nfc.NfcSessionDialog
import com.braveridge.pbeacon_button.features.nfc.NfcViewModel

private enum class Screen { Home, Nfc, Bluetooth }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlusBeaconButtonConfigurationApp(container: AppContainer) {
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        container.permissionsRepository.refresh()
    }
    var screen by remember { mutableStateOf(Screen.Home) }
    var pincode by remember { mutableStateOf(container.preferences.pincodeOrInitial()) }
    val nfcViewModel = remember { NfcViewModel(container.nfcRepository) }
    val bluetoothViewModel = remember { BluetoothViewModel(container.bluetoothRepository) }

    LaunchedEffect(pincode) {
        container.nfcRepository.pincodeProvider = { pincode.uppercase() }
        container.preferences.currentPincode = pincode.uppercase()
    }

    LaunchedEffect(Unit) {
        container.permissionsRepository.refresh()
        permissions.launch(container.permissionsRepository.requiredPermissions())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (screen != Screen.Home) {
                        IconButton(onClick = { screen = Screen.Home }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
                        }
                    }
                },
                title = {
                    Column {
                        Text("＋Beaconボタン OSS", fontWeight = FontWeight.Bold)
                        Text(
                            when (screen) {
                                Screen.Home -> "ホーム"
                                Screen.Nfc -> "NFC設定"
                                Screen.Bluetooth -> "Bluetooth® LE接続"
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (screen) {
                Screen.Home -> HomeScreen(
                    pincode = pincode,
                    onPincode = { pincode = normalizePinInput(it) },
                    onNfc = { screen = Screen.Nfc },
                    onBluetooth = { screen = Screen.Bluetooth }
                )
                Screen.Nfc -> NfcScreen(nfcViewModel, pincode)
                Screen.Bluetooth -> BluetoothScreen(bluetoothViewModel, pincode)
            }
        }
        NfcSessionDialog(nfcViewModel)
    }
}

private fun normalizePinInput(value: String): String =
    value.filter { it.isDigit() || it.lowercaseChar() in 'a'..'f' }.uppercase().take(8)
