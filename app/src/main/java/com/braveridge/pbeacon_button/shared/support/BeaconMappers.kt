package com.braveridge.pbeacon_button.shared.support

object BLEModeMapper {
    fun label(raw: String) = when (raw.lowercase()) {
        "0" -> "不明"
        "1" -> "ボタン検知モード"
        "00" -> "不明"
        "01" -> "ボタン検知モード"
        else -> raw.ifBlank { "未選択" }
    }

    fun raw(label: String) = when {
        label == "不明" -> "0"
        label.startsWith("ボタン検知モード") -> "01"
        label == "未選択" || label == "-" -> ""
        else -> label
    }

    fun rawBle(label: String) = when {
        label == "不明" -> "00"
        label.startsWith("ボタン検知モード") -> "01"
        label == "未選択" || label == "-" -> ""
        else -> label
    }
}

object TxPowerMapper {
    private val nfcRawToLabel = mapOf("0" to "+8dBm", "1" to "+4dBm", "2" to "0dBm", "3" to "-4dBm", "4" to "-8dBm", "5" to "-20dBm", "6" to "-30dBm")
    private val bleRawToLabel = mapOf("00" to "+8dBm", "01" to "+4dBm", "02" to "0dBm", "03" to "-4dBm", "04" to "-8dBm", "05" to "-20dBm", "06" to "-30dBm")
    private val labelToNfcRaw = nfcRawToLabel.entries.associate { it.value to it.key }
    private val labelToBleRaw = bleRawToLabel.entries.associate { it.value to it.key }

    fun label(raw: String): String {
        val value = raw.trim().trim('\u0000')
        return nfcRawToLabel[value] ?: bleRawToLabel[value.lowercase()] ?: value.ifBlank { "未選択" }
    }

    fun raw(label: String): String = if (label == "未選択" || label == "-") "" else labelToNfcRaw[label] ?: label
    fun rawBle(label: String): String = if (label == "未選択" || label == "-") "" else labelToBleRaw[label] ?: label
}
