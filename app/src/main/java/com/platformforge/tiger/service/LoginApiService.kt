package com.platformforge.tiger.service

import android.util.Log
import com.platformforge.tiger.network.ApiConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

data class TraineeInfo(
    val armyNo: String,
    val hunNo: String,
    val hunName: String,
    val eduYear: Int,
    val gisu: String,
    val eduRgmn: Int,
    val eduCmpn: Int,
    val eduPltn: Int,
    val eduSqud: Int,
    val watchId: String,
    val inStatus: Int
)

class LoginApiService {
    companion object {
        private const val TAG = "LoginApiService"
        private const val TRAINEE_ENDPOINT = "/smartwatch/trainee"
    }

    suspend fun getTraineeInfo(deviceId: String): TraineeInfo? {
        return withContext(Dispatchers.IO) {
            try {
                val fullUrl = "${ApiConstants.BaseUrl.MAIN_API_BASE}$TRAINEE_ENDPOINT/$deviceId"
                Log.d(TAG, "Requesting trainee info URL: $fullUrl")

                val url = URL(fullUrl)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 5000
                connection.readTimeout = 10000

                Log.d(TAG, "Trainee info connection established, waiting for response...")

                val responseCode = connection.responseCode
                Log.d(TAG, "Trainee info response code: $responseCode")

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val reader = BufferedReader(InputStreamReader(connection.inputStream))
                    val response = reader.readText()
                    reader.close()

                    Log.d(TAG, "Trainee info response received: $response")
                    parseTraineeInfo(response)
                } else {
                    Log.e(TAG, "Trainee info HTTP error: $responseCode")
                    null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Trainee info exception occurred", e)
                null
            }
        }
    }

    private fun parseTraineeInfo(jsonString: String): TraineeInfo? {
        return try {
            Log.d(TAG, "Parsing trainee info JSON: $jsonString")

            val jsonObject = JSONObject(jsonString)

            val traineeInfo = TraineeInfo(
                armyNo = jsonObject.getString("armyNo"),
                hunNo = jsonObject.getString("hunNo"),
                hunName = jsonObject.getString("hunName"),
                eduYear = jsonObject.getInt("eduYear"),
                gisu = jsonObject.getString("gisu"),
                eduRgmn = jsonObject.getInt("eduRgmn"),
                eduCmpn = jsonObject.getInt("eduCmpn"),
                eduPltn = jsonObject.getInt("eduPltn"),
                eduSqud = jsonObject.getInt("eduSqud"),
                watchId = jsonObject.getString("watchId"),
                inStatus = jsonObject.getInt("inStatus")
            )

            Log.d(TAG, "Parsed trainee info - armyNo: ${traineeInfo.armyNo}, hunName: ${traineeInfo.hunName}, hunNo: ${traineeInfo.hunNo}")
            traineeInfo
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing trainee info JSON", e)
            null
        }
    }
}