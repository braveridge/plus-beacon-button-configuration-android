package com.braveridge.pbeacon_button.shared.support

import android.bluetooth.le.ScanResult
import android.os.SystemClock
import com.braveridge.pbeacon_button.shared.model.FoundIBeacon

fun isTargetBeaconLocalName(name: String?): Boolean =
    name == "+BeaconBTN" || name == "+BeaconBtn" || name == "＋BeaconBTN" || name == "＋BeaconBtn"

fun parseIBeacon(result: ScanResult): FoundIBeacon? {
    val name = result.scanRecord?.deviceName
    if (!isTargetBeaconLocalName(name)) return null
    val bytes = result.scanRecord?.bytes ?: return null
    var i = 0
    while (i < bytes.size - 4) {
        val length = bytes[i].toInt() and 0xff
        if (length == 0 || i + length >= bytes.size) break
        if ((bytes[i + 1].toInt() and 0xff) == 0xff && length >= 26) {
            val start = i + 2
            val company = (bytes[start].toInt() and 0xff) or ((bytes[start + 1].toInt() and 0xff) shl 8)
            if (company == 0x004c && (bytes[start + 2].toInt() and 0xff) == 0x02 && (bytes[start + 3].toInt() and 0xff) == 0x15) {
                val uuidBytes = bytes.copyOfRange(start + 4, start + 20)
                val uuid = "%02x%02x%02x%02x-%02x%02x-%02x%02x-%02x%02x-%02x%02x%02x%02x%02x%02x".format(
                    *uuidBytes.map { it.toInt() and 0xff }.toTypedArray()
                )
                val major = ((bytes[start + 20].toInt() and 0xff) shl 8) or (bytes[start + 21].toInt() and 0xff)
                val minor = ((bytes[start + 22].toInt() and 0xff) shl 8) or (bytes[start + 23].toInt() and 0xff)
                return FoundIBeacon(uuid, major, minor, result.rssi, SystemClock.elapsedRealtime(), result.device.address)
            }
        }
        i += length + 1
    }
    return null
}
