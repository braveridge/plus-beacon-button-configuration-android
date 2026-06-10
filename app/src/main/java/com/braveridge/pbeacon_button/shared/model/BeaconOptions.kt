package com.braveridge.pbeacon_button.shared.model

data class BeaconOption(val raw: String, val title: String)

val AdvertisingIntervalOptions = listOf(
    BeaconOption("10", "0.01秒 (10ms)"),
    BeaconOption("100", "0.1秒 (100ms)"),
    BeaconOption("1000", "1秒 (1000ms)")
)

val AdvertisingTimeOptions = listOf(
    BeaconOption("0", "連続発信"),
    BeaconOption("10", "10秒"),
    BeaconOption("20", "20秒"),
    BeaconOption("30", "30秒"),
    BeaconOption("60", "60秒"),
    BeaconOption("3600", "3600秒"),
    BeaconOption("86400", "86400秒")
)

val TxPowerOptions = listOf(
    BeaconOption("0", "+8dBm"),
    BeaconOption("1", "+4dBm"),
    BeaconOption("2", "0dBm"),
    BeaconOption("3", "-4dBm"),
    BeaconOption("4", "-8dBm"),
    BeaconOption("5", "-20dBm"),
    BeaconOption("6", "-30dBm")
)

fun optionTitle(raw: String, options: List<BeaconOption>, fallback: String = raw): String =
    options.firstOrNull { it.raw == raw.trim() }?.title ?: fallback.ifBlank { "-" }
