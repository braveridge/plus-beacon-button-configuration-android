package com.braveridge.pbeacon_button.nfc.platform

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import androidx.compose.runtime.mutableStateOf
import com.braveridge.pbeacon_button.nfc.platform.commands.NfcCommand
import com.braveridge.pbeacon_button.shared.model.BeaconConfig
import com.braveridge.pbeacon_button.shared.model.BeaconSlot
import com.braveridge.pbeacon_button.shared.persistence.AppPreferences

class NfcRepository(
    private val preferences: AppPreferences,
    private val enableReader: () -> Unit,
    private val disableReader: () -> Unit
) {
    private object TabIndex {
        const val DeviceId = 0
        const val Beacon0Uuid = 1
        const val Interval = 10
        const val Mode = 11
        const val Time = 12
        const val Power = 13
        const val Version = 14
        const val MainState = 15
    }

    val nfcAvailable = mutableStateOf(false)
    val session = mutableStateOf<NfcSession?>(null)
    val message = mutableStateOf<String?>(null)
    val config = mutableStateOf(preferences.loadConfig())

    var pincodeProvider: () -> String = { preferences.pincodeOrInitial() }

    fun begin(command: NfcCommand) {
        if (!nfcAvailable.value) {
            message.value = "この端末ではNFCを利用できません"
            return
        }
        session.value = NfcSession(command)
        enableReader()
    }

    fun end() {
        disableReader()
        session.value = null
    }

    fun handleTag(tag: Tag) {
        val current = session.value ?: return
        updateSessionStatus(if (current.phase == NfcPhase.WriteCommand) "タグ検出。NDEFを書き込み中..." else "タグ検出。応答NDEFを読み出しています...")
        try {
            val ndef = Ndef.get(tag)
            if (ndef == null) {
                updateSessionStatus("NDEFとして検出できませんでした。もう一度Beaconにかざしてください。")
                message.value = "NDEFとして検出できませんでした"
                return
            }
            ndef.connect()
            if (current.phase == NfcPhase.WriteCommand) {
                writeCommand(ndef, current.command)
                ndef.close()
                session.value = current.copy(
                    phase = NfcPhase.ReadBack,
                    status = "書き込み成功。iOSのrestartPolling相当として再検出を待っています。いったん離して、もう一度Beaconにかざしてください。"
                )
                restartReader()
                return
            }
            val readMessage = ndef.ndefMessage ?: ndef.cachedNdefMessage
            ndef.close()
            if (readMessage == null) {
                updateSessionStatus("応答待ちです。もう一度Beaconにかざしてください。")
                return
            }
            val handled = apply(readMessage)
            if (!handled) {
                updateSessionStatus("応答NDEFがまだ更新されていません。もう一度Beaconにかざしてください。")
                restartReader()
                return
            }
            updateSessionStatus("読み出し完了")
            end()
        } catch (error: Throwable) {
            val text = error.localizedMessage ?: "NFC処理に失敗しました"
            updateSessionStatus(text)
            message.value = text
        }
    }

    private fun writeCommand(ndef: Ndef, command: NfcCommand) {
        val payload = makePayload(command)
        val ndefMessage = NdefMessage(arrayOf(makeTextRecord(payload)))
        if (!ndef.isWritable) throw IllegalStateException("書き込みができません")
        if (ndefMessage.toByteArray().size > ndef.maxSize) throw IllegalStateException("Payloadが大きすぎます")
        ndef.writeNdefMessage(ndefMessage)
    }

    private fun restartReader() {
        disableReader()
        enableReader()
    }

    fun updateConfig(newConfig: BeaconConfig) {
        config.value = newConfig
        preferences.saveConfig(newConfig)
    }

    private fun updateSessionStatus(status: String) {
        val current = session.value ?: return
        session.value = current.copy(status = status)
    }

    private fun makePayload(command: NfcCommand): String {
        val pin = pincodeProvider().trim().uppercase()
        if (!pin.matches(Regex("[0-9A-F]{8}"))) {
            throw IllegalStateException("Pincodeを16進数8桁で入力してください")
        }
        return command.payload(pin, config.value)
    }

    private fun makeTextRecord(text: String): NdefRecord {
        val lang = "en".toByteArray(Charsets.US_ASCII)
        val body = text.toByteArray(Charsets.UTF_8)
        val payload = ByteArray(1 + lang.size + body.size)
        payload[0] = lang.size.toByte()
        System.arraycopy(lang, 0, payload, 1, lang.size)
        System.arraycopy(body, 0, payload, 1 + lang.size, body.size)
        return NdefRecord(NdefRecord.TNF_WELL_KNOWN, NdefRecord.RTD_TEXT, ByteArray(0), payload)
    }

    private fun apply(message: NdefMessage): Boolean {
        var handled = false
        message.records.mapNotNull(::parseTextRecord).forEach { raw ->
            val param = raw.substringBefore("=")
            val value = raw.substringAfter("=", "")
            when (param) {
                "TAB" -> {
                    updateFromTab(value)
                    handled = true
                }
                "TRR" -> {
                    this.message.value = when {
                        value.contains("0") -> "NFCの書き込みに成功しました"
                        value.contains("1") -> "NFCの読み書きに失敗しました(不明なコマンド)"
                        value.contains("2") -> "NFCの読み書きに失敗しました(不適切な操作)"
                        else -> "NFCの書き込みに失敗しました（原因不明）"
                    }
                    handled = true
                }
            }
        }
        return handled
    }

    private fun parseTextRecord(record: NdefRecord): String? {
        if (!record.type.contentEquals(NdefRecord.RTD_TEXT)) return null
        val payload = record.payload
        if (payload.isEmpty()) return null
        val langLength = payload[0].toInt() and 0x3F
        return payload.copyOfRange(1 + langLength, payload.size).toString(Charsets.UTF_8).trim('\u0000', ' ', '\n')
    }

    private fun updateFromTab(value: String) {
        val parts = value.split(",").map { it.trim().trim('\u0000') }
        fun field(index: Int) = parts.getOrNull(index).orEmpty()
        val slots = (0..2).map { index ->
            val base = TabIndex.Beacon0Uuid + index * 3
            BeaconSlot(
                uuid = field(base),
                major = field(base + 1),
                minor = field(base + 2)
            )
        }
        val mainStateRaw = field(TabIndex.MainState)
        updateConfig(
            BeaconConfig(
                slots = slots,
                deviceId = field(TabIndex.DeviceId),
                interval = field(TabIndex.Interval),
                mode = field(TabIndex.Mode),
                time = field(TabIndex.Time),
                power = field(TabIndex.Power),
                version = field(TabIndex.Version),
                mainState = when (mainStateRaw.trimStart('0').ifBlank { "0" }) {
                    "0" -> "初期化中"
                    "1" -> "停止中"
                    "2" -> "動作中"
                    else -> "不明"
                }
            )
        )
        message.value = "NFCの読み込みに成功しました"
    }

}
