package com.platformforge.tiger.encryption

import android.content.Context
import android.util.Base64
import java.nio.charset.Charset
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * 미들웨어(AES-256-GCM)와 호환되는 구간암호화 구현체
 *
 * 포맷:
 *  - encrypt 결과: "ENC:" + Base64( IV(12 bytes) + (ciphertext + gcmTag) )
 *  - decrypt 입력이 ENC:로 시작하지 않으면 그대로 반환 (하위호환)
 *
 * 요구사항:
 *  - AES 키(32 bytes)를 Base64 문자열로 제공해야 함 (mqtt.encryption.key 와 동일)
 */
object EncryptionManager {

    @Volatile private var kcmvpSessionId: String? = null
    @Volatile private var kcmvpServerCertPem: String? = null
    @Volatile private var kcmvpExpiresAtMillis: Long? = null


    private const val PREFIX = "ENC:"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_SIZE_BYTES = 12           // GCM 표준 12바이트
    private const val TAG_LENGTH_BITS = 128        // 16바이트 태그
    private val UTF8: Charset = Charsets.UTF_8

    const val HEADER_SESSION_ID = "X-KCMVP-Session-Id"
    const val HEADER_ENVELOPE = "X-KCMVP-Envelope"

    @Volatile
    private var secretKey: SecretKey? = null

    private val secureRandom = SecureRandom()

    /**
     * ✅ 현재 코드의 호출: EncryptionManager.init(sid = this) 를 그대로 받기 위한 오버로드
     * - 여기서는 앱 내에서 키를 가져와 초기화.
     *
     * 키 주입 방법(권장):
     * - BuildConfig.ENCRYPTION_KEY_BASE64 또는
     * - resources/strings.xml 또는
     * - local.properties + buildConfigField
     *
     * 아래 DEFAULT_KEY_BASE64 를 네 미들웨어 mqtt.encryption.key 와 같은 값으로 교체해도 됨(개발용).
     */
    fun init(sid: Context) {
        // TODO: 가장 안전/권장: BuildConfig로 주입
        // 예: initWithBase64Key(BuildConfig.ENCRYPTION_KEY_BASE64)

        // ✅ 임시(개발용): 여기 값을 미들웨어 mqtt.encryption.key(Base64)로 교체
        initWithBase64Key(DEFAULT_KEY_BASE64)
    }

    /** 혹시 다른 곳에서 init(context=...)로 호출해도 받도록 */
    // fun init(context: Context) = init(sid = context)

    /** 외부에서 키를 직접 주입하고 싶을 때 */
    fun initWithBase64Key(base64Key: String) {
        val keyBytes = try {
            Base64.decode(base64Key, Base64.DEFAULT)
        } catch (e: Exception) {
            throw IllegalArgumentException("Encryption key is not valid Base64.", e)
        }

        // AES-256이면 32 bytes가 정상
        if (keyBytes.size != 16 && keyBytes.size != 24 && keyBytes.size != 32) {
            throw IllegalArgumentException("AES key length must be 16/24/32 bytes, but was ${keyBytes.size}.")
        }

        secretKey = SecretKeySpec(keyBytes, "AES")
    }

    fun setEncryptionParams(
        sessionId: String?,
        serverCertPem: String?,
        expiresAt: Long?
    ) {
        kcmvpSessionId = sessionId
        kcmvpServerCertPem = serverCertPem
        kcmvpExpiresAtMillis = expiresAt
    }


    // 핵심 로직 (이 함수만 실제 판단)
//    private fun shouldEncryptInternal(urlOrPath: String?): Boolean {
//        // 세션/키 준비 안 됐으면 암호화 X
//        if (!isReady()) return false
//
//        val s = urlOrPath?.lowercase() ?: return true
//
//        // 평문으로 둘 엔드포인트 (필요 시 수정)
//        val plainAllowList = listOf(
//            "/health", "/actuator", "/ping", "/version",
//            "/public", "/swagger", "/openapi"
//        )
//
//        return plainAllowList.none { s.contains(it) }
//    }

    private val PLAIN_ALLOW_LIST = listOf(
        "/smartwatch/auth/login",
        "/smartwatch/auth/change-password",   // ← 실제 경로로 수정
        "/smartwatch/auth/password",          // ← 실제 경로 후보
        "/smartwatch/auth/reset",             // ← 실제 경로 후보
        "/smartwatch/auth/init",   // 혹시 initSession이 따로 있으면 이것도
        "/health", "/actuator", "/ping", "/version"
    )


    // ✅ 프로젝트가 호출하는 시그니처 1 (String)
    fun shouldEncrypt(url: String): Boolean = shouldEncryptInternal(url)

    // ✅ 혹시 nullable 형태로 부르는 곳 대비
    //fun shouldEncrypt(urlOrPath: String? = null): Boolean = shouldEncryptInternal(urlOrPath)


    private fun shouldEncryptInternal(urlOrPath: String?): Boolean {
        // ✅ HTTP 요청은 모두 암호화하지 않음 (평문)
        return false
    }

//    private fun shouldEncryptInternal(urlOrPath: String?): Boolean {
//        if (!isReady()) return false
//        val s = urlOrPath?.lowercase() ?: return true
//        return PLAIN_ALLOW_LIST.none { s.contains(it) }
//    }


    fun awaitInitialized(timeoutMs: Long = 3_000L, pollIntervalMs: Long = 50L): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (isReady()) return true
            try {
                Thread.sleep(pollIntervalMs)
            } catch (_: InterruptedException) {
                // 인터럽트 되면 현재 상태 반환
                return isReady()
            }
        }
        return isReady()
    }


    fun needsRefresh(bufferMillis: Long = 60_000L): Boolean {
        // 세션이 없으면 초기화 필요
        val sid = kcmvpSessionId
        if (sid.isNullOrBlank()) return true

        val exp = kcmvpExpiresAtMillis ?: return false
        val now = System.currentTimeMillis()

        // 만료 시간이 지났거나, 만료 임박이면 refresh 필요
        return now >= (exp - bufferMillis)
    }

    fun isExpired(): Boolean {
        val exp = kcmvpExpiresAtMillis ?: return false
        return System.currentTimeMillis() >= exp
    }

    //fun isReady(): Boolean = (secretKey != null)

    fun isReady(): Boolean {
        val sid = kcmvpSessionId
        if (sid.isNullOrBlank()) return false

        val exp = kcmvpExpiresAtMillis ?: return true
        return System.currentTimeMillis() < exp
    }

    /**
     * 문자열 암호화: ENC:Base64(IV + encrypted)
     */
    fun encrypt(plainText: String): String {
        val key = secretKey ?: return plainText // 아직 초기화 안 되었으면 평문
        val iv = ByteArray(IV_SIZE_BYTES).also { secureRandom.nextBytes(it) }

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))

        val encrypted = cipher.doFinal(plainText.toByteArray(UTF8))

        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)

        return PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    /**
     * 문자열 복호화: ENC:로 시작하지 않으면 그대로 반환(하위호환)
     */
    fun decrypt(cipherText: String): String {
        val key = secretKey ?: return cipherText
        if (!cipherText.startsWith(PREFIX)) return cipherText

        val raw = cipherText.removePrefix(PREFIX)
        val data = try {
            Base64.decode(raw, Base64.DEFAULT)
        } catch (e: Exception) {
            // 포맷이 이상하면 그대로 반환(운영 정책에 따라 throw로 바꿔도 됨)
            return cipherText
        }

        if (data.size <= IV_SIZE_BYTES) return cipherText

        val iv = data.copyOfRange(0, IV_SIZE_BYTES)
        val encrypted = data.copyOfRange(IV_SIZE_BYTES, data.size)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))

        val decrypted = cipher.doFinal(encrypted)
        return String(decrypted, UTF8)
    }

    /**
     * 바이트 배열 암호화/복호화도 제공 (혹시 호출하는 곳 대비)
     * 포맷은 동일하게 IV + encrypted 를 반환 (prefix 없음)
     */
    fun encrypt(data: ByteArray): ByteArray {
        val key = secretKey ?: return data
        val iv = ByteArray(IV_SIZE_BYTES).also { secureRandom.nextBytes(it) }

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))

        val encrypted = cipher.doFinal(data)

        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        return combined
    }

    fun decrypt(data: ByteArray): ByteArray {
        val key = secretKey ?: return data
        if (data.size <= IV_SIZE_BYTES) return data

        val iv = data.copyOfRange(0, IV_SIZE_BYTES)
        val encrypted = data.copyOfRange(IV_SIZE_BYTES, data.size)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))

        return cipher.doFinal(encrypted)
    }

    /**
     * 네트워크 레이어에서 헤더를 붙이는 구조가 있으면 여기서 제공
     * (미들웨어가 헤더를 요구하는 구조가 아니라면 비워도 됨)
     */
    fun getEncryptionHeaders(): Map<String, String> {
        val headers = mutableMapOf<String, String>()
        val sid = kcmvpSessionId
        if (!sid.isNullOrBlank()) headers[HEADER_SESSION_ID] = sid
        return headers
    }

    /** 로그아웃 시점 등에서 호출되는 clear() 대응 */
    fun clear() {
        // secretKey = null

        kcmvpSessionId = null
        kcmvpServerCertPem = null
        kcmvpExpiresAtMillis = null
    }

    /**
     * ✅ 개발용 임시 키 자리.
     * 여기를 반드시 미들웨어 mqtt.encryption.key(Base64)로 교체해야 "암호화 ON" 통신이 됨.
     *
     * 운영에서는 이 값을 코드에 하드코딩하지 말고 BuildConfig/서버주입 등으로 관리 권장.
     */
    private const val DEFAULT_KEY_BASE64 = "XHgeYemBSUXe2KbjC2OAw60Ax82jt1dI4rmbzM9N2TU="
}
