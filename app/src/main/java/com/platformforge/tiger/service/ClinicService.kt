package com.platformforge.tiger.service

import android.util.Log
import com.platformforge.tiger.data.model.clinic.MedicalApplicationRequest
import com.platformforge.tiger.data.model.clinic.MedicalApplicationResponse
import com.platformforge.tiger.data.model.clinic.MedicalKind
import com.platformforge.tiger.data.model.common.InitialMessage
import com.platformforge.tiger.network.ApiServiceProvider

/**
 * ClinicApiService의 Retrofit 버전
 * 기존 HttpURLConnection 대신 Retrofit을 사용하며 자동으로 accessToken이 추가됨
 */
class ClinicService {
    companion object {
        private const val TAG = "ClinicService"
    }

    private val api = ApiServiceProvider.clinicRetrofitService

    suspend fun getInitialMessages(): List<InitialMessage> {
        return try {
            Log.d(TAG, "Requesting clinic initial messages...")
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

    suspend fun getMedicalKinds(): List<MedicalKind> {
        return try {
            Log.d(TAG, "Requesting medical kinds...")
            val response = api.getMedicalKinds()

            if (response.isSuccessful) {
                val kinds = response.body() ?: emptyList()
                Log.d(TAG, "Received ${kinds.size} medical kinds")
                kinds
            } else {
                Log.e(TAG, "Medical kinds HTTP error: ${response.code()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Medical kinds exception occurred", e)
            emptyList()
        }
    }

    suspend fun getSymptoms(): List<String> {
        return try {
            Log.d(TAG, "Requesting symptoms...")
            val response = api.getSymptoms()

            if (response.isSuccessful) {
                val symptoms = response.body() ?: emptyList()
                Log.d(TAG, "Received ${symptoms.size} symptoms")
                symptoms
            } else {
                Log.e(TAG, "Symptoms HTTP error: ${response.code()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Symptoms exception occurred", e)
            emptyList()
        }
    }

    suspend fun postMedicalApplication(
        medicalKind: Int,
        consultationNotes: String
    ): MedicalApplicationResponse? {
        return try {
            Log.d(TAG, "Posting medical application - medicalKind: $medicalKind")
            val request = MedicalApplicationRequest(
                medicalKind = medicalKind,
                consultationNotes = consultationNotes
            )
            val response = api.postMedicalApplication(request)

            if (response.isSuccessful) {
                val application = response.body()
                Log.d(TAG, "Medical application created successfully - id: ${application?.id}")
                application
            } else {
                Log.e(TAG, "Medical application HTTP error: ${response.code()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Medical application exception occurred", e)
            null
        }
    }

    suspend fun getAllMedicalApplications(): List<MedicalApplicationResponse> {
        return try {
            Log.d(TAG, "Requesting all medical applications...")
            val response = api.getAllMedicalApplications()

            if (response.isSuccessful) {
                val applications = response.body() ?: emptyList()
                Log.d(TAG, "Received ${applications.size} medical applications")
                applications
            } else {
                Log.e(TAG, "Medical applications HTTP error: ${response.code()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Medical applications exception occurred", e)
            emptyList()
        }
    }
}