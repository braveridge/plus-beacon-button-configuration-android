package com.braveridge.pbeacon_button.bluetooth.usecases

import com.braveridge.pbeacon_button.bluetooth.platform.BluetoothRepository

class DisconnectBeaconButtonUseCase(private val repository: BluetoothRepository) {
    fun execute() = repository.disconnect()
}
