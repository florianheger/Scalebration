package app.scalebration.scale

import java.util.UUID

/**
 * Messages of the Bookoo Themis Mini, see
 * https://github.com/BooKooCode/OpenSource/blob/main/bookoo_mini_scale/protocols.md
 */
object BookooProtocol {
    /** Start of the advertised Bluetooth name; not documented, but used by other Bookoo apps. */
    const val NAME_PREFIX = "BOOKOO"

    val SERVICE: UUID = uuid("0ffe")
    val WEIGHT: UUID = uuid("ff11")
    val COMMAND: UUID = uuid("ff12")

    val TARE: ByteArray = byteArrayOf(0x03, 0x0A, 0x01, 0x00, 0x00, 0x08)

    private const val WEIGHT_PACKET_SIZE = 20

    /** Returns the weight in grams, or null if [packet] is not a valid weight message. */
    fun parseWeight(packet: ByteArray): Double? {
        if (packet.size != WEIGHT_PACKET_SIZE || packet[0] != 0x03.toByte() || packet[1] != 0x0B.toByte()) return null
        val checksum = packet.dropLast(1).fold(0) { sum, byte -> sum xor byte.toInt() }.toByte()
        if (checksum != packet.last()) return null

        val hundredths = (packet.unsigned(7) shl 16) or (packet.unsigned(8) shl 8) or packet.unsigned(9)
        val isNegative = packet[6] == '-'.code.toByte()
        return (if (isNegative) -hundredths else hundredths) / 100.0
    }

    private fun ByteArray.unsigned(index: Int) = this[index].toInt() and 0xFF

    private fun uuid(short: String): UUID = UUID.fromString("0000$short-0000-1000-8000-00805f9b34fb")
}
