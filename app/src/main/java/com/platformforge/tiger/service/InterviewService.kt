package com.platformforge.tiger.service

import android.util.Log
import com.platformforge.tiger.data.model.common.InitialMessage
import com.platformforge.tiger.data.model.common.InterviewConfrimResult
import com.platformforge.tiger.data.model.interview.*
import com.platformforge.tiger.network.ApiServiceProvider
import com.platformforge.tiger.utils.DateTimeHelper
import java.io.EOFException
import java.time.LocalDateTime

/**
 * InterviewApiService의 Retrofit 버전
 * 기존 HttpURLConnection 대신 Retrofit을 사용하며 자동으로 accessToken이 추가됨
 */
class InterviewService {
    companion object {
        private const val TAG = "InterviewService"
    }

    private val api = ApiServiceProvider.interviewRetrofitService

    suspend fun getInitialMessages(): List<InitialMessage> {
        return try {
            Log.d(TAG, "Requesting initial messages...")
            val response = api.getInitialMessages()

            if (response.isSuccessful) {
                val messages = response.body() ?: emptyList()
                Log.d(TAG, "Received ${messages.size} messages")
                // useYn이 true인 것만 필터링하고 정렬
                messages.filter { it.useYn }
                    .sortedWith(compareBy({ it.displayOrder }, { messages.indexOf(it) }))
            } else {
                Log.e(TAG, "HTTP error: ${response.code()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception occurred", e)
            emptyList()
        }
    }

    suspend fun getSchedule(): InterviewSchedule? {
        return try {
            Log.d(TAG, "======================================")
            Log.d(TAG, "GET /smartwatch/schedule - Request")
            Log.d(TAG, "======================================")

            val response = api.getSchedule()

            Log.d(TAG, "======================================")
            Log.d(TAG, "GET /smartwatch/schedule - Response")
            Log.d(TAG, "HTTP Status Code: ${response.code()}")
            Log.d(TAG, "Success: ${response.isSuccessful}")

            if (response.isSuccessful) {
                val scheduleResponse = response.body()

                // 빈 응답 body 처리 (null인 경우)
                if (scheduleResponse == null) {
                    Log.w(TAG, "Response body is null (empty response from server)")
                    Log.d(TAG, "Returning empty InterviewSchedule")
                    Log.d(TAG, "======================================")
                    return InterviewSchedule(
                        interviewPlans = emptyList(),
                        interviewRequests = emptyList()
                    )
                }

                Log.d(TAG, "Raw Response: $scheduleResponse")
                Log.d(TAG, "interviewPlans: ${scheduleResponse.interviewPlans}")
                Log.d(TAG, "interviewRequests: ${scheduleResponse.interviewRequests}")

                // Response DTO를 도메인 모델로 변환
                val plans = scheduleResponse.interviewPlans?.mapNotNull { it.toDomainModel() } ?: emptyList()
                val requests = scheduleResponse.interviewRequests?.mapNotNull { it.toDomainModel() } ?: emptyList()

                Log.d(TAG, "Converted interviewPlans: $plans")
                Log.d(TAG, "Converted interviewRequests: $requests")

                val result = InterviewSchedule(
                    interviewPlans = plans,
                    interviewRequests = requests
                )

                Log.d(TAG, "Final InterviewSchedule: $result")
                Log.d(TAG, "======================================")
                result
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "Error Body: $errorBody")
                Log.d(TAG, "======================================")
                InterviewSchedule(
                    interviewPlans = emptyList(),
                    interviewRequests = emptyList()
                )
            }
        } catch (e: EOFException) {
            // 서버가 0-byte body를 반환하는 경우 (일정이 없을 때)
            Log.w(TAG, "======================================")
            Log.w(TAG, "GET /smartwatch/schedule - Empty Response")
            Log.w(TAG, "Server returned 0-byte body (no schedule data)")
            Log.w(TAG, "This is expected when there are no scheduled interviews")
            Log.w(TAG, "======================================")
            InterviewSchedule(
                interviewPlans = emptyList(),
                interviewRequests = emptyList()
            )
        } catch (e: Exception) {
            Log.e(TAG, "======================================")
            Log.e(TAG, "GET /smartwatch/schedule - Exception")
            Log.e(TAG, "Exception: ${e.javaClass.simpleName}")
            Log.e(TAG, "Message: ${e.message}")
            Log.e(TAG, "Stack trace:", e)
            Log.e(TAG, "======================================")
            InterviewSchedule(
                interviewPlans = emptyList(),
                interviewRequests = emptyList()
            )
        }
    }

    suspend fun getInterviewReasons(): List<InterviewReasonItem> {
        return try {
            Log.d(TAG, "Requesting interview reasons...")
            val response = api.getInterviewReasons()

            if (response.isSuccessful) {
                val reasons = response.body() ?: emptyList()
                Log.d(TAG, "Received interview reasons: ${reasons.size} items")
                reasons
            } else {
                Log.e(TAG, "Interview reasons HTTP error: ${response.code()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Interview reasons exception occurred", e)
            emptyList()
        }
    }

    suspend fun sendInterviewRequest(payload: InterviewRequestPayload): InterviewRequestResponse? {
        return try {
            Log.d(TAG, "======================================")
            Log.d(TAG, "POST /smartwatch/interviews/request - Request")
            Log.d(TAG, "itvwKind: ${payload.itvwKind}")
            Log.d(TAG, "======================================")

            val response = api.sendInterviewRequest(payload)

            Log.d(TAG, "======================================")
            Log.d(TAG, "POST /smartwatch/interviews/request - Response")
            Log.d(TAG, "HTTP Status Code: ${response.code()}")
            Log.d(TAG, "Success: ${response.isSuccessful}")

            if (response.isSuccessful) {
                val responseBody = response.body()
                Log.d(TAG, "Response Body: $responseBody")
                Log.d(TAG, "Interview request completed successfully")
                Log.d(TAG, "======================================")
                responseBody
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "Error Body: $errorBody")
                Log.e(TAG, "Interview request failed with HTTP ${response.code()}")
                Log.d(TAG, "======================================")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "======================================")
            Log.e(TAG, "POST /smartwatch/interviews/request - Exception")
            Log.e(TAG, "Exception: ${e.javaClass.simpleName}")
            Log.e(TAG, "Message: ${e.message}")
            Log.e(TAG, "Stack trace:", e)
            Log.e(TAG, "======================================")
            null
        }
    }

    suspend fun confirmInterview(watchId: String, itvwReqDt: LocalDateTime): InterviewConfrimResult? {
        return try {
            val formattedDate = DateTimeHelper.formatDateTime(itvwReqDt)
            Log.d(TAG, "Confirming interview - watchId: $watchId, itvwReqDt: $formattedDate")

            val response = api.confirmInterview(watchId)

            if (response.isSuccessful) {
                val confirmResponse = response.body()
                Log.d(TAG, "Interview confirmation successful")
                confirmResponse?.toDomainModel()
            } else {
                Log.e(TAG, "Confirm interview HTTP error: ${response.code()}")
                if (response.code() == 400) {
                    val errorBody = response.errorBody()?.string()
                    Log.e(TAG, "Error response: $errorBody")
                }
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Confirm interview exception occurred", e)
            null
        }
    }
}