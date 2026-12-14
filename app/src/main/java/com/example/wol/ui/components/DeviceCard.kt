package com.example.wol.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.wol.data.local.DeviceEntity
import com.example.wol.ui.main.DeviceItemUiState
import com.example.wol.ui.main.PingStatus
import com.example.wol.ui.main.WakeSendState
import com.example.wol.ui.theme.StatusOfflineRed
import com.example.wol.ui.theme.StatusOnlineGreen
import com.example.wol.ui.theme.StatusUnknownGray
import com.example.wol.ui.theme.SuccessCheckGreen

@Composable
fun DeviceCard(
    item: DeviceItemUiState,
    onPowerClick: (DeviceEntity) -> Unit,
    onEditClick: (DeviceEntity) -> Unit,
    onDeleteClick: (DeviceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val device = item.device

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Khối icon máy tính + chấm tròn hiển thị trạng thái Online/Offline
                DeviceIconWithStatusDot(pingStatus = item.pingStatus)

                Spacer(modifier = Modifier.width(14.dp))

                // Thông tin tên máy, địa chỉ MAC và trạng thái
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = device.macAddress,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    StatusBadgePill(
                        pingStatus = item.pingStatus,
                        deviceIp = device.deviceIp,
                        port = device.port
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Nút nguồn tròn lớn có hiệu ứng xoay/nhấp nháy khi gửi và tick xanh khi hoàn tất
                AnimatedPowerButton(
                    sendState = item.sendState,
                    deviceName = device.name,
                    onClick = { onPowerClick(device) }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Thanh thông số Broadcast & nút Sửa / Xoá gọn gàng bên dưới
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Broadcast: ${device.broadcastIp}:${device.port}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onEditClick(device) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Sửa ${device.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = { onDeleteClick(device) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Xoá ${device.name}",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceIconWithStatusDot(pingStatus: PingStatus) {
    val dotColor by animateColorAsState(
        targetValue = when (pingStatus) {
            PingStatus.ONLINE -> StatusOnlineGreen
            PingStatus.OFFLINE -> StatusOfflineRed
            PingStatus.CHECKING -> MaterialTheme.colorScheme.tertiary
            PingStatus.UNKNOWN -> StatusUnknownGray
        },
        label = "status_dot_color"
    )

    Box(contentAlignment = Alignment.BottomEnd) {
        Surface(
            modifier = Modifier.size(50.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Computer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // Chấm tròn trạng thái ở góc dưới bên phải icon
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(dotColor)
                .border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = CircleShape
                )
        )
    }
}

@Composable
private fun StatusBadgePill(
    pingStatus: PingStatus,
    deviceIp: String?,
    port: Int
) {
    val (label, dotColor) = when (pingStatus) {
        PingStatus.ONLINE -> "Online • ${deviceIp.orEmpty()}" to StatusOnlineGreen
        PingStatus.OFFLINE -> "Offline • ${deviceIp.orEmpty()}" to StatusOfflineRed
        PingStatus.CHECKING -> "Đang kiểm tra IP..." to MaterialTheme.colorScheme.tertiary
        PingStatus.UNKNOWN -> "Chưa đặt IP ping • Port $port" to StatusUnknownGray
    }

    Surface(
        shape = CircleShape,
        color = dotColor.copy(alpha = 0.12f),
        border = BorderStroke(0.5.dp, dotColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = dotColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AnimatedPowerButton(
    sendState: WakeSendState,
    deviceName: String,
    onClick: () -> Unit
) {
    // Hiệu ứng xoay và nhịp thở khi đang gửi gói tin Magic Packet
    val infiniteTransition = rememberInfiniteTransition(label = "sending_transition")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "power_rotation"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "power_pulse"
    )

    val containerColor by animateColorAsState(
        targetValue = when (sendState) {
            WakeSendState.IDLE -> MaterialTheme.colorScheme.primary
            WakeSendState.SENDING -> MaterialTheme.colorScheme.tertiary
            WakeSendState.SUCCESS -> SuccessCheckGreen
        },
        animationSpec = tween(durationMillis = 250),
        label = "power_btn_color"
    )

    val contentColor = when (sendState) {
        WakeSendState.IDLE -> MaterialTheme.colorScheme.onPrimary
        WakeSendState.SENDING -> MaterialTheme.colorScheme.onTertiary
        WakeSendState.SUCCESS -> Color.White
    }

    val buttonScale = if (sendState == WakeSendState.SENDING) pulseScale else 1f

    FilledIconButton(
        onClick = onClick,
        modifier = Modifier
            .size(58.dp)
            .scale(buttonScale),
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        AnimatedContent(
            targetState = sendState,
            transitionSpec = {
                (scaleIn(animationSpec = tween(220)) + fadeIn()) togetherWith
                    (scaleOut(animationSpec = tween(180)) + fadeOut())
            },
            label = "power_icon_transition"
        ) { state ->
            when (state) {
                WakeSendState.IDLE -> {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Bật $deviceName",
                        modifier = Modifier.size(28.dp)
                    )
                }
                WakeSendState.SENDING -> {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Đang gửi Magic Packet tới $deviceName",
                        modifier = Modifier
                            .size(28.dp)
                            .rotate(rotation)
                    )
                }
                WakeSendState.SUCCESS -> {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Đã gửi thành công tới $deviceName",
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}
