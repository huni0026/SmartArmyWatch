package com.platformforge.tiger.service

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface AuthApiService {
    @POST("/smartwatch/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("/smartwatch/auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<RefreshTokenResponse>

    @POST("/smartwatch/auth/change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<ChangePasswordResponse>

    @POST("/auth/logout")
    suspend fun logout(@Header("Authorization") token: String): Response<Unit>
}

data class LoginRequest(
    val traineeId: String,
    val password: String
)

data class LoginResponse(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val expiresIn: Int,
    val hunName: String,
    val eduRgmn: Int,
    val gisu: String,
    val eduCmpn: Int,
    val battalion: Int,
    val eduPltn: Int,
    val eduSqud: Int,
    val hunNo: String,
    val watchId: String,
    val pwLocked: Int = 1  // 0이면 비밀번호 변경 필요
)

data class RefreshTokenRequest(
    val refreshToken: String
)

data class RefreshTokenResponse(
    val accessToken: String,
    val tokenType: String,
    val expiresIn: Int,
    val message: String,
    val refreshTime: String
)

data class ChangePasswordRequest(
    val newPassword: String
)

data class ChangePasswordResponse(
    val success: Boolean,
    val message: String,
    val timestamp: String
)