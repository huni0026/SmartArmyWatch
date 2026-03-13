package com.platformforge.tiger.service

import com.platformforge.tiger.data.model.profile.ProfileResponse
import retrofit2.Response
import retrofit2.http.GET

interface ProfileApiService {
    @GET("/smartwatch/profile")
    suspend fun getProfile(): Response<ProfileResponse>
}
