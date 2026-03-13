package com.platformforge.tiger.service

import android.util.Log
import com.platformforge.tiger.data.model.common.InitialMessage
import com.platformforge.tiger.data.model.trainingevaluation.TrainingEvaluationResponse
import com.platformforge.tiger.network.RetrofitClient
import com.platformforge.tiger.utils.LogTags

/**
 * 교육 훈련 API Service
 *
 * Retrofit 기반으로 구현되어 EncryptionInterceptor가 자동 적용됨:
 * - X-KCMVP-Session-Id 헤더 자동 추가
 * - Request/Response 자동 암호화/복호화
 */
class TrainingEvaluationApiService {
    companion object {
        private const val TAG = LogTags.TRAINING_EVALUATION_API
    }

    private val api: TrainingEvaluationRetrofitService by lazy {
        RetrofitClient.createService(TrainingEvaluationRetrofitService::class.java)
    }

    /**
     * 초기 메시지 목록 조회
     * GET /smartwatch/training-evaluation/initial-messages
     */
    suspend fun getInitialMessages(): List<InitialMessage> {
        return try {
            Log.d(TAG, "========================================")
            Log.d(TAG, "Starting API request")
            Log.d(TAG, "Endpoint: GET /smartwatch/training-evaluation/initial-messages")

            val response = api.getInitialMessages()

            Log.d(TAG, "Response code: ${response.code()}")
            Log.d(TAG, "Response message: ${response.message()}")

            if (response.isSuccessful) {
                val result = response.body() ?: emptyList()
                Log.d(TAG, "Successfully parsed ${result.size} messages")
                Log.d(TAG, "========================================")
                result
            } else {
                Log.e(TAG, "HTTP error: ${response.code()} - ${response.message()}")
                val errorBody = response.errorBody()?.string()
                if (errorBody != null) {
                    Log.e(TAG, "Error response body: $errorBody")
                }
                Log.d(TAG, "========================================")
                emptyList()
            }
        } catch (e: java.net.UnknownHostException) {
            Log.e(TAG, "Unknown host - cannot resolve server address", e)
            Log.d(TAG, "========================================")
            emptyList()
        } catch (e: java.net.SocketTimeoutException) {
            Log.e(TAG, "Socket timeout - server did not respond in time", e)
            Log.d(TAG, "========================================")
            emptyList()
        } catch (e: java.io.IOException) {
            Log.e(TAG, "IO Exception - network communication error", e)
            Log.d(TAG, "========================================")
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected exception occurred", e)
            Log.e(TAG, "Exception type: ${e.javaClass.name}")
            Log.e(TAG, "Exception message: ${e.message}")
            Log.d(TAG, "========================================")
            emptyList()
        }
    }

    /**
     * 교육 훈련 일정 목록 조회
     * GET /smartwatch/training-evaluation/list?date={date}
     *
     * @param date 조회할 날짜 (YYYY-MM-DD 형식)
     * @return TrainingEvaluationResponse 또는 null
     */
    suspend fun getTrainingEvaluationList(date: String): TrainingEvaluationResponse? {
        return try {
            Log.d(TAG, "========================================")
            Log.d(TAG, "Starting Training Evaluation List API request")
            Log.d(TAG, "Endpoint: GET /smartwatch/training-evaluation/list")
            Log.d(TAG, "Date parameter: $date")

            val response = api.getTrainingEvaluationList(date)

            Log.d(TAG, "Response code: ${response.code()}")
            Log.d(TAG, "Response message: ${response.message()}")

            if (response.isSuccessful) {
                val result = response.body()
                if (result != null) {
                    Log.d(TAG, "Successfully parsed training evaluation data")
                    Log.d(TAG, "Week: ${result.week}, DateInfo: ${result.dateInfo}")
                    Log.d(TAG, "Evaluation items count: ${result.evaluationItems.size}")
                }
                Log.d(TAG, "========================================")
                result
            } else {
                Log.e(TAG, "HTTP error: ${response.code()} - ${response.message()}")
                val errorBody = response.errorBody()?.string()
                if (errorBody != null) {
                    Log.e(TAG, "Error response body: $errorBody")
                }
                Log.d(TAG, "========================================")
                null
            }
        } catch (e: java.net.UnknownHostException) {
            Log.e(TAG, "Unknown host - cannot resolve server address", e)
            Log.d(TAG, "========================================")
            null
        } catch (e: java.net.SocketTimeoutException) {
            Log.e(TAG, "Socket timeout - server did not respond in time", e)
            Log.d(TAG, "========================================")
            null
        } catch (e: java.io.IOException) {
            Log.e(TAG, "IO Exception - network communication error", e)
            Log.d(TAG, "========================================")
            null
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected exception occurred", e)
            Log.e(TAG, "Exception type: ${e.javaClass.name}")
            Log.e(TAG, "Exception message: ${e.message}")
            Log.d(TAG, "========================================")
            null
        }
    }
}
