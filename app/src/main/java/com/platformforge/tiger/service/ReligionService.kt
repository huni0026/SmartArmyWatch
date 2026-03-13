package com.platformforge.tiger.service

import android.util.Log
import com.platformforge.tiger.data.model.common.InitialMessage
import com.platformforge.tiger.data.model.religion.ReligionOptionResponse
import com.platformforge.tiger.network.ApiServiceProvider

/**
 * ReligionApiService의 Retrofit 버전
 * 기존 HttpURLConnection 대신 Retrofit을 사용하며 자동으로 accessToken이 추가됨
 */
class ReligionService {
    companion object {
        private const val TAG = "ReligionService"
    }

    private val api = ApiServiceProvider.religionRetrofitService

    suspend fun getInitialMessages(): List<InitialMessage> {
        return try {
            Log.d(TAG, "Requesting religion initial messages...")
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

    suspend fun getReligionOptions(): ReligionOptionResponse? {
        return try {
            Log.d(TAG, "Requesting religion options...")
            val response = api.getReligionOptions()

            if (response.isSuccessful) {
                val options = response.body()
                Log.d(TAG, "Received religion options: ${options?.religions?.size} options")
                options
            } else {
                Log.e(TAG, "Religion options HTTP error: ${response.code()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Religion options exception occurred", e)
            null
        }
    }
}