package com.braveridge.pbeacon_button.nfc.platform.commands

import com.braveridge.pbeacon_button.shared.model.BeaconConfig

object RABCommand : NfcCommand {
    override val title = "NFCによるREADにはPincodeが必要です"
    override val buttonText = "NFCでREAD"
    override val alertMessage = "スマホのNFC読み取り位置にビーコンを近づけてください"

    override fun payload(pincode: String, config: BeaconConfig): String = "RAB=$pincode"
}
