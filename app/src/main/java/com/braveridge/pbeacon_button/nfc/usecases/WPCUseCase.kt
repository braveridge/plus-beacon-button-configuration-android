package com.braveridge.pbeacon_button.nfc.usecases

import com.braveridge.pbeacon_button.nfc.platform.NfcRepository
import com.braveridge.pbeacon_button.nfc.platform.commands.WPCCommand

class WPCUseCase(private val repository: NfcRepository) {
    fun execute(currentPincode: String, newPincode: String) =
        repository.begin(WPCCommand(currentPincode, newPincode))
}
