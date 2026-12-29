package app.scalebration.scale

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BookooProtocolTest {

    private fun packet(sign: Char, hundredths: Int): ByteArray {
        val bytes = ByteArray(20)
        bytes[0] = 0x03
        bytes[1] = 0x0B
        bytes[6] = sign.code.toByte()
        bytes[7] = (hundredths shr 16).toByte()
        bytes[8] = (hundredths shr 8).toByte()
        bytes[9] = hundredths.toByte()
        bytes[13] = 87 // battery
        bytes[19] = checksum(bytes)
        return bytes
    }

    private fun checksum(bytes: ByteArray) = bytes.dropLast(1).fold(0) { a, b -> a xor b.toInt() }.toByte()

    @Test
    fun `reads positive and negative weights`() {
        assertEquals(36.48, BookooProtocol.parseWeight(packet('+', 3648))!!, 0.0)
        assertEquals(-12.5, BookooProtocol.parseWeight(packet('-', 1250))!!, 0.0)
        assertEquals(0.0, BookooProtocol.parseWeight(packet('+', 0))!!, 0.0)
    }

    @Test
    fun `uses all three weight bytes`() {
        assertEquals(1999.99, BookooProtocol.parseWeight(packet('+', 199_999))!!, 0.0)
    }

    @Test
    fun `rejects damaged and unknown packets`() {
        val damaged = packet('+', 3648).also { it[9] = 0 }
        assertNull(BookooProtocol.parseWeight(damaged))
        val otherType = packet('+', 3648).also { it[1] = 0x0C; it[19] = checksum(it) }
        assertNull(BookooProtocol.parseWeight(otherType))
        assertNull(BookooProtocol.parseWeight(packet('+', 3648).copyOf(10)))
    }

    @Test
    fun `tare command has a valid checksum`() {
        assertEquals(checksum(BookooProtocol.TARE), BookooProtocol.TARE.last())
    }
}
