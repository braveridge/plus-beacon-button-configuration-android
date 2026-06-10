package com.braveridge.pbeacon_button.bluetooth.usecases

import com.braveridge.pbeacon_button.bluetooth.platform.BluetoothRepository

class StartBleScanUseCase(private val repository: BluetoothRepository) {
    fun execute() = repository.startScan()
}
