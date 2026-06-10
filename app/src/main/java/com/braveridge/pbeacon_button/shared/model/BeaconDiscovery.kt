package com.braveridge.pbeacon_button.shared.model

data class FoundIBeacon(
    val uuid: String,
    val major: Int,
    val minor: Int,
    val rssi: Int,
    val lastSeen: Long,
    val address: String = ""
)

val Int.beaconIdentityMajor: Int get() = this and 0x3FFF

data class BleCandidate(val address: String, val name: String, val rssi: Int, val lastSeen: Long)

data class BeaconScanDevice(
    val candidate: BleCandidate,
    val beacon: FoundIBeacon?,
    val registeredName: String?,
    val isRegistered: Boolean
)
