package com.platformforge.tiger.network.encryption
import com.platformforge.tiger.encryption.EncryptionManager

import android.util.Log
import com.platformforge.tiger.network.RetrofitClient
import com.platformforge.tiger.service.KcmvpApiService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * KCMVP 세션 관리자
 *
 * 책임:
 * 1. POST /kcmvp/init 호출하여 세션 초기화
 * 2. 주기적 자동 갱신 (25분 주기)
 * 3. EncryptionManager에 파라미터 설정
 * 4. 세션 검증 및 폐기 관리
 */
object EncryptionParamsManager {
    private const val TAG = "KCMVP"
    private const val REFRESH_INTERVAL_MS = 25 * 60 * 1000L  // 25분

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var refreshJob: Job? = null


    /**
     * ISO 8601 형식의 날짜 문자열을 밀리초(epoch time)로 변환
     * 예: "2025-12-23T10:08:16.973424289" -> 밀리초
     */
    private fun parseIso8601ToMillis(isoString: String): Long {
        return try {
            // 나노초가 포함된 ISO 8601 형식 파싱
            val instant = Instant.parse(isoString + "Z")
            instant.toEpochMilli()
        } catch (e: DateTimeParseException) {
            try {
                // Z가 없는 로컬 시간 형식 파싱
                val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
                val localDateTime = LocalDateTime.parse(isoString, formatter)
                localDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            } catch (e2: DateTimeParseException) {
                Log.e(TAG, "날짜 파싱 실패: $isoString", e2)
                // 파싱 실패 시 30분 후 만료로 기본값 설정
                System.currentTimeMillis() + EncryptionParams.DEFAULT_EXPIRY_MS
            }
        }
    }

    /**
     * KCMVP 세션 초기화
     * POST /kcmvp/init 호출하여 sessionId, serverCert 획득
     *
     * @return 성공 여부
     */
    suspend fun initSession(): Boolean {
        Log.i(TAG, "========================================")
        Log.i(TAG, "KCMVP 세션 초기화 시작")
        Log.i(TAG, "========================================")

        return try {
            val api = RetrofitClient.createPlainService(KcmvpApiService::class.java)
            Log.d(TAG, "API 서비스 생성 완료")

            Log.i(TAG, "POST /kcmvp/init")
            val initResponse = api.initSession()

            Log.i("KCMVP", "📡 HTTP status = ${initResponse.code()}")
            Log.i("KCMVP", "📡 response body = ${initResponse.body()}")


            Log.d(TAG, "서버 응답 수신: HTTP ${initResponse.code()}")

            if (!initResponse.isSuccessful) {
                Log.e(TAG, "KCMVP 세션 초기화 실패: ${initResponse.code()} - ${initResponse.message()}")
                return false
            }

            val initResult = initResponse.body()
            if (initResult == null || !initResult.success) {
                Log.e(TAG, "서버 응답 실패: ${initResult?.message}")
                return false
            }

            Log.d(TAG, "수신된 sessionId: ${initResult.sessionId}")
            Log.d(TAG, "수신된 만료 시간 (원본): ${initResult.expiresAt}")

            // ISO 8601 문자열을 밀리초로 변환
            val expiresAtMillis = parseIso8601ToMillis(initResult.expiresAt)
            Log.d(TAG, "세션 만료 시간: ${java.util.Date(expiresAtMillis)}")

            // EncryptionManager에 파라미터 설정
            EncryptionManager.setEncryptionParams(
                sessionId = initResult.sessionId,
                serverCertPem = initResult.serverCert,
                expiresAt = expiresAtMillis
            )

            Log.i(TAG, "========================================")
            Log.i(TAG, "KCMVP 세션 초기화 완료")
            Log.i(TAG, "암호화 통신 준비 완료")
            Log.i(TAG, "========================================")
            true
        } catch (e: Exception) {
            Log.e(TAG, "========================================")
            Log.e(TAG, "KCMVP 세션 초기화 예외 발생", e)
            Log.e(TAG, "========================================")
            false
        }
    }

    /**
     * 세션 유효성 검증
     * POST /kcmvp/session/validate
     *
     * @return 유효 여부
     */
    suspend fun validateSession(): Boolean {
        return try {
            val api = RetrofitClient.createPlainService(KcmvpApiService::class.java)
            val response = api.validateSession()

            if (response.isSuccessful) {
                response.body()?.valid ?: false
            } else {
                Log.e(TAG, "Session validation failed: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error validating session", e)
            false
        }
    }

    /**
     * 세션 폐기 (로그아웃 시 호출)
     * POST /kcmvp/session/revoke
     *
     * @return 성공 여부
     */
    suspend fun revokeSession(): Boolean {
        return try {
            val api = RetrofitClient.createPlainService(KcmvpApiService::class.java)
            val response = api.revokeSession()

            if (response.isSuccessful && response.body()?.success == true) {
                EncryptionManager.clear()
                Log.d(TAG, "KCMVP session revoked")
                true
            } else {
                Log.e(TAG, "Failed to revoke session: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error revoking session", e)
            false
        }
    }

    /**
     * 자동 갱신 시작 (25분 주기)
     */
    fun startAutoRefresh() {
        stopAutoRefresh()

        refreshJob = scope.launch {
            Log.d(TAG, "Auto refresh started")

            while (isActive) {
                delay(REFRESH_INTERVAL_MS)

                if (EncryptionManager.needsRefresh()) {
                    Log.d(TAG, "Refreshing KCMVP session...")
                    val success = initSession()
                    if (!success) {
                        Log.w(TAG, "Failed to refresh KCMVP session, will retry next cycle")
                    }
                }
            }
        }
    }

    /**
     * 자동 갱신 중지
     */
    fun stopAutoRefresh() {
        refreshJob?.cancel()
        refreshJob = null
        Log.d(TAG, "Auto refresh stopped")
    }

    /**
     * 즉시 갱신 시도
     */
    fun refreshNow() {
        scope.launch {
            initSession()
        }
    }

    /**
     * 하위 호환성을 위한 래퍼 메서드
     * @deprecated initSession() 사용 권장
     */
    @Deprecated("Use initSession() instead", ReplaceWith("initSession()"))
    suspend fun fetchAndSetParams(): Boolean = initSession()
}
