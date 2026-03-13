package com.platformforge.tiger.network

import android.util.Log
import com.platformforge.tiger.manager.AuthManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * 모든 API 요청에 accessToken을 자동으로 추가하는 Interceptor
 *
 * 역할:
 * - 인증이 필요한 API 요청에 Authorization 헤더 추가
 * - 토큰이 없거나 만료된 경우 401 응답이 발생하면 TokenAuthenticator가 처리
 */
class AuthInterceptor : Interceptor {

    companion object {
        private const val TAG = "AuthInterceptor"
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // 인증이 필요 없는 엔드포인트는 토큰 추가하지 않음
        if (shouldSkipAuthentication(originalRequest.url.encodedPath)) {
            return chain.proceed(originalRequest)
        }

        // AuthManager 초기화 체크 - 초기화되지 않았으면 토큰 없이 진행
        if (!AuthManager.isInitialized()) {
            Log.d(TAG, "AuthManager not initialized, proceeding without token")
            return chain.proceed(originalRequest)
        }

        // AuthManager에서 토큰 가져오기
        val token = AuthManager.getAccessToken()

        // 토큰이 없으면 그냥 진행 (401 발생 시 TokenAuthenticator가 처리)
        if (token.isNullOrEmpty()) {
            Log.d(TAG, "No access token available, proceeding without token")
            return chain.proceed(originalRequest)
        }

        // 유효한 토큰으로 요청
        val modifiedRequest = originalRequest.newBuilder()
            .addHeader("Authorization", "Bearer $token")
            .build()

        return chain.proceed(modifiedRequest)
    }

    /**
     * 인증을 건너뛰어야 하는 엔드포인트인지 확인
     */
    private fun shouldSkipAuthentication(path: String): Boolean {
        return path.contains("/auth/login") ||
               path.contains("/auth/refresh") ||
               path.contains("/auth/register")
    }
}