package com.braveridge.pbeacon_button.bluetooth.usecases

import com.braveridge.pbeacon_button.bluetooth.platform.BluetoothRepository
import com.braveridge.pbeacon_button.shared.model.BleCandidate

class ConnectBeaconButtonUseCase(private val repository: BluetoothRepository) {
    fun execute(candidate: BleCandidate, pincode: String) = repository.connect(candidate, pincode)
}
