package com.example.wol.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Bảng lưu thông tin cấu hình của từng máy tính trong Room Database.
 */
@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val macAddress: String,
    val broadcastIp: String = "255.255.255.255",
    val port: Int = 9,
    val deviceIp: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
