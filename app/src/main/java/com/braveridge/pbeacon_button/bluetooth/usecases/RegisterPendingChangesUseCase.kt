package com.braveridge.pbeacon_button.bluetooth.usecases

import com.braveridge.pbeacon_button.bluetooth.platform.BluetoothRepository

class RegisterPendingChangesUseCase(private val repository: BluetoothRepository) {
    fun execute() = repository.register()
}
