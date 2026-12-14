package com.example.wol.network

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Tạo và gửi gói tin Magic Packet qua giao thức UDP Broadcast.
 */
class WolSender(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    companion object {
        private const val HEADER_BYTES_COUNT = 6
        private const val MAC_REPETITIONS = 16
        private const val MAC_BYTES_COUNT = 6
        const val MAGIC_PACKET_SIZE = HEADER_BYTES_COUNT + (MAC_REPETITIONS * MAC_BYTES_COUNT) // 102 bytes
    }

    /**
     * Tạo payload Magic Packet chuẩn 102 bytes: 6 byte 0xFF + địa chỉ MAC lặp 16 lần.
     */
    fun buildMagicPacket(macAddress: String): ByteArray {
        val validation = MacValidator.validate(macAddress)
        if (validation is MacValidationResult.Invalid) {
            throw IllegalArgumentException(validation.errorMessage)
        }

        val macBytes = (validation as MacValidationResult.Valid).bytes
        val packet = ByteArray(MAGIC_PACKET_SIZE)

        // 6 byte đầu tiên là 0xFF
        for (i in 0 until HEADER_BYTES_COUNT) {
            packet[i] = 0xFF.toByte()
        }

        // Lặp lại 6 byte MAC 16 lần tiếp theo
        for (repetition in 0 until MAC_REPETITIONS) {
            val offset = HEADER_BYTES_COUNT + (repetition * MAC_BYTES_COUNT)
            macBytes.copyInto(destination = packet, destinationOffset = offset)
        }

        return packet
    }

    /**
     * Gửi Magic Packet qua UDP broadcast trên luồng IO.
     */
    suspend fun sendMagicPacket(
        macAddress: String,
        broadcastIp: String = "255.255.255.255",
        port: Int = 9
    ): Result<Unit> = withContext(ioDispatcher) {
        try {
            val cleanBroadcast = broadcastIp.trim()
            require(cleanBroadcast.isNotEmpty()) { "Broadcast IP không được để trống." }
            require(port in 1..65535) { "Port phải nằm trong khoảng 1 đến 65535." }

            val payload = buildMagicPacket(macAddress)
            val destinationAddress = InetAddress.getByName(cleanBroadcast)

            DatagramSocket().use { socket ->
                socket.broadcast = true
                val datagramPacket = DatagramPacket(
                    payload,
                    payload.size,
                    destinationAddress,
                    port
                )
                socket.send(datagramPacket)
            }

            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
