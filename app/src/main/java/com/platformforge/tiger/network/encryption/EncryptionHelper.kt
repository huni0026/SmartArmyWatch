package com.platformforge.tiger.network.encryption
import com.platformforge.tiger.encryption.EncryptionManager


import android.util.Log
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection

/**
 * HttpURLConnection 기반 레거시 서비스를 위한 KCMVP 암호화 헬퍼
 *
 * 사용법:
 * 1. addEncryptionHeaders(connection) - KCMVP 헤더 추가
 * 2. writeEncryptedBody(connection, payload) - 암호화된 본문 전송
 * 3. readDecryptedResponse(connection) - 응답 복호화
 */
object EncryptionHelper {
    private const val TAG = "EncryptionHelper"

    /**
     * KCMVP 암호화 헤더 추가
     * X-KCMVP-Session-Id, X-KCMVP-Envelope 헤더를 추가
     *
     * @param connection HttpURLConnection 객체
     */
    fun addEncryptionHeaders(connection: HttpURLConnection) {
        val headers = EncryptionManager.getEncryptionHeaders()
        if (headers.isEmpty()) {
            Log.w(TAG, "No encryption headers available")
            return
        }

        headers.forEach { (key, value) ->
            connection.setRequestProperty(key, value)
        }
        Log.d(TAG, "Added KCMVP headers: ${headers.keys}")
    }

    /**
     * POST 요청의 JSON Body 암호화 및 전송
     * 요청 형식: { "encData": "암호문" }
     *
     * @param connection HttpURLConnection 객체
     * @param jsonPayload 암호화할 JSON 문자열
     */
    fun writeEncryptedBody(connection: HttpURLConnection, jsonPayload: String) {
        // KCMVP 헤더 자동 추가
        addEncryptionHeaders(connection)

        val encryptedData = EncryptionManager.encrypt(jsonPayload)

        val finalPayload = if (encryptedData != null) {
            JSONObject().apply {
                put("encData", encryptedData)
            }.toString()
        } else {
            Log.w(TAG, "Encryption failed, sending plain text")
            jsonPayload
        }

        OutputStreamWriter(connection.outputStream).use { writer ->
            writer.write(finalPayload)
            writer.flush()
        }
    }

    /**
     * Response Body 읽기 및 복호화
     * 응답 형식: { "encData": "암호문" }
     *
     * @param connection HttpURLConnection 객체
     * @return 복호화된 응답 문자열, 실패 시 null
     */
    fun readDecryptedResponse(connection: HttpURLConnection): String? {
        return try {
            val inputStream = if (connection.responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val responseBody = BufferedReader(InputStreamReader(inputStream)).use {
                it.readText()
            }

            if (responseBody.isEmpty()) return null

            // 디버그: 원본 응답 출력 (처음 500자만)
            Log.d(TAG, "========== RESPONSE DEBUG ==========")
            Log.d(TAG, "Response length: ${responseBody.length}")
            Log.d(TAG, "Response preview: ${responseBody.take(500)}")
            Log.d(TAG, "X-KCMVP-Envelope header: ${connection.getHeaderField(EncryptionManager.HEADER_ENVELOPE)}")
            Log.d(TAG, "=====================================")

            // 서버 응답에서 encData 추출
            val cipherText = try {
                val jsonObj = JSONObject(responseBody)
                jsonObj.optString("encData", responseBody)
            } catch (e: Exception) {
                responseBody
            }

            EncryptionManager.decrypt(cipherText) ?: responseBody
        } catch (e: Exception) {
            Log.e(TAG, "Error reading decrypted response", e)
            null
        }
    }

    /**
     * 암호화 적용 여부 확인
     *
     * @param url 요청 URL
     * @return 암호화 필요 여부
     */
    fun shouldEncrypt(url: String): Boolean {
        return EncryptionManager.shouldEncrypt(url)
    }
}
