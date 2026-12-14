package com.example.wol.ui.auth

import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.example.wol.WolApplication
import com.example.wol.data.local.DeviceEntity
import kotlinx.coroutines.launch

/**
 * Activity trong suốt mở từ Widget màn hình chính.
 * Yêu cầu xác thực vân tay (hoặc PIN/Mật khẩu dự phòng) trước khi gửi Magic Packet.
 */
class BiometricWakeActivity : FragmentActivity() {

    companion object {
        const val EXTRA_DEVICE_ID = "extra_device_id"
        private const val ALLOWED_AUTHENTICATORS = BIOMETRIC_STRONG or DEVICE_CREDENTIAL
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        disableWindowTransition()
        super.onCreate(savedInstanceState)

        val deviceId = intent.getLongExtra(EXTRA_DEVICE_ID, -1L)
        if (deviceId <= 0L) {
            showToastAndFinish("Widget chưa được gắn với máy tính hợp lệ.")
            return
        }

        // Chỉ khởi chạy hộp thoại xác thực 1 lần khi tạo Activity
        if (savedInstanceState == null) {
            loadDeviceAndAuthenticate(deviceId)
        }
    }

    private fun loadDeviceAndAuthenticate(deviceId: Long) {
        val repository = (application as WolApplication).container.repository

        lifecycleScope.launch {
            val device = repository.getDeviceById(deviceId)
            if (device == null) {
                showToastAndFinish("Máy tính này đã bị xoá khỏi danh sách.")
                return@launch
            }

            if (!canAuthenticateDevice()) {
                return@launch
            }

            showBiometricPrompt(device)
        }
    }

    private fun canAuthenticateDevice(): Boolean {
        val biometricManager = BiometricManager.from(this)
        return when (biometricManager.canAuthenticate(ALLOWED_AUTHENTICATORS)) {
            BiometricManager.BIOMETRIC_SUCCESS -> true
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                showToastAndFinish("Thiết bị chưa cài đặt vân tay hoặc mã PIN khoá màn hình.")
                false
            }
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
                showToastAndFinish("Cảm biến sinh trắc học hiện không khả dụng.")
                false
            }
            else -> {
                showToastAndFinish("Không thể khởi tạo xác thực bảo mật.")
                false
            }
        }
    }

    private fun showBiometricPrompt(device: DeviceEntity) {
        val executor = ContextCompat.getMainExecutor(this)

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                sendMagicPacketAndClose(device)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                val isUserCancel = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                    errorCode == BiometricPrompt.ERROR_CANCELED

                if (isUserCancel) {
                    finishSilently()
                } else {
                    showToastAndFinish("Xác thực thất bại: $errString")
                }
            }
        }

        val biometricPrompt = BiometricPrompt(this, executor, callback)

        // Lưu ý: Không gọi setNegativeButtonText khi đã dùng DEVICE_CREDENTIAL
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Xác thực bật máy tính")
            .setSubtitle("${device.name} (${device.macAddress})")
            .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    private fun sendMagicPacketAndClose(device: DeviceEntity) {
        val repository = (application as WolApplication).container.repository

        lifecycleScope.launch {
            val result = repository.wakeDevice(device)
            val message = result.fold(
                onSuccess = { "Đã gửi lệnh bật ${device.name}" },
                onFailure = { err -> "Lỗi gửi Magic Packet: ${err.localizedMessage ?: "Thất bại"}" }
            )
            showToastAndFinish(message)
        }
    }

    private fun showToastAndFinish(message: String) {
        Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        finishSilently()
    }

    private fun finishSilently() {
        finish()
        disableWindowTransition()
    }

    private fun disableWindowTransition() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}
