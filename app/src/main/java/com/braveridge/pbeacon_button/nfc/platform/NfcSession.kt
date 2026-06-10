package com.braveridge.pbeacon_button.nfc.platform

import com.braveridge.pbeacon_button.nfc.platform.commands.NfcCommand

enum class NfcPhase { WriteCommand, ReadBack }

data class NfcSession(
    val command: NfcCommand,
    val phase: NfcPhase = NfcPhase.WriteCommand,
    val status: String = "タグを待っています"
)
