package com.platformforge.tiger.utils

import android.content.Context
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest

object DeviceUtils {

    /**
     * 디바이스 고유 ID를 생성합니다.
     * Android ID를 기반으로 하며, 사용할 수 없는 경우 대체 방법을 사용합니다.
     */
    fun getDeviceId(context: Context): String {
        return try {
            // Android ID 사용 (권장 방법)
            val androidId = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ANDROID_ID
            )

            if (androidId != null && androidId != "9774d56d682e549c" && androidId.isNotEmpty()) {
                // Android ID가 유효한 경우 해시화하여 사용
                hashString(androidId)
            } else {
                // Android ID를 사용할 수 없는 경우 디바이스 정보 조합
                val deviceInfo = "${Build.MANUFACTURER}-${Build.MODEL}-${Build.SERIAL}"
                hashString(deviceInfo)
            }
        } catch (e: Exception) {
            // 모든 방법이 실패한 경우 기본값 사용
            "unknown-device-${System.currentTimeMillis()}"
        }
    }

    /**
     * 문자열을 SHA-256으로 해시화합니다.
     */
    private fun hashString(input: String): String {
        return try {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            bytes.joinToString("") { "%02x".format(it) }.substring(0, 16) // 16자리로 제한
        } catch (e: Exception) {
            input.replace("[^a-zA-Z0-9]".toRegex(), "").take(16)
        }
    }
}