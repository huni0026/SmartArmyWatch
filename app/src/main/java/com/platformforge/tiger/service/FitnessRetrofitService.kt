package com.platformforge.tiger.service

import com.platformforge.tiger.data.model.fitness.FitnessStatusResponse
import retrofit2.Response
import retrofit2.http.GET

/**
 * Fitness API Retrofit Interface
 *
 * RetrofitClient를 통해 사용되며 EncryptionInterceptor가 자동 적용됨:
 * - X-KCMVP-Session-Id 헤더 자동 추가
 * - Request/Response 자동 암호화/복호화
 */
interface FitnessRetrofitService {

    /**
     * 나의 체력 측정 현황 조회
     * GET /smartwatch/fitness/my-status
     */
    @GET("smartwatch/fitness/my-status")
    suspend fun getMyFitnessStatus(): Response<FitnessStatusResponse>
}
