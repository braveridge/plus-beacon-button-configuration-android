package com.braveridge.pbeacon_button.nfc.usecases

import com.braveridge.pbeacon_button.nfc.platform.NfcRepository
import com.braveridge.pbeacon_button.nfc.platform.commands.RABCommand

class RABUseCase(private val repository: NfcRepository) {
    fun execute() = repository.begin(RABCommand)
}
