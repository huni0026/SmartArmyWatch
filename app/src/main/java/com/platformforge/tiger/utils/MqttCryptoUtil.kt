package com.platformforge.tiger.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * MQTT 메시지 암호화/복호화 유틸리티
 *
 * SmartArmyMessageBridge 서버와 동일한 AES-256-GCM 방식 사용
 * 암호화 키는 EncryptedSharedPreferences에 안전하게 저장
 *
 * @author SmartArmy Team
 * @since 2025-12-17
 */
object MqttCryptoUtil {
    private const val TAG = "MqttCryptoUtil"

    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val GCM_IV_LENGTH = 12          // 12바이트 IV
    private const val GCM_TAG_LENGTH = 128        // 128비트 인증 태그
    private const val ENCRYPTED_PREFIX = "ENC:"   // 암호문 식별자

    private const val PREFS_NAME = "mqtt_crypto_prefs"
    private const val KEY_ENCRYPTION_KEY = "mqtt_encryption_key"

    private const val DEFAULT_KEY = "XHgeYemBSUXe2KbjC2OAw60Ax82jt1dI4rmbzM9N2TU="

    private lateinit var securePrefs: SharedPreferences
    private val secureRandom = SecureRandom()

    private var isInitialized = false

    /**
     * MqttCryptoUtil 초기화
     * Application.onCreate()에서 호출 필요
     *
     * @param context Application Context
     */
    fun init(context: Context) {
        if (isInitialized) {
            Log.d(TAG, "Already initialized")
            return
        }

        try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            securePrefs = EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            // 키가 없으면 기본 키 저장
            if (getEncryptionKey() == null) {
                saveEncryptionKey(DEFAULT_KEY)
                Log.d(TAG, "Default encryption key saved to secure storage")
            }

            isInitialized = true
            Log.d(TAG, "MqttCryptoUtil initialized successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize MqttCryptoUtil", e)
            throw e
        }
    }

    /**
     * 암호화 키 저장
     */
    private fun saveEncryptionKey(key: String) {
        securePrefs.edit().putString(KEY_ENCRYPTION_KEY, key).apply()
    }

    /**
     * 암호화 키 조회
     */
    private fun getEncryptionKey(): String? {
        return securePrefs.getString(KEY_ENCRYPTION_KEY, null)
    }

    /**
     * 메시지 암호화
     *
     * @param plainText 평문 메시지 (JSON)
     * @return 암호문 (ENC:<Base64>)
     * @throws IllegalStateException MqttCryptoUtil이 초기화되지 않은 경우
     */
    fun KCMVPencrypt(plainText: String): String {
        if (!isInitialized) {
            throw IllegalStateException("MqttCryptoUtil not initialized. Call init() first.")
        }

        val base64Key = getEncryptionKey()
            ?: throw IllegalStateException("Encryption key not found")

        // 1. 키 디코딩
        val keyBytes = Base64.decode(base64Key, Base64.NO_WRAP)
        require(keyBytes.size == 32) { "AES-256 키는 32바이트여야 합니다" }
        val secretKey = SecretKeySpec(keyBytes, "AES")

        // 2. IV 생성 (매번 새로운 랜덤 값)
        val iv = ByteArray(GCM_IV_LENGTH)
        secureRandom.nextBytes(iv)

        // 3. AES-GCM 암호화
        val cipher = Cipher.getInstance(ALGORITHM)
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec)

        val cipherText = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        // 4. IV + Ciphertext 결합
        val combined = ByteArray(iv.size + cipherText.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(cipherText, 0, combined, iv.size, cipherText.size)

        // 5. Base64 인코딩 + prefix 추가
        val result = ENCRYPTED_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)

        // 로그 출력
        Log.d(TAG, "┌─────────────────────────────────────────────────")
        Log.d(TAG, "│ 🔐 MQTT 메시지 암호화")
        Log.d(TAG, "│ 평문 길이: ${plainText.length} bytes")
        Log.d(TAG, "│ 평문 미리보기: ${plainText.take(100)}${if (plainText.length > 100) "..." else ""}")
        Log.d(TAG, "│ 암호문 길이: ${result.length} bytes")
        Log.d(TAG, "│ 암호문 미리보기: ${result.take(50)}...")
        Log.d(TAG, "└─────────────────────────────────────────────────")

        return result
    }

    /**
     * 메시지 복호화
     *
     * @param cipherText 암호문 (ENC:<Base64>) 또는 평문
     * @return 복호화된 평문
     * @throws IllegalStateException MqttCryptoUtil이 초기화되지 않은 경우
     */
    fun KCMVPdecrypt(cipherText: String): String {
        if (!isInitialized) {
            throw IllegalStateException("MqttCryptoUtil not initialized. Call init() first.")
        }

        // 1. 평문인 경우 그대로 반환 (하위 호환성)
        if (!isEncrypted(cipherText)) {
            Log.d(TAG, "┌─────────────────────────────────────────────────")
            Log.d(TAG, "│ 📨 MQTT 메시지 수신 (평문)")
            Log.d(TAG, "│ 메시지 길이: ${cipherText.length} bytes")
            Log.d(TAG, "│ 메시지 미리보기: ${cipherText.take(100)}${if (cipherText.length > 100) "..." else ""}")
            Log.d(TAG, "└─────────────────────────────────────────────────")
            return cipherText
        }

        val base64Key = getEncryptionKey()
            ?: throw IllegalStateException("Encryption key not found")

        try {
            // 2. 키 디코딩
            val keyBytes = Base64.decode(base64Key, Base64.NO_WRAP)
            val secretKey = SecretKeySpec(keyBytes, "AES")

            // 3. prefix 제거 후 Base64 디코딩
            val encoded = cipherText.removePrefix(ENCRYPTED_PREFIX)
            val combined = Base64.decode(encoded, Base64.NO_WRAP)

            // 4. IV와 Ciphertext 분리
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
            val encryptedData = combined.copyOfRange(GCM_IV_LENGTH, combined.size)

            // 5. AES-GCM 복호화
            val cipher = Cipher.getInstance(ALGORITHM)
            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)

            val decrypted = cipher.doFinal(encryptedData)
            val result = String(decrypted, Charsets.UTF_8)

            // 로그 출력
            Log.d(TAG, "┌─────────────────────────────────────────────────")
            Log.d(TAG, "│ 🔓 MQTT 메시지 복호화 성공")
            Log.d(TAG, "│ 암호문 길이: ${cipherText.length} bytes")
            Log.d(TAG, "│ 복호화 결과 길이: ${result.length} bytes")
            Log.d(TAG, "│ 복호화 결과 미리보기: ${result.take(100)}${if (result.length > 100) "..." else ""}")
            Log.d(TAG, "└─────────────────────────────────────────────────")

            return result
        } catch (e: Exception) {
            Log.e(TAG, "┌─────────────────────────────────────────────────")
            Log.e(TAG, "│ ❌ MQTT 메시지 복호화 실패")
            Log.e(TAG, "│ 암호문 길이: ${cipherText.length} bytes")
            Log.e(TAG, "│ 오류: ${e.message}")
            Log.e(TAG, "└─────────────────────────────────────────────────", e)
            // 복호화 실패 시 원본 반환 (잘못된 형식이거나 키 불일치)
            return cipherText
        }
    }

    /**
     * 암호문 여부 판별
     *
     * @param message 메시지
     * @return true if encrypted (starts with "ENC:")
     */
    fun isEncrypted(message: String): Boolean {
        return message.startsWith(ENCRYPTED_PREFIX)
    }

    /**
     * 초기화 상태 확인
     */
    fun isReady(): Boolean = isInitialized
}
