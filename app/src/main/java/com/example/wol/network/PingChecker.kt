package com.example.wol.network

import java.net.InetAddress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Kiểm tra trạng thái hoạt động (Online/Offline) của máy tính qua IP nội bộ.
 */
class PingChecker(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    /**
     * Trả về:
     * - true: máy phản hồi (Online)
     * - false: máy không phản hồi hoặc lỗi mạng (Offline)
     * - null: người dùng chưa cấu hình IP cho máy này
     */
    suspend fun isHostReachable(ipAddress: String?, timeoutMs: Int = 1500): Boolean? {
        val cleanIp = ipAddress?.trim().orEmpty()
        if (cleanIp.isEmpty()) return null

        return withContext(ioDispatcher) {
            try {
                val address = InetAddress.getByName(cleanIp)
                address.isReachable(timeoutMs)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                false
            }
        }
    }
}
