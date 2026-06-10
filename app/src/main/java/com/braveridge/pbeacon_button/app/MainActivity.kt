package com.braveridge.pbeacon_button.app

import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.braveridge.pbeacon_button.app.PlusBeaconButtonConfigurationApp
import com.braveridge.pbeacon_button.ui.theme.AndroidpBeaconbuttonTheme

class MainActivity : ComponentActivity(), NfcAdapter.ReaderCallback {
    private lateinit var container: AppContainer
    private var nfcAdapter: NfcAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        container = AppContainer(this, ::enableNfcReader, ::disableNfcReader)
        container.nfcRepository.nfcAvailable.value = nfcAdapter != null
        setContent {
            AndroidpBeaconbuttonTheme {
                PlusBeaconButtonConfigurationApp(container)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        container.permissionsRepository.refresh()
        container.nfcRepository.nfcAvailable.value = nfcAdapter != null
        if (container.nfcRepository.session.value != null) enableNfcReader()
    }

    override fun onPause() {
        disableNfcReader()
        super.onPause()
    }

    override fun onTagDiscovered(tag: Tag) {
        container.nfcRepository.handleTag(tag)
    }

    private fun enableNfcReader() {
        val flags = NfcAdapter.FLAG_READER_NFC_A or
            NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or
            NfcAdapter.FLAG_READER_NFC_V
        nfcAdapter?.enableReaderMode(this, this, flags, Bundle())
    }

    private fun disableNfcReader() {
        nfcAdapter?.disableReaderMode(this)
    }
}
