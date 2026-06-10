package com.braveridge.pbeacon_button.bluetooth.usecases

import com.braveridge.pbeacon_button.bluetooth.platform.BluetoothRepository
import com.braveridge.pbeacon_button.shared.model.BeaconScanDevice

class ListScanDevicesUseCase(private val repository: BluetoothRepository) {
    fun execute(limit: Int = 10): List<BeaconScanDevice> =
        repository.scanDevices("", showUnregistered = true).take(limit)
}
