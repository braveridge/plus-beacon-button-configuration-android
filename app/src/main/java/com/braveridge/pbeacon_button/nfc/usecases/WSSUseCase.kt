package com.braveridge.pbeacon_button.nfc.usecases

import com.braveridge.pbeacon_button.nfc.platform.NfcRepository
import com.braveridge.pbeacon_button.nfc.platform.commands.WSSCommand

class WSSUseCase(private val repository: NfcRepository) {
    fun execute() = repository.begin(WSSCommand)
}
