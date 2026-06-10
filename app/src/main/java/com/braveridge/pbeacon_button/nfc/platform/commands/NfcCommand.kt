package com.braveridge.pbeacon_button.nfc.platform.commands

import com.braveridge.pbeacon_button.shared.model.BeaconConfig

interface NfcCommand {
    val title: String
    val buttonText: String
    val alertMessage: String

    fun payload(pincode: String, config: BeaconConfig): String
}
