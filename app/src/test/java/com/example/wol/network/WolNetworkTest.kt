package com.example.wol.network

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WolNetworkTest {

    @Test
    fun `validate MAC voi dau hai cham tra ve dung 6 byte va chuan hoa`() {
        val result = MacValidator.validate("a1:b2:c3:d4:e5:f6")
        assertTrue(result is MacValidationResult.Valid)

        val valid = result as MacValidationResult.Valid
        assertEquals("A1:B2:C3:D4:E5:F6", valid.normalizedMac)
        assertArrayEquals(
            byteArrayOf(
                0xA1.toByte(),
                0xB2.toByte(),
                0xC3.toByte(),
                0xD4.toByte(),
                0xE5.toByte(),
                0xF6.toByte()
            ),
            valid.bytes
        )
    }

    @Test
    fun `validate MAC voi dau gach ngang tra ve dung 6 byte`() {
        val result = MacValidator.validate("00-11-22-33-44-55")
        assertTrue(result is MacValidationResult.Valid)

        val valid = result as MacValidationResult.Valid
        assertEquals("00:11:22:33:44:55", valid.normalizedMac)
    }

    @Test
    fun `validate MAC sai dinh dang bao loi ro rang`() {
        val emptyResult = MacValidator.validate("")
        assertTrue(emptyResult is MacValidationResult.Invalid)

        val mixedResult = MacValidator.validate("AA:BB-CC:DD:EE:FF")
        assertTrue(mixedResult is MacValidationResult.Invalid)

        val invalidHexResult = MacValidator.validate("GG:11:22:33:44:55")
        assertTrue(invalidHexResult is MacValidationResult.Invalid)

        val shortResult = MacValidator.validate("AA:BB:CC:DD:EE")
        assertTrue(shortResult is MacValidationResult.Invalid)
    }

    @Test
    fun `buildMagicPacket tao dung 102 byte voi 6 byte 0xFF va 16 lan MAC`() {
        val sender = WolSender()
        val packet = sender.buildMagicPacket("AA:BB:CC:DD:EE:FF")

        assertEquals(102, packet.size)

        // Kiểm tra 6 byte header đều là 0xFF
        for (i in 0 until 6) {
            assertEquals(0xFF.toByte(), packet[i])
        }

        // Kiểm tra 16 lần lặp MAC phía sau
        val expectedMac = byteArrayOf(
            0xAA.toByte(),
            0xBB.toByte(),
            0xCC.toByte(),
            0xDD.toByte(),
            0xEE.toByte(),
            0xFF.toByte()
        )
        for (rep in 0 until 16) {
            val start = 6 + rep * 6
            val slice = packet.sliceArray(start until start + 6)
            assertArrayEquals(expectedMac, slice)
        }
    }

    @Test
    fun `sendMagicPacket tra ve Result failure khi MAC hoac Port khong hop le`() = runTest {
        val sender = WolSender()

        val badMacResult = sender.sendMagicPacket(macAddress = "INVALID_MAC")
        assertTrue(badMacResult.isFailure)

        val badPortResult = sender.sendMagicPacket(
            macAddress = "AA:BB:CC:DD:EE:FF",
            broadcastIp = "127.0.0.1",
            port = 70000
        )
        assertTrue(badPortResult.isFailure)
    }

    @Test
    fun `sendMagicPacket gui UDP loopback thanh cong`() = runTest {
        val sender = WolSender()
        val result = sender.sendMagicPacket(
            macAddress = "AA:BB:CC:DD:EE:FF",
            broadcastIp = "127.0.0.1",
            port = 9
        )
        assertTrue(result.isSuccess)
    }
}
