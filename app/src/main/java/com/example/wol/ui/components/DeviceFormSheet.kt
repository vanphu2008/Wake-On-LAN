package com.example.wol.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.wol.data.local.DeviceEntity
import com.example.wol.network.MacValidationResult
import com.example.wol.network.MacValidator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceFormSheet(
    editingDevice: DeviceEntity?,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        name: String,
        normalizedMac: String,
        broadcastIp: String,
        port: Int,
        deviceIp: String?,
        createdAt: Long
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by rememberSaveable { mutableStateOf(editingDevice?.name.orEmpty()) }
    var macInput by rememberSaveable { mutableStateOf(editingDevice?.macAddress.orEmpty()) }
    var broadcastIp by rememberSaveable {
        mutableStateOf(editingDevice?.broadcastIp ?: "255.255.255.255")
    }
    var portInput by rememberSaveable {
        mutableStateOf((editingDevice?.port ?: 9).toString())
    }
    var deviceIp by rememberSaveable { mutableStateOf(editingDevice?.deviceIp.orEmpty()) }

    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var macError by rememberSaveable { mutableStateOf<String?>(null) }
    var broadcastError by rememberSaveable { mutableStateOf<String?>(null) }
    var portError by rememberSaveable { mutableStateOf<String?>(null) }

    fun validateAndSubmit() {
        val cleanName = name.trim()
        val macResult = MacValidator.validate(macInput)
        val cleanBroadcast = broadcastIp.trim()
        val parsedPort = portInput.trim().toIntOrNull()

        nameError = if (cleanName.isEmpty()) "Vui lòng nhập tên máy tính." else null
        macError = (macResult as? MacValidationResult.Invalid)?.errorMessage
        broadcastError = if (cleanBroadcast.isEmpty()) "Broadcast IP không được để trống." else null
        portError = if (parsedPort == null || parsedPort !in 1..65535) {
            "Port hợp lệ từ 1 đến 65535 (mặc định 9)."
        } else {
            null
        }

        if (nameError == null &&
            macResult is MacValidationResult.Valid &&
            broadcastError == null &&
            parsedPort != null &&
            portError == null
        ) {
            onSave(
                editingDevice?.id ?: 0L,
                cleanName,
                macResult.normalizedMac,
                cleanBroadcast,
                parsedPort,
                deviceIp.trim().takeIf { it.isNotEmpty() },
                editingDevice?.createdAt ?: System.currentTimeMillis()
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (editingDevice == null) "Thêm máy tính mới" else "Chỉnh sửa thông tin máy",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (nameError != null) nameError = null
                },
                label = { Text("Tên máy (vd: PC Làm Việc)") },
                singleLine = true,
                isError = nameError != null,
                supportingText = nameError?.let { err -> { Text(err) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = macInput,
                onValueChange = {
                    macInput = it
                    // Kiểm tra định dạng MAC ngay khi người dùng nhập
                    val check = MacValidator.validate(it)
                    macError = if (it.isBlank()) null else (check as? MacValidationResult.Invalid)?.errorMessage
                },
                label = { Text("Địa chỉ MAC (dùng : hoặc -)") },
                placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                singleLine = true,
                isError = macError != null,
                supportingText = {
                    Text(
                        macError ?: "Hỗ trợ dấu hai chấm (:) hoặc gạch ngang (-)"
                    )
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = broadcastIp,
                    onValueChange = {
                        broadcastIp = it
                        if (broadcastError != null) broadcastError = null
                    },
                    label = { Text("Broadcast IP") },
                    singleLine = true,
                    isError = broadcastError != null,
                    supportingText = broadcastError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.weight(1.7f)
                )

                OutlinedTextField(
                    value = portInput,
                    onValueChange = {
                        portInput = it
                        if (portError != null) portError = null
                    },
                    label = { Text("Port") },
                    singleLine = true,
                    isError = portError != null,
                    supportingText = portError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = deviceIp,
                onValueChange = { deviceIp = it },
                label = { Text("IP máy trong LAN (tuỳ chọn)") },
                placeholder = { Text("192.168.1.100") },
                singleLine = true,
                supportingText = {
                    Text("Dùng để tự động ping kiểm tra máy đang Online hay Offline")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Huỷ")
                }

                Button(
                    onClick = { validateAndSubmit() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (editingDevice == null) "Lưu máy" else "Cập nhật")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
