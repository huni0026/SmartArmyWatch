package com.platformforge.tiger.service

import android.util.Log
import com.platformforge.tiger.data.model.religion.ReligionOption
import com.platformforge.tiger.data.model.religion.ReligionOptionResponse
import com.platformforge.tiger.network.ApiConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class ReligionApiService {
    companion object {
        private const val TAG = "ReligionApiService"
        private const val INITIAL_MESSAGES_ENDPOINT = "/smartwatch/interviews/initial-messages"
        private const val RELIGION_OPTION_ENDPOINT = "/smartwatch/religion-options"
    }

    suspend fun getReligionOptions(): ReligionOptionResponse? {
        return withContext(Dispatchers.IO) {
            try {
                val fullUrl = "${ApiConstants.BaseUrl.MAIN_API_BASE}$RELIGION_OPTION_ENDPOINT"

                val url = URL(fullUrl)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 5000
                connection.readTimeout = 10000

                val responseCode = connection.responseCode

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val reader = BufferedReader(InputStreamReader(connection.inputStream))
                    val response = reader.readText()
                    reader.close()

                    Log.d(TAG, "ReligionOption received: $response")

                    parseReligionOptionResponse(response)
                } else {
                    Log.e(TAG, "ReligionOption HTTP error: $responseCode"
                    )
                    null
                }
            } catch (e: Exception) {
                Log.e(TAG, "ReligionOption exception occurred", e)
                null
            }
        }
    }

    private fun parseReligionOptionResponse(jsonString: String): ReligionOptionResponse? {
        return try {
            Log.d(TAG, "Parsing ReligionOption JSON: $jsonString")

            val jsonObject = JSONObject(jsonString)
            val religionsArray = jsonObject.getJSONArray("religions")

            val religions = mutableListOf<ReligionOption>()
            for (i in 0 until religionsArray.length()) {
                val religionObj = religionsArray.getJSONObject(i)
                religions.add(ReligionOption(
                    id = religionObj.getString("id"),
                    displayOrder = religionObj.getInt("displayOrder"),
                    useYn = religionObj.getBoolean("useYn"),
                    value = religionObj.getString("value")
                ))
            }

            val religionResponse = ReligionOptionResponse(
                religions = religions
            )

            Log.d(TAG, "Parsed religions: ${religionResponse.religions.size} options")
            religionResponse
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing religion options JSON", e)
            null
        }
    }
}