package com.braveridge.pbeacon_button.nfc.platform.commands

import com.braveridge.pbeacon_button.shared.model.BeaconConfig

object WSECommand : NfcCommand {
    override val title = "停止中にするにはPincodeが必要です"
    override val buttonText = "NFCで実行"
    override val alertMessage = "スマホのNFC読み取り位置にビーコンを近づけてください"

    override fun payload(pincode: String, config: BeaconConfig): String = "WSE=$pincode"
}
