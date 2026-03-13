package com.platformforge.tiger.service

import com.platformforge.tiger.data.model.medicalprofile.HealthProfileRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface MedicalProfileApiService {
    @POST("/smartwatch/profile/health")
    suspend fun saveHealthProfile(
        @Body request: HealthProfileRequest
    ): Response<Unit>

    @POST("/smartwatch/profile/consent")
    suspend fun saveConsent(): Response<Unit>
}
