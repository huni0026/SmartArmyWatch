package com.platformforge.tiger.service

import android.util.Log
import com.platformforge.tiger.data.model.work.DutySchedule
import com.platformforge.tiger.data.model.work.toDomainModel
import com.platformforge.tiger.network.ApiServiceProvider

/**
 * 근무 관련 비즈니스 로직 서비스
 */
class WorkService {

    private val api: WorkRetrofitService = ApiServiceProvider.workRetrofitService

    companion object {
        private const val TAG = "WorkService"
    }

    /**
     * 나의 근무 일정 조회
     *
     * @return 시간순으로 정렬된 근무 일정 (현재/이전/다음)
     */
    suspend fun getMyDutySchedule(): DutySchedule? {
        return try {
            Log.d(TAG, "GET /api/smartwatch/duty-schedule/my - Request")

            val response = api.getMyDutySchedule()

            if (response.isSuccessful) {
                val dutyScheduleResponse = response.body()
                Log.d(TAG, "GET /api/smartwatch/duty-schedule/my - Success")
                Log.d(TAG, "  Current duty: ${dutyScheduleResponse?.currentDuty != null}")
                Log.d(TAG, "  Next duty: ${dutyScheduleResponse?.nextDuty != null}")

                // DTO를 Domain 모델로 변환
                dutyScheduleResponse?.toDomainModel()
            } else {
                Log.e(TAG, "GET /api/smartwatch/duty-schedule/my - HTTP error: ${response.code()}")
                Log.e(TAG, "  Error body: ${response.errorBody()?.string()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "GET /api/smartwatch/duty-schedule/my - Exception", e)
            Log.e(TAG, "  Exception message: ${e.message}")
            null
        }
    }
}
