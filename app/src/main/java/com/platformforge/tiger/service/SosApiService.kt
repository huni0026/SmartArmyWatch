package com.platformforge.tiger.service

import android.util.Log
import com.platformforge.tiger.data.model.sos.SosRequest
import com.platformforge.tiger.data.model.sos.SosResponse
import com.platformforge.tiger.network.RetrofitClient
import com.platformforge.tiger.utils.LogTags

/**
 * SOS API Service
 *
 * Retrofit 기반으로 구현되어 EncryptionInterceptor가 자동 적용됨:
 * - X-KCMVP-Session-Id 헤더 자동 추가
 * - Request/Response 자동 암호화/복호화
 */
class SosApiService {
    companion object {
        private const val TAG = LogTags.SOS_API
    }

    private val api: SosRetrofitService by lazy {
        RetrofitClient.createService(SosRetrofitService::class.java)
    }

    /**
     * SOS 긴급 요청 전송
     * @param request SOS 요청 데이터 (GPS 또는 비콘)
     * @return SOS 응답 (성공/실패 여부)
     */
    suspend fun sendSosRequest(request: SosRequest): SosResponse? {
        return try {
            Log.d(TAG, "========================================")
            Log.d(TAG, "Sending SOS request")
            Log.d(TAG, "Endpoint: POST /smartwatch/sos/request")
            Log.d(TAG, "Payload: latitude=${request.latitude}, longitude=${request.longitude}, beaconId=${request.beaconId}")

            val response = api.sendSosRequest(request)

            Log.d(TAG, "Response code: ${response.code()}")
            Log.d(TAG, "Response message: ${response.message()}")

            if (response.isSuccessful) {
                val result = response.body()
                if (result != null) {
                    Log.d(TAG, "SOS request successful: sosId=${result.sosId}, message=${result.message}")
                }
                Log.d(TAG, "========================================")
                result ?: SosResponse(success = true, message = "SOS 요청이 성공적으로 전송되었습니다")
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "HTTP error: ${response.code()} - ${response.message()}")
                if (errorBody != null) {
                    Log.e(TAG, "Error response body: $errorBody")
                }
                Log.d(TAG, "========================================")
                SosResponse(success = false, message = "SOS 요청 실패 (HTTP ${response.code()})")
            }
        } catch (e: java.net.UnknownHostException) {
            Log.e(TAG, "Unknown host - cannot resolve server address", e)
            Log.d(TAG, "========================================")
            SosResponse(success = false, message = "네트워크 오류: 서버에 연결할 수 없습니다")
        } catch (e: java.net.SocketTimeoutException) {
            Log.e(TAG, "Socket timeout - server did not respond in time", e)
            Log.d(TAG, "========================================")
            SosResponse(success = false, message = "네트워크 오류: 서버 응답 시간 초과")
        } catch (e: java.io.IOException) {
            Log.e(TAG, "IO Exception - network communication error", e)
            Log.d(TAG, "========================================")
            SosResponse(success = false, message = "네트워크 오류: ${e.message}")
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected exception occurred", e)
            Log.e(TAG, "Exception type: ${e.javaClass.name}")
            Log.e(TAG, "Exception message: ${e.message}")
            Log.d(TAG, "========================================")
            SosResponse(success = false, message = "네트워크 오류: ${e.message}")
        }
    }
}
