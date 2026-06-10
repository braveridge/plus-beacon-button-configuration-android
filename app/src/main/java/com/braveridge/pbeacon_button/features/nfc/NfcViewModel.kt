package com.braveridge.pbeacon_button.features.nfc

import com.braveridge.pbeacon_button.nfc.platform.NfcRepository
import com.braveridge.pbeacon_button.nfc.usecases.RABUseCase
import com.braveridge.pbeacon_button.nfc.usecases.WABUseCase
import com.braveridge.pbeacon_button.nfc.usecases.WPCUseCase
import com.braveridge.pbeacon_button.nfc.usecases.WSEUseCase
import com.braveridge.pbeacon_button.nfc.usecases.WSSUseCase
import com.braveridge.pbeacon_button.shared.model.BeaconConfig

class NfcViewModel(private val repository: NfcRepository) {
    val config = repository.config
    val message = repository.message
    val session = repository.session

    private val rab = RABUseCase(repository)
    private val wab = WABUseCase(repository)
    private val wss = WSSUseCase(repository)
    private val wse = WSEUseCase(repository)
    private val wpc = WPCUseCase(repository)

    fun readCurrentConfiguration() = rab.execute()
    fun writeCurrentConfiguration() = wab.execute()
    fun startAdvertising() = wss.execute()
    fun stopAdvertising() = wse.execute()
    fun changePincode(currentPincode: String, newPincode: String) = wpc.execute(currentPincode, newPincode)
    fun updateConfigurationDraft(configuration: BeaconConfig) = repository.updateConfig(configuration)
    fun endSession() = repository.end()
}
