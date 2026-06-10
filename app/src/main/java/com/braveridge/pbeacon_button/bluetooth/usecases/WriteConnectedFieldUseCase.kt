package com.braveridge.pbeacon_button.bluetooth.usecases

import com.braveridge.pbeacon_button.bluetooth.platform.BluetoothRepository
import com.braveridge.pbeacon_button.shared.model.BeaconField

class WriteConnectedFieldUseCase(private val repository: BluetoothRepository) {
    fun execute(field: BeaconField, value: String) = repository.writeField(field, value)
}
