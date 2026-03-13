package com.platformforge.tiger.network

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * API 호출 실패 시 재시도 정책을 결정하는 유틸리티
 *
 * 에러 타입에 따라 다음과 같이 처리:
 * - 네트워크 에러: 즉시 재시도
 * - 서버 에러 (5xx): 5초 대기 후 재시도
 * - 인증 에러 (401, 403, AUTH_FAILED): 재시도 안 함
 * - 클라이언트 에러 (4xx): 재시도 안 함
 */
object RetryPolicy {

    private const val TAG = "RetryPolicy"
    private const val SERVER_ERROR_RETRY_DELAY = 5000L // 5초

    /**
     * 재시도 동작을 나타내는 sealed class
     */
    sealed class RetryAction {
        /**
         * 재시도하지 않음
         */
        object NoRetry : RetryAction()

        /**
         * 즉시 재시도 (지연 없음)
         */
        object ImmediateRetry : RetryAction()

        /**
         * 지연 후 재시도
         * @param delayMillis 재시도 전 대기 시간 (밀리초)
         */
        data class DelayedRetry(val delayMillis: Long) : RetryAction()
    }

    /**
     * 에러와 HTTP 상태 코드를 기반으로 재시도 여부 결정
     *
     * @param error 발생한 예외
     * @param httpCode HTTP 상태 코드 (없으면 null)
     * @return 재시도 동작 (NoRetry, ImmediateRetry, DelayedRetry)
     */
    fun shouldRetry(error: Throwable, httpCode: Int?): RetryAction {
        android.util.Log.d(TAG, "Analyzing error for retry policy: ${error.javaClass.simpleName}, HTTP: $httpCode")

        // 1. 네트워크 에러 - 즉시 재시도
        if (isNetworkError(error)) {
            android.util.Log.d(TAG, "Network error detected - immediate retry")
            return RetryAction.ImmediateRetry
        }

        // 2. HTTP 상태 코드 기반 판단
        if (httpCode != null) {
            return when {
                // 서버 에러 (5xx) - 5초 후 재시도
                httpCode in 500..599 -> {
                    android.util.Log.d(TAG, "Server error $httpCode - delayed retry")
                    RetryAction.DelayedRetry(SERVER_ERROR_RETRY_DELAY)
                }

                // 인증 에러 (401, 403) - 재시도 안 함
                httpCode == 401 || httpCode == 403 -> {
                    android.util.Log.d(TAG, "Auth error $httpCode - no retry")
                    RetryAction.NoRetry
                }

                // 클라이언트 에러 (4xx) - 재시도 안 함
                httpCode in 400..499 -> {
                    android.util.Log.d(TAG, "Client error $httpCode - no retry")
                    RetryAction.NoRetry
                }

                // 기타 상태 코드 - 재시도 안 함
                else -> {
                    android.util.Log.d(TAG, "Unknown HTTP code $httpCode - no retry")
                    RetryAction.NoRetry
                }
            }
        }

        // 3. HTTP 코드 없는 일반 예외 - 재시도 안 함
        android.util.Log.d(TAG, "Unknown error type - no retry")
        return RetryAction.NoRetry
    }

    /**
     * 네트워크 관련 에러인지 확인
     */
    private fun isNetworkError(error: Throwable): Boolean {
        return when (error) {
            is SocketTimeoutException,
            is UnknownHostException,
            is IOException -> true
            else -> false
        }
    }

    /**
     * AUTH_FAILED 에러 코드 확인 (에러 메시지나 응답 본문에서)
     *
     * @param errorMessage 에러 메시지 또는 응답 본문
     * @return AUTH_FAILED 포함 여부
     */
    fun isAuthFailedError(errorMessage: String?): Boolean {
        return errorMessage?.contains("AUTH_FAILED", ignoreCase = true) == true
    }
}
