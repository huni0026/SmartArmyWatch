package com.platformforge.tiger.service

import com.platformforge.tiger.data.model.common.InitialMessage
import com.platformforge.tiger.data.model.religion.ReligionOptionResponse
import retrofit2.Response
import retrofit2.http.GET

interface ReligionRetrofitService {

    @GET("/smartwatch/interviews/initial-messages")
    suspend fun getInitialMessages(): Response<List<InitialMessage>>

    @GET("/smartwatch/religion-options")
    suspend fun getReligionOptions(): Response<ReligionOptionResponse>
}