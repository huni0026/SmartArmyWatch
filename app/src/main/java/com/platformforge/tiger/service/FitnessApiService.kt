package com.platformforge.tiger.service

import android.util.Log
import com.platformforge.tiger.data.model.fitness.FitnessStatusResponse
import com.platformforge.tiger.network.RetrofitClient

/**
 * Fitness API Service
 *
 * Retrofit 기반으로 구현되어 EncryptionInterceptor가 자동 적용됨:
 * - X-KCMVP-Session-Id 헤더 자동 추가
 * - Request/Response 자동 암호화/복호화
 */
class FitnessApiService {
    companion object {
        private const val TAG = "FitnessApiService"
    }

    private val api: FitnessRetrofitService by lazy {
        RetrofitClient.createService(FitnessRetrofitService::class.java)
    }

    /**
     * 나의 체력 측정 현황 조회
     * GET /smartwatch/fitness/my-status
     */
    suspend fun getMyFitnessStatus(): FitnessStatusResponse? {
        return try {
            Log.d(TAG, "========================================")
            Log.d(TAG, "Requesting fitness status")
            Log.d(TAG, "Endpoint: GET /smartwatch/fitness/my-status")

            val response = api.getMyFitnessStatus()

            Log.d(TAG, "Response code: ${response.code()}")
            Log.d(TAG, "Response message: ${response.message()}")

            if (response.isSuccessful) {
                val result = response.body()
                if (result != null) {
                    Log.d(TAG, "Fitness status received: ${result.courses.size} courses")
                }
                Log.d(TAG, "========================================")
                result
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "HTTP error: ${response.code()} - ${response.message()}")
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
            Log.e(TAG, "Exception occurred while fetching fitness status", e)
            Log.e(TAG, "Exception type: ${e.javaClass.name}")
            Log.e(TAG, "Exception message: ${e.message}")
            Log.d(TAG, "========================================")
            null
        }
    }
}
