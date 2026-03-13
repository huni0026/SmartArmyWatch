package com.platformforge.tiger.service

import android.util.Log
import com.platformforge.tiger.network.ApiServiceProvider

/**
 * LoginApiService의 Retrofit 버전
 * 기존 HttpURLConnection 대신 Retrofit을 사용하며 자동으로 accessToken이 추가됨
 */
class LoginService {
    companion object {
        private const val TAG = "LoginService"
    }

    private val api = ApiServiceProvider.loginRetrofitService

    suspend fun getTraineeInfo(deviceId: String): TraineeInfo? {
        return try {
            Log.d(TAG, "Requesting trainee info for deviceId: $deviceId")
            val response = api.getTraineeInfo(deviceId)

            if (response.isSuccessful) {
                val traineeInfo = response.body()
                Log.d(TAG, "Trainee info received: ${traineeInfo?.hunName}")
                traineeInfo
            } else {
                Log.e(TAG, "Trainee info HTTP error: ${response.code()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Trainee info exception occurred", e)
            null
        }
    }
}