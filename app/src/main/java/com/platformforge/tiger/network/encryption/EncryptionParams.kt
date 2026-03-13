package com.platformforge.tiger.network.encryption

/**
 * 구간 암호화 파라미터
 * 서버에서 /kcmvp/init API를 통해 획득
 */
data class EncryptionParams(
    val sessionId: String,        // KCMVP 세션 ID
    val serverCert: ByteArray,    // RSA 공개키 인증서 (PEM → ByteArray)
    val expiresAt: Long           // 파라미터 만료 시간 (밀리초)
) {
    companion object {
        const val DEFAULT_EXPIRY_MS = 30 * 60 * 1000L  // 30분
    }

    fun isExpired(): Boolean = System.currentTimeMillis() > expiresAt

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as EncryptionParams

        if (sessionId != other.sessionId) return false
        if (!serverCert.contentEquals(other.serverCert)) return false
        if (expiresAt != other.expiresAt) return false

        return true
    }

    override fun hashCode(): Int {
        var result = sessionId.hashCode()
        result = 31 * result + serverCert.contentHashCode()
        result = 31 * result + expiresAt.hashCode()
        return result
    }
}

/**
 * KCMVP 세션 초기화 응답
 * POST /kcmvp/init
 */
data class KcmvpInitResponse(
    val sessionId: String,
    val serverCert: String,       // PEM 형식
    val expiresAt: String,        // ISO 8601 형식 (예: "2025-12-23T10:08:16.973424289")
    val success: Boolean,
    val message: String?
)

/**
 * 세션 검증 응답
 * POST /kcmvp/session/validate
 */
data class SessionValidateResponse(
    val valid: Boolean,
    val message: String?
)

/**
 * 세션 폐기 응답
 * POST /kcmvp/session/revoke
 */
data class SessionRevokeResponse(
    val success: Boolean,
    val message: String?
)
