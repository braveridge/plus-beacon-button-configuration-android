package com.braveridge.pbeacon_button.nfc.usecases

import com.braveridge.pbeacon_button.nfc.platform.NfcRepository
import com.braveridge.pbeacon_button.nfc.platform.commands.WABCommand

class WABUseCase(private val repository: NfcRepository) {
    fun execute() = repository.begin(WABCommand)
}
