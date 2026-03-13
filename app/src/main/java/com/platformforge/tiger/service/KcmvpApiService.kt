package com.platformforge.tiger.service

import com.platformforge.tiger.network.encryption.KcmvpInitResponse
import com.platformforge.tiger.network.encryption.SessionRevokeResponse
import com.platformforge.tiger.network.encryption.SessionValidateResponse
import retrofit2.Response
import retrofit2.http.POST

/**
 * KCMVP 구간 암호화 API 서비스
 *
 * 세션 관리 API:
 * - /kcmvp/init: 세션 초기화 (sessionId, serverCert 획득)
 * - /kcmvp/session/validate: 세션 유효성 검증
 * - /kcmvp/session/revoke: 세션 폐기 (로그아웃 시)
 */
interface KcmvpApiService {

    /**
     * KCMVP 세션 초기화
     * 서버에서 sessionId와 serverCert를 생성하여 반환
     *
     * Headers: Authorization: Bearer {JWT_TOKEN}
     */
    @POST("/kcmvp/init")
    suspend fun initSession(): Response<KcmvpInitResponse>

    /**
     * 세션 유효성 검증
     */
    @POST("/kcmvp/session/validate")
    suspend fun validateSession(): Response<SessionValidateResponse>

    /**
     * 세션 폐기 (로그아웃 시 호출)
     */
    @POST("/kcmvp/session/revoke")
    suspend fun revokeSession(): Response<SessionRevokeResponse>
}
