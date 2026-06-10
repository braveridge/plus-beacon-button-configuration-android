package com.braveridge.pbeacon_button.shared.support

import java.nio.ByteBuffer
import java.nio.ByteOrder

fun hexToDecimalString(hex: String): String = hex.toIntOrNull(16)?.toString() ?: hex

fun String.hexToBytes(): ByteArray =
    chunked(2).mapNotNull { it.toIntOrNull(16)?.toByte() }.toByteArray()

fun Int.littleEndian(byteCount: Int): ByteArray {
    val buffer = ByteBuffer.allocate(byteCount).order(ByteOrder.LITTLE_ENDIAN)
    if (byteCount == 2) buffer.putShort(toShort()) else buffer.putInt(this)
    return buffer.array()
}
