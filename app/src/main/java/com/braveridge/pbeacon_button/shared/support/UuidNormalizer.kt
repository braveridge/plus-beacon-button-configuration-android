package com.braveridge.pbeacon_button.shared.support

fun normalizeUuid(raw: String): String? {
    val hex = raw.trim().replace("-", "").trim('\u0000')
    if (!hex.matches(Regex("[0-9A-Fa-f]{32}"))) return null
    return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.substring(20)}".lowercase()
}
