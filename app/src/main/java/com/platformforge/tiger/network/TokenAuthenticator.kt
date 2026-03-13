package com.platformforge.tiger.network

import android.util.Log
import com.google.gson.Gson
import com.platformforge.tiger.manager.AuthManager
import com.platformforge.tiger.service.AuthApiService
import com.platformforge.tiger.service.RefreshTokenRequest
import com.platformforge.tiger.utils.MqttConstants
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * 401 응답을 받았을 때 자동으로 토큰을 갱신하는 Authenticator
 *
 * 주의: AUTH_FAILED 에러 코드를 받은 경우 토큰 갱신을 시도하지 않음
 */
class TokenAuthenticator : Authenticator {

    private val gson = Gson()

    companion object {
        private const val TAG = "TokenAuthenticator"
        private const val ERROR_CODE_AUTH_FAILED = "AUTH_FAILED"
    }

    override fun authenticate(route: Route?, response: Response): Request? {
        // 이미 재시도한 경우 null 반환하여 무한 루프 방지
        if (response.request.header("Authorization-Retry") != null) {
            return null
        }

        // 로그인 엔드포인트는 갱신하지 않음
        if (response.request.url.encodedPath.contains("/auth/login") ||
            response.request.url.encodedPath.contains("/auth/refresh")) {
            return null
        }

        // AUTH_FAILED 에러 코드 확인
        // 이 경우 토큰 갱신을 시도하지 않음 (토큰이 유효하지 않거나 계정 문제)
        if (isAuthFailedError(response)) {
            Log.w(TAG, "AUTH_FAILED error detected - skipping token refresh")
            return null
        }

        // refreshToken 가져오기
        val refreshToken = AuthManager.getRefreshToken()
        if (refreshToken.isNullOrEmpty()) {
            Log.w(TAG, "No refresh token available")
            return null
        }

        // 토큰 갱신 시도
        return runBlocking {
            try {
                // 별도의 Retrofit 인스턴스를 사용하여 토큰 갱신
                // (현재 Interceptor를 거치지 않도록)
                val authService = RetrofitClient.createAuthServiceWithoutInterceptor()
                val refreshResponse = authService.refreshToken(
                    RefreshTokenRequest(refreshToken)
                )

                if (refreshResponse.isSuccessful) {
                    refreshResponse.body()?.let { tokenResponse ->
                        // 새 토큰 저장
                        AuthManager.saveTokens(
                            tokenResponse.accessToken,
                            refreshToken, // refreshToken은 그대로 유지
                            tokenResponse.expiresIn
                        )

                        // 새 토큰으로 원래 요청 재시도
                        response.request.newBuilder()
                            .removeHeader("Authorization")
                            .addHeader("Authorization", "Bearer ${tokenResponse.accessToken}")
                            .addHeader("Authorization-Retry", "true") // 재시도 표시
                            .build()
                    }
                } else {
                    // 갱신 실패 시
                    Log.e(TAG, "Token refresh failed: ${response.code}")
                    null
                }
            } catch (e: Exception) {
                // 네트워크 오류 등 예외 발생 시
                Log.e(TAG, "Error during token refresh", e)
                null
            }
        }
    }

    /**
     * 응답이 AUTH_FAILED 에러인지 확인
     */
    private fun isAuthFailedError(response: Response): Boolean {
        try {
            // 응답 본문을 읽기 위해 복사 (원본 response는 한 번만 읽을 수 있음)
            val responseBody = response.peekBody(Long.MAX_VALUE).string()

            if (responseBody.isNullOrEmpty()) {
                return false
            }

            // JSON 파싱하여 error code 확인
            val errorResponse = gson.fromJson(responseBody, Map::class.java)

            // error.code 또는 code 필드에서 AUTH_FAILED 확인
            val errorCode = when {
                errorResponse.containsKey("error") -> {
                    val error = errorResponse["error"] as? Map<*, *>
                    error?.get("code") as? String
                }
                errorResponse.containsKey("code") -> {
                    errorResponse["code"] as? String
                }
                else -> null
            }

            if (errorCode == ERROR_CODE_AUTH_FAILED) {
                Log.w(TAG, "AUTH_FAILED error code found in response")
                return true
            }

            return false
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing error response", e)
            return false
        }
    }
}