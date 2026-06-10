package com.braveridge.pbeacon_button.shared.model

const val InitialPincode = "83C2CE4F"

data class BeaconSlot(val uuid: String = "", val major: String = "", val minor: String = "")

data class BeaconConfig(
    val slots: List<BeaconSlot> = listOf(BeaconSlot(), BeaconSlot(), BeaconSlot()),
    val deviceId: String = "",
    val interval: String = "",
    val mode: String = "",
    val time: String = "",
    val power: String = "",
    val version: String = "",
    val mainState: String = ""
)

data class GattConfig(
    val beacon: BeaconConfig = BeaconConfig(),
    val fwVersion: String = "",
    val bvDeviceId: String = "",
    val measuredPower: String = "",
    val batteryThreshold: String = "",
    val pincode: String = ""
)
