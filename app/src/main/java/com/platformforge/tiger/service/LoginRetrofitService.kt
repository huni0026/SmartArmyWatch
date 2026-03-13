package com.platformforge.tiger.service

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface LoginRetrofitService {

    @GET("/smartwatch/trainee/{deviceId}")
    suspend fun getTraineeInfo(@Path("deviceId") deviceId: String): Response<TraineeInfo>
}