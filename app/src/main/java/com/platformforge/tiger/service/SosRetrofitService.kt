package com.platformforge.tiger.service

import com.platformforge.tiger.data.model.sos.SosRequest
import com.platformforge.tiger.data.model.sos.SosResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * SOS API Retrofit Interface
 *
 * RetrofitClient를 통해 사용되며 EncryptionInterceptor가 자동 적용됨:
 * - X-KCMVP-Session-Id 헤더 자동 추가
 * - Request/Response 자동 암호화/복호화
 */
interface SosRetrofitService {

    /**
     * SOS 긴급 요청 전송
     * POST /smartwatch/sos/request
     *
     * @param request SOS 요청 데이터 (GPS 또는 비콘)
     */
    @POST("smartwatch/sos/request")
    suspend fun sendSosRequest(@Body request: SosRequest): Response<SosResponse>
}
