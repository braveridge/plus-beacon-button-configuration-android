package com.braveridge.pbeacon_button.nfc.platform.commands

import com.braveridge.pbeacon_button.shared.model.BeaconConfig

object WABCommand : NfcCommand {
    override val title = "NFCによるWRITEにはPincodeが必要です"
    override val buttonText = "NFCでWRITE"
    override val alertMessage = "スマホのNFC読み取り位置にビーコンを近づけてください"

    override fun payload(pincode: String, config: BeaconConfig): String {
        val values = config.slots.flatMap { listOf(it.uuid, it.major, it.minor) } +
            listOf(config.interval, config.mode, config.time, config.power, pincode)
        return "WAB=${values.joinToString(",")}"
    }
}
