package com.example.wol.ui.main

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.wol.data.local.DeviceEntity
import com.example.wol.data.repository.DeviceRepository
import com.example.wol.widget.WolWidget
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: DeviceRepository,
    private val appContext: Context
) : ViewModel() {

    private val pingStatusMap = MutableStateFlow<Map<Long, PingStatus>>(emptyMap())
    private val sendStateMap = MutableStateFlow<Map<Long, WakeSendState>>(emptyMap())

    private data class DialogAndFeedbackState(
        val isRefreshingPing: Boolean = false,
        val isSheetVisible: Boolean = false,
        val editingDevice: DeviceEntity? = null,
        val deletingDevice: DeviceEntity? = null,
        val snackbarMessage: String? = null
    )

    private val uiControlState = MutableStateFlow(DialogAndFeedbackState())

    val uiState: StateFlow<MainUiState> = combine(
        repository.observeDevices(),
        pingStatusMap,
        sendStateMap,
        uiControlState
    ) { devices, pings, sends, controls ->
        val itemStates = devices.map { device ->
            val defaultPing = if (device.deviceIp.isNullOrBlank()) {
                PingStatus.UNKNOWN
            } else {
                pings[device.id] ?: PingStatus.CHECKING
            }
            DeviceItemUiState(
                device = device,
                pingStatus = defaultPing,
                sendState = sends[device.id] ?: WakeSendState.IDLE
            )
        }
        MainUiState(
            items = itemStates,
            isLoading = false,
            isRefreshingPing = controls.isRefreshingPing,
            isSheetVisible = controls.isSheetVisible,
            editingDevice = controls.editingDevice,
            deletingDevice = controls.deletingDevice,
            snackbarMessage = controls.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(isLoading = true)
    )

    init {
        startPeriodicPingLoop()
    }

    /**
     * Tự động kiểm tra ping định kỳ mỗi 10 giây khi người dùng đang mở ứng dụng.
     */
    private fun startPeriodicPingLoop() {
        viewModelScope.launch {
            while (isActive) {
                refreshAllPings(showSpinner = false)
                delay(10_000L)
            }
        }
    }

    fun refreshAllPings(showSpinner: Boolean = true) {
        viewModelScope.launch {
            val devices = repository.getAllDevices()
            if (devices.isEmpty()) return@launch

            if (showSpinner) {
                uiControlState.update { it.copy(isRefreshingPing = true) }
            }

            // Đánh dấu CHECKING cho các máy lần đầu kiểm tra
            pingStatusMap.update { current ->
                val mutable = current.toMutableMap()
                devices.forEach { dev ->
                    if (!dev.deviceIp.isNullOrBlank() && dev.id !in mutable) {
                        mutable[dev.id] = PingStatus.CHECKING
                    }
                }
                mutable
            }

            // Ping song song tất cả các máy có IP để không bị chờ tuần tự
            val results = coroutineScope {
                devices.map { device ->
                    async {
                        device.id to repository.checkDevicePing(device)
                    }
                }.awaitAll()
            }

            pingStatusMap.update { current ->
                val mutable = current.toMutableMap()
                results.forEach { (id, status) ->
                    mutable[id] = status
                }
                mutable
            }

            if (showSpinner) {
                uiControlState.update { it.copy(isRefreshingPing = false) }
            }
        }
    }

    fun onWakeDeviceClicked(device: DeviceEntity) {
        val currentSendState = sendStateMap.value[device.id] ?: WakeSendState.IDLE
        if (currentSendState == WakeSendState.SENDING) return

        viewModelScope.launch {
            updateSendState(device.id, WakeSendState.SENDING)

            val result = repository.wakeDevice(device)
            result.fold(
                onSuccess = {
                    updateSendState(device.id, WakeSendState.SUCCESS)
                    showSnackbar("Đã gửi Magic Packet tới ${device.name}")

                    // Giữ trạng thái tick xanh 1.8 giây trước khi trở về bình thường
                    delay(1_800L)
                    updateSendState(device.id, WakeSendState.IDLE)

                    // Thử ping lại sau 3 giây xem máy đã thức dậy chưa
                    if (!device.deviceIp.isNullOrBlank()) {
                        delay(3_000L)
                        val updatedPing = repository.checkDevicePing(device)
                        pingStatusMap.update { it + (device.id to updatedPing) }
                    }
                },
                onFailure = { error ->
                    updateSendState(device.id, WakeSendState.IDLE)
                    showSnackbar("Gửi thất bại: ${error.localizedMessage ?: "Lỗi mạng LAN"}")
                }
            )
        }
    }

    fun openAddSheet() {
        uiControlState.update {
            it.copy(isSheetVisible = true, editingDevice = null)
        }
    }

    fun openEditSheet(device: DeviceEntity) {
        uiControlState.update {
            it.copy(isSheetVisible = true, editingDevice = device)
        }
    }

    fun closeSheet() {
        uiControlState.update {
            it.copy(isSheetVisible = false, editingDevice = null)
        }
    }

    fun saveDevice(
        id: Long,
        name: String,
        normalizedMac: String,
        broadcastIp: String,
        port: Int,
        deviceIp: String?,
        createdAt: Long
    ) {
        viewModelScope.launch {
            val entity = DeviceEntity(
                id = id,
                name = name.trim(),
                macAddress = normalizedMac,
                broadcastIp = broadcastIp.trim(),
                port = port,
                deviceIp = deviceIp?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = createdAt
            )
            val savedId = repository.saveDevice(entity)
            closeSheet()
            showSnackbar(if (id == 0L) "Đã thêm máy ${entity.name}" else "Đã cập nhật ${entity.name}")

            // Cập nhật Widget trên màn hình chính nếu có widget đang gắn với máy này
            WolWidget.updateAllWidgets(appContext)

            // Ping ngay máy vừa lưu nếu có IP
            val savedDevice = entity.copy(id = savedId)
            val pingResult = repository.checkDevicePing(savedDevice)
            pingStatusMap.update { it + (savedId to pingResult) }
        }
    }

    fun requestDeleteDevice(device: DeviceEntity) {
        uiControlState.update { it.copy(deletingDevice = device) }
    }

    fun cancelDeleteDevice() {
        uiControlState.update { it.copy(deletingDevice = null) }
    }

    fun confirmDeleteDevice() {
        val target = uiControlState.value.deletingDevice ?: return
        viewModelScope.launch {
            repository.deleteDevice(target)
            pingStatusMap.update { it - target.id }
            sendStateMap.update { it - target.id }
            uiControlState.update { it.copy(deletingDevice = null) }
            showSnackbar("Đã xoá ${target.name}")

            // Đồng bộ lại trạng thái Widget nếu widget đang trỏ tới máy vừa xoá
            WolWidget.updateAllWidgets(appContext)
        }
    }

    fun consumeSnackbar() {
        uiControlState.update { it.copy(snackbarMessage = null) }
    }

    private fun showSnackbar(message: String) {
        uiControlState.update { it.copy(snackbarMessage = message) }
    }

    private fun updateSendState(deviceId: Long, state: WakeSendState) {
        sendStateMap.update { it + (deviceId to state) }
    }

    companion object {
        fun provideFactory(
            repository: DeviceRepository,
            appContext: Context
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(repository, appContext.applicationContext) as T
            }
        }
    }
}
