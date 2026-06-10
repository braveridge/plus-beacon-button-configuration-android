package com.braveridge.pbeacon_button.shared.persistence

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.braveridge.pbeacon_button.shared.model.BeaconConfig
import com.braveridge.pbeacon_button.shared.model.BeaconSlot
import com.braveridge.pbeacon_button.shared.model.InitialPincode

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("plus_beacon_button_configuration", Context.MODE_PRIVATE)

    var currentPincode: String
        get() = prefs.getString("currentPincode", "") ?: ""
        set(value) = prefs.edit { putString("currentPincode", value.uppercase()) }

    fun pincodeOrInitial(): String = currentPincode.ifBlank { InitialPincode }

    fun saveConfig(config: BeaconConfig) {
        prefs.edit {
            putString(
                "config",
                (listOf(config.deviceId) +
                    config.slots.flatMap { listOf(it.uuid, it.major, it.minor) } +
                    listOf(config.interval, config.mode, config.time, config.power, config.version, config.mainState)).joinToString(",")
            )
        }
    }

    fun loadConfig(): BeaconConfig {
        val parts = prefs.getString("config", null)?.split(",")?.map { it.trim() } ?: return BeaconConfig()
        val offset = if (parts.size >= 16) 1 else 0
        val slots = (0..2).map { index ->
            val base = offset + index * 3
            BeaconSlot(
                uuid = parts.getOrNull(base).orEmpty(),
                major = parts.getOrNull(base + 1).orEmpty(),
                minor = parts.getOrNull(base + 2).orEmpty()
            )
        }
        return BeaconConfig(
            slots = slots,
            deviceId = if (offset == 1) parts.getOrNull(0).orEmpty() else "",
            interval = parts.getOrNull(offset + 9).orEmpty(),
            mode = parts.getOrNull(offset + 10).orEmpty(),
            time = parts.getOrNull(offset + 11).orEmpty(),
            power = parts.getOrNull(offset + 12).orEmpty(),
            version = parts.getOrNull(offset + 13).orEmpty(),
            mainState = parts.getOrNull(offset + 14).orEmpty()
        )
    }
}
