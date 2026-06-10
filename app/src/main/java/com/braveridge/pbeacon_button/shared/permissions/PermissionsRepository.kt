package com.braveridge.pbeacon_button.shared.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat

class PermissionsRepository(private val context: Context) {
    val allGranted = mutableStateOf(false)
    val bluetoothText = mutableStateOf("未許可")
    val locationText = mutableStateOf("未許可")

    fun requiredPermissions(): Array<String> {
        val list = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            list += Manifest.permission.BLUETOOTH_SCAN
            list += Manifest.permission.BLUETOOTH_CONNECT
        }
        list += Manifest.permission.ACCESS_FINE_LOCATION
        return list.toTypedArray()
    }

    fun refresh() {
        val bluetoothGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            has(Manifest.permission.BLUETOOTH_SCAN) && has(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            has(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        val locationGranted = has(Manifest.permission.ACCESS_FINE_LOCATION)
        bluetoothText.value = if (bluetoothGranted) "許可済み" else "未許可"
        locationText.value = if (locationGranted) "許可済み" else "未許可"
        allGranted.value = bluetoothGranted && locationGranted
    }

    private fun has(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
