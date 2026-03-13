package com.platformforge.tiger.network.encryption
import com.platformforge.tiger.encryption.EncryptionManager

import android.util.Log
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject

/**
 * OkHttp Interceptor for KCMVP Channel Encryption
 *
 * Request:
 * - Headers: X-KCMVP-Session-Id, X-KCMVP-Envelope: {암호화된 Session ID}
 * - Body: 평문 JSON → { "encData": "암호문" }
 *
 * Response:
 * - Body: { "encData": "암호문" } → 복호화된 평문 JSON
 */
class EncryptionInterceptor : Interceptor {

    companion object {
        private const val TAG = "KCMVP"
        private val JSON_MEDIA_TYPE = "application/json; charset=UTF-8".toMediaType()
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val path = originalRequest.url.encodedPath

        // 암호화 필요 여부 확인
        if (!EncryptionManager.shouldEncrypt(path)) {
            Log.d(TAG, "Skipping encryption for: $path")
            return chain.proceed(originalRequest)
        }

        // KCMVP 헤더 추가
        val requestWithHeaders = addEncryptionHeaders(originalRequest)

        // Request 암호화
        val encryptedRequest = encryptRequest(requestWithHeaders)

        // 요청 실행
        val response = chain.proceed(encryptedRequest ?: requestWithHeaders)

        // Response 복호화
        return decryptResponse(response)
    }

    /**
     * KCMVP 암호화 헤더 추가
     */
    private fun addEncryptionHeaders(request: Request): Request {
        val headers = EncryptionManager.getEncryptionHeaders()
        if (headers.isEmpty()) {
            Log.w(TAG, "No encryption headers available")
            return request
        }

        val builder = request.newBuilder()
        headers.forEach { (key, value) ->
            builder.addHeader(key, value)
        }
        Log.d(TAG, "Added KCMVP headers: ${headers.keys}")
        return builder.build()
    }

    /**
     * Request Body 암호화
     */
    private fun encryptRequest(request: Request): Request? {
        val body = request.body ?: return request  // Body가 없으면 원본 반환

        try {
            // 원본 Body 읽기
            val buffer = Buffer()
            body.writeTo(buffer)
            val originalJson = buffer.readUtf8()

            if (originalJson.isEmpty()) return request

            Log.i(TAG, "========== REQUEST ENCRYPTION ==========")
            Log.d(TAG, "Path: ${request.url.encodedPath}")
            Log.d(TAG, "Original (plaintext): ${originalJson.take(200)}${if (originalJson.length > 200) "..." else ""}")
            Log.d(TAG, "Original length: ${originalJson.length} chars")

            // 암호화
            val encryptedData = EncryptionManager.encrypt(originalJson)
                ?: run {
                    Log.e(TAG, "❌ Encryption FAILED, proceeding with original request")
                    return request
                }

            // 암호화된 데이터를 JSON으로 래핑
            val encryptedPayload = JSONObject().apply {
                put("encData", encryptedData)
            }.toString()

            Log.d(TAG, "Encrypted (ciphertext): ${encryptedData.take(100)}...")
            Log.d(TAG, "Encrypted length: ${encryptedPayload.length} chars")
            Log.i(TAG, "✅ Request encryption SUCCESS")

            // 새 Request 생성
            return request.newBuilder()
                .method(request.method, encryptedPayload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
        } catch (e: Exception) {
            Log.e(TAG, "Request encryption error", e)
            return null
        }
    }

    /**
     * Response Body 복호화
     * 서버 응답 형식: { "encData": "암호문" }
     */
    private fun decryptResponse(response: Response): Response {
        val responseBody = response.body ?: return response

        try {
            val encryptedJson = responseBody.string()

            if (encryptedJson.isEmpty()) return response

            Log.i(TAG, "========== RESPONSE DECRYPTION ==========")
            Log.d(TAG, "HTTP Status: ${response.code}")
            Log.d(TAG, "Raw response: ${encryptedJson.take(300)}${if (encryptedJson.length > 300) "..." else ""}")
            Log.d(TAG, "Raw response length: ${encryptedJson.length} chars")

            // 서버 응답에서 encData 추출
            val cipherText = try {
                val jsonObj = JSONObject(encryptedJson)
                val extracted = jsonObj.optString("encData", "")
                if (extracted.isNotEmpty()) {
                    Log.d(TAG, "✅ encData field found - Response IS encrypted")
                    extracted
                } else {
                    Log.d(TAG, "⚠️ No encData field - Response is NOT encrypted (plaintext)")
                    encryptedJson
                }
            } catch (e: Exception) {
                Log.d(TAG, "⚠️ Not JSON format - Response is NOT encrypted (plaintext)")
                encryptedJson  // JSON이 아니면 전체를 암호문으로 처리
            }

            // 복호화 시도 (암호화된 응답인 경우에만)
            val isEncrypted = cipherText != encryptedJson
            if (!isEncrypted) {
                Log.i(TAG, "📝 Plaintext response - no decryption needed")
                Log.i(TAG, "=========================================")
                return response.newBuilder()
                    .body(encryptedJson.toResponseBody(responseBody.contentType()))
                    .build()
            }

            // 복호화
            val decryptedJson = EncryptionManager.decrypt(cipherText)
                ?: run {
                    Log.e(TAG, "❌ Decryption FAILED, returning original response")
                    Log.i(TAG, "=========================================")
                    return response.newBuilder()
                        .body(encryptedJson.toResponseBody(responseBody.contentType()))
                        .build()
                }

            Log.d(TAG, "Decrypted (plaintext): ${decryptedJson.take(300)}${if (decryptedJson.length > 300) "..." else ""}")
            Log.d(TAG, "Decrypted length: ${decryptedJson.length} chars")
            Log.i(TAG, "✅ Response decryption SUCCESS")
            Log.i(TAG, "=========================================")

            // 새 Response 생성
            return response.newBuilder()
                .body(decryptedJson.toResponseBody(responseBody.contentType()))
                .build()
        } catch (e: Exception) {
            Log.e(TAG, "❌ Response decryption error", e)
            return response
        }
    }
}
