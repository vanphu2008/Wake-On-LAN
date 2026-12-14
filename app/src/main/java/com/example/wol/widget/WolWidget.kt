package com.example.wol.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.wol.R
import com.example.wol.WolApplication
import com.example.wol.ui.auth.BiometricWakeActivity

object WolWidgetKeys {
    val DEVICE_ID = longPreferencesKey("widget_device_id")
    val DEVICE_NAME = stringPreferencesKey("widget_device_name")
    val DEVICE_MAC = stringPreferencesKey("widget_device_mac")
}

class WolWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = runCatching {
            GlanceAppWidgetManager(context).getAppWidgetId(id)
        }.getOrDefault(0)

        provideContent {
            val prefs = currentState<Preferences>()
            val deviceId = prefs[WolWidgetKeys.DEVICE_ID] ?: -1L
            val deviceName = prefs[WolWidgetKeys.DEVICE_NAME] ?: "Chưa chọn máy"
            val deviceMac = prefs[WolWidgetKeys.DEVICE_MAC] ?: "Nhấn để cấu hình"

            GlanceTheme {
                WolWidgetContent(
                    context = context,
                    appWidgetId = appWidgetId,
                    deviceId = deviceId,
                    deviceName = deviceName,
                    deviceMac = deviceMac
                )
            }
        }
    }

    @Composable
    private fun WolWidgetContent(
        context: Context,
        appWidgetId: Int,
        deviceId: Long,
        deviceName: String,
        deviceMac: String
    ) {
        // Tạo Intent riêng biệt theo từng widget bằng Uri để Android không dùng nhầm PendingIntent
        val clickIntent = if (deviceId > 0L) {
            Intent(context, BiometricWakeActivity::class.java).apply {
                data = Uri.parse("wol://wake/$deviceId/$appWidgetId")
                putExtra(BiometricWakeActivity.EXTRA_DEVICE_ID, deviceId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        } else {
            Intent(context, WolWidgetConfigActivity::class.java).apply {
                data = Uri.parse("wol://config/$appWidgetId")
                putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(20.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = GlanceModifier.defaultWeight()
            ) {
                Text(
                    text = deviceName,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = deviceMac,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.width(10.dp))

            // Nút nguồn tròn kích hoạt Activity xác thực vân tay trong suốt
            Box(
                modifier = GlanceModifier
                    .size(46.dp)
                    .cornerRadius(23.dp)
                    .background(GlanceTheme.colors.primary)
                    .clickable(actionStartActivity(clickIntent)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_power_widget),
                    contentDescription = "Bật $deviceName",
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
                    modifier = GlanceModifier.size(24.dp)
                )
            }
        }
    }

    companion object {
        /**
         * Đồng bộ lại tên và MAC trên tất cả Widget đang hiển thị sau khi sửa hoặc xoá máy trong App.
         */
        suspend fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val repository = (appContext as WolApplication).container.repository
            val manager = GlanceAppWidgetManager(appContext)
            val glanceIds = manager.getGlanceIds(WolWidget::class.java)

            glanceIds.forEach { glanceId ->
                updateAppWidgetState(
                    context = appContext,
                    definition = PreferencesGlanceStateDefinition,
                    glanceId = glanceId
                ) { prefs ->
                    val savedId = prefs[WolWidgetKeys.DEVICE_ID] ?: -1L
                    val latestDevice = if (savedId > 0L) repository.getDeviceById(savedId) else null

                    prefs.toMutablePreferences().apply {
                        if (latestDevice != null) {
                            this[WolWidgetKeys.DEVICE_NAME] = latestDevice.name
                            this[WolWidgetKeys.DEVICE_MAC] = latestDevice.macAddress
                        } else if (savedId > 0L) {
                            this[WolWidgetKeys.DEVICE_ID] = -1L
                            this[WolWidgetKeys.DEVICE_NAME] = "Máy đã bị xoá"
                            this[WolWidgetKeys.DEVICE_MAC] = "Vui lòng tạo lại widget"
                        }
                    }
                }
                WolWidget().update(appContext, glanceId)
            }
        }
    }
}
