package com.platformforge.tiger.service

import com.platformforge.tiger.data.model.work.DutyScheduleResponse
import retrofit2.Response
import retrofit2.http.GET

/**
 * 근무 관련 Retrofit API 서비스
 */
interface WorkRetrofitService {

    /**
     * 나의 근무 일정 조회
     * GET /api/smartwatch/duty-schedule/my
     *
     * @return 현재/이전/다음 근무 일정
     */
    @GET("/api/smartwatch/duty-schedule/my")
    suspend fun getMyDutySchedule(): Response<DutyScheduleResponse>
}
