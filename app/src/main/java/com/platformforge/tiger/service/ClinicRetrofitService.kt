package com.platformforge.tiger.service

import com.platformforge.tiger.data.model.clinic.MedicalApplicationRequest
import com.platformforge.tiger.data.model.clinic.MedicalApplicationResponse
import com.platformforge.tiger.data.model.clinic.MedicalKind
import com.platformforge.tiger.data.model.common.InitialMessage
import com.platformforge.tiger.data.model.religion.ReligionOptionResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface ClinicRetrofitService {

    @GET("/smartwatch/interviews/initial-messages")
    suspend fun getInitialMessages(): Response<List<InitialMessage>>

    @GET("/medical/kinds")
    suspend fun getMedicalKinds(): Response<List<MedicalKind>>

    @GET("/smartwatch/medical/symptoms")
    suspend fun getSymptoms(): Response<List<String>>

    @POST("/smartwatch/medical/applications")
    suspend fun postMedicalApplication(
        @Body request: MedicalApplicationRequest
    ): Response<MedicalApplicationResponse>

    @GET("/smartwatch/medical/applications/all")
    suspend fun getAllMedicalApplications(): Response<List<MedicalApplicationResponse>>
}