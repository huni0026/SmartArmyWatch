package com.platformforge.tiger.service

import com.platformforge.tiger.data.model.common.HealthCheckResponse
import retrofit2.Response
import retrofit2.http.GET

/**
 * 헬스체크 API 서비스
 * 서버 상태 확인을 위한 공통 API
 */
interface HealthApiService {
    /**
     * 서버 헬스 체크
     * @return 서버 상태 응답
     */
    @GET("api/server/health")
    suspend fun checkHealth(): Response<HealthCheckResponse>
}
