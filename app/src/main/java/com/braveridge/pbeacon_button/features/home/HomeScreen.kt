package com.braveridge.pbeacon_button.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Contactless
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.braveridge.pbeacon_button.ui.components.PincodeField
import com.braveridge.pbeacon_button.ui.components.SectionCard

@Composable
fun HomeScreen(
    pincode: String,
    onPincode: (String) -> Unit,
    onNfc: () -> Unit,
    onBluetooth: () -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SectionCard("主要機能") {
                Button(onClick = onNfc, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Contactless, contentDescription = null)
                    Text("NFC設定の読取・書込", modifier = Modifier.padding(start = 8.dp))
                }
                Button(onClick = onBluetooth, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Bluetooth, contentDescription = null)
                    Text("Bluetooth® LE接続と設定確認", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
        item {
            SectionCard("Pincode") {
                PincodeField(pincode, onPincode)
                Text("NFC・Bluetooth接続にはPincodeが必要です。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Pincodeの変更はNFC設定のWPCコマンドより行なってください。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
