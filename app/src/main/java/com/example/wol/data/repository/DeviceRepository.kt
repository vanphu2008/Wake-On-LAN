package com.example.wol.data.repository

import com.example.wol.data.local.DeviceDao
import com.example.wol.data.local.DeviceEntity
import com.example.wol.network.PingChecker
import com.example.wol.network.WolSender
import com.example.wol.ui.main.PingStatus
import kotlinx.coroutines.flow.Flow

/**
 * Tầng Repository kết nối Database cục bộ với các tác vụ mạng (WoL & Ping).
 */
class DeviceRepository(
    private val deviceDao: DeviceDao,
    private val wolSender: WolSender,
    private val pingChecker: PingChecker
) {

    fun observeDevices(): Flow<List<DeviceEntity>> = deviceDao.observeAllDevices()

    suspend fun getAllDevices(): List<DeviceEntity> = deviceDao.getAllDevices()

    suspend fun getDeviceById(id: Long): DeviceEntity? = deviceDao.getDeviceById(id)

    suspend fun saveDevice(device: DeviceEntity): Long {
        return if (device.id == 0L) {
            deviceDao.insertDevice(device)
        } else {
            deviceDao.updateDevice(device)
            device.id
        }
    }

    suspend fun deleteDevice(device: DeviceEntity) {
        deviceDao.deleteDevice(device)
    }

    suspend fun wakeDevice(device: DeviceEntity): Result<Unit> {
        return wolSender.sendMagicPacket(
            macAddress = device.macAddress,
            broadcastIp = device.broadcastIp,
            port = device.port
        )
    }

    suspend fun checkDevicePing(device: DeviceEntity): PingStatus {
        return when (pingChecker.isHostReachable(device.deviceIp)) {
            true -> PingStatus.ONLINE
            false -> PingStatus.OFFLINE
            null -> PingStatus.UNKNOWN
        }
    }
}
