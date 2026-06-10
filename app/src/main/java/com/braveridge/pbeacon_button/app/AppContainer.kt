package com.braveridge.pbeacon_button.app

import android.content.Context
import com.braveridge.pbeacon_button.bluetooth.platform.BluetoothRepository
import com.braveridge.pbeacon_button.nfc.platform.NfcRepository
import com.braveridge.pbeacon_button.shared.permissions.PermissionsRepository
import com.braveridge.pbeacon_button.shared.persistence.AppPreferences

class AppContainer(
    context: Context,
    enableNfcReader: () -> Unit,
    disableNfcReader: () -> Unit
) {
    val preferences = AppPreferences(context)
    val permissionsRepository = PermissionsRepository(context)
    val nfcRepository = NfcRepository(preferences, enableNfcReader, disableNfcReader)
    val bluetoothRepository = BluetoothRepository(context, preferences)
}
