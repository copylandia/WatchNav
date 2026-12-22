package com.watchnav.app.bluetooth

/** Frames fit the default BLE ATT payload of 20 bytes. */
object NavigationFrames {
    fun encode(message: String): List<ByteArray> {
        val bytes = message.toByteArray(Charsets.UTF_8)
        val count = (bytes.size + 17) / 18
        require(count in 1..255)
        return (0 until count).map { i ->
            byteArrayOf(i.toByte(), count.toByte()) + bytes.copyOfRange(i * 18, minOf(bytes.size, (i + 1) * 18))
        }
    }
}
