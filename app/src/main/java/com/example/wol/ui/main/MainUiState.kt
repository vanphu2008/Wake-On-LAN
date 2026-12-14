package com.example.wol.ui.main

import com.example.wol.data.local.DeviceEntity

enum class PingStatus {
    UNKNOWN,  // Máy không nhập IP nội bộ
    CHECKING, // Đang kiểm tra ping
    ONLINE,   // Máy đang bật (phản hồi ping)
    OFFLINE   // Máy đang tắt hoặc không phản hồi
}

enum class WakeSendState {
    IDLE,     // Trạng thái chờ
    SENDING,  // Đang gửi Magic Packet (hiện animation xoay/nhấp nháy)
    SUCCESS   // Đã gửi thành công (hiện dấu tick xanh)
}

data class DeviceItemUiState(
    val device: DeviceEntity,
    val pingStatus: PingStatus = PingStatus.UNKNOWN,
    val sendState: WakeSendState = WakeSendState.IDLE
)

data class MainUiState(
    val items: List<DeviceItemUiState> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshingPing: Boolean = false,
    val isSheetVisible: Boolean = false,
    val editingDevice: DeviceEntity? = null,
    val deletingDevice: DeviceEntity? = null,
    val snackbarMessage: String? = null
)
