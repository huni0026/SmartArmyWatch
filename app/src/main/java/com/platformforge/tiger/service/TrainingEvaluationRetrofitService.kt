package com.platformforge.tiger.service

import com.platformforge.tiger.data.model.common.InitialMessage
import com.platformforge.tiger.data.model.trainingevaluation.TrainingEvaluationResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * 교육 훈련 API Retrofit Interface
 *
 * RetrofitClient를 통해 사용되며 EncryptionInterceptor가 자동 적용됨:
 * - X-KCMVP-Session-Id 헤더 자동 추가
 * - Request/Response 자동 암호화/복호화
 */
interface TrainingEvaluationRetrofitService {

    /**
     * 초기 메시지 목록 조회
     * GET /smartwatch/training-evaluation/initial-messages
     */
    @GET("smartwatch/training-evaluation/initial-messages")
    suspend fun getInitialMessages(): Response<List<InitialMessage>>

    /**
     * 교육 훈련 일정 목록 조회
     * GET /smartwatch/training-evaluation/list?date={date}
     *
     * @param date 조회할 날짜 (YYYY-MM-DD 형식)
     */
    @GET("smartwatch/training-evaluation/list")
    suspend fun getTrainingEvaluationList(@Query("date") date: String): Response<TrainingEvaluationResponse>
}
