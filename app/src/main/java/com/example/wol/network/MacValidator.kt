package com.example.wol.network

/**
 * Kết quả kiểm tra tính hợp lệ của địa chỉ MAC.
 */
sealed interface MacValidationResult {
    data class Valid(
        val normalizedMac: String,
        val bytes: ByteArray
    ) : MacValidationResult {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Valid) return false
            return normalizedMac == other.normalizedMac && bytes.contentEquals(other.bytes)
        }

        override fun hashCode(): Int {
            return 31 * normalizedMac.hashCode() + bytes.contentHashCode()
        }
    }

    data class Invalid(val errorMessage: String) : MacValidationResult
}

/**
 * Kiểm tra định dạng MAC (hỗ trợ dấu : hoặc -) và chuyển đổi sang mảng 6 byte.
 */
object MacValidator {

    private val MAC_COLON_REGEX = Regex("^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$")
    private val MAC_DASH_REGEX = Regex("^([0-9A-Fa-f]{2}-){5}[0-9A-Fa-f]{2}$")

    fun validate(rawMac: String): MacValidationResult {
        val trimmed = rawMac.trim()
        if (trimmed.isEmpty()) {
            return MacValidationResult.Invalid("Vui lòng nhập địa chỉ MAC.")
        }

        if (trimmed.contains(":") && trimmed.contains("-")) {
            return MacValidationResult.Invalid("Không trộn lẫn dấu ':' và '-' trong địa chỉ MAC.")
        }

        val isValidFormat = MAC_COLON_REGEX.matches(trimmed) || MAC_DASH_REGEX.matches(trimmed)
        if (!isValidFormat) {
            return MacValidationResult.Invalid(
                "MAC không hợp lệ. Định dạng đúng gồm 6 cặp hex, ví dụ: AA:BB:CC:DD:EE:FF hoặc AA-BB-CC-DD-EE-FF."
            )
        }

        val parts = trimmed.split(':', '-')
        val macBytes = ByteArray(6) { index ->
            parts[index].toInt(16).toByte()
        }

        // Chuẩn hoá về chữ in hoa ngăn cách bằng dấu ':'
        val normalized = parts.joinToString(":") { it.uppercase() }
        return MacValidationResult.Valid(normalizedMac = normalized, bytes = macBytes)
    }
}
