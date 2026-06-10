package com.braveridge.pbeacon_button.nfc.platform.commands

import com.braveridge.pbeacon_button.shared.model.BeaconConfig

class WPCCommand(
    private val currentPincode: String,
    private val newPincode: String
) : NfcCommand {
    override val title = "Pincodeを書き換えます"
    override val buttonText = "NFCでWRITE"
    override val alertMessage = "スマホのNFC読み取り位置にビーコンを近づけてください"

    override fun payload(pincode: String, config: BeaconConfig): String = "WPC=$newPincode,$currentPincode"
}
