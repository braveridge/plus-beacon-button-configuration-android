package com.braveridge.pbeacon_button.shared.model

import java.util.UUID

enum class ConnectionPhase {
    Idle,
    Connecting,
    DiscoveringServices,
    SendingPincode,
    ReadingInitialConfig,
    Ready,
    Failed
}

data class BeaconField(
    val key: String,
    val title: String,
    val unit: String? = null,
    val isUuid: Boolean = false,
    val isMajor: Boolean = false,
    val isMinor: Boolean = false,
    val slot: Int? = null
) {
    companion object {
        fun uuid(slot: Int) = BeaconField("uuid$slot", "UUID", isUuid = true, slot = slot)
        fun major(slot: Int) = BeaconField("major$slot", "MAJOR(10進数)", isMajor = true, slot = slot)
        fun minor(slot: Int) = BeaconField("minor$slot", "MINOR(10進数)", isMinor = true, slot = slot)
        val Interval = BeaconField("interval", "アドバタイズ間隔", "ミリ秒")
        val Time = BeaconField("time", "アドバタイズ送信時間", "秒")
        val Power = BeaconField("power", "TxPower")
        val Pincode = BeaconField("pincode", "Pincode")
    }
}

enum class CharacteristicUUID(raw: String) {
    Beacon0Uuid("0101"), Beacon0Major("0102"), Beacon0Minor("0103"),
    Beacon1Uuid("0104"), Beacon1Major("0105"), Beacon1Minor("0106"),
    Beacon2Uuid("0107"), Beacon2Major("0108"), Beacon2Minor("0109"),
    AdInterval("010A"), BleMode("010B"), AdSendTime("010C"), TxPower("010D"),
    MeasuredPower("010E"), BatteryThreshold("010F"), Register("0110"),
    FwVersion("0201"), BvDeviceId("0202"), PincodeInput("0301"), PincodeSetting("0302");

    val uuid: UUID = UUID.fromString("f302$raw-f805-4464-ac1f-d2fa7baf94ed")
}
