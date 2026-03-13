package com.platformforge.tiger.service

import com.platformforge.tiger.data.model.common.ConfirmResponse
import com.platformforge.tiger.data.model.common.InitialMessage
import com.platformforge.tiger.data.model.interview.InterviewScheduleResponse
import com.platformforge.tiger.data.model.interview.InterviewReasonItem
import com.platformforge.tiger.data.model.interview.InterviewRequestPayload
import com.platformforge.tiger.data.model.interview.InterviewRequestResponse
import retrofit2.Response
import retrofit2.http.*

interface InterviewRetrofitService {

    @GET("/smartwatch/interviews/initial-messages")
    suspend fun getInitialMessages(): Response<List<InitialMessage>>

    @GET("/smartwatch/interviews/schedule")
    suspend fun getSchedule(): Response<InterviewScheduleResponse>

    @GET("/smartwatch/interviews/interview-reasons")
    suspend fun getInterviewReasons(): Response<List<InterviewReasonItem>>

    @POST("/smartwatch/interviews/request")
    suspend fun sendInterviewRequest(@Body payload: InterviewRequestPayload): Response<InterviewRequestResponse>

    @PUT("/smartwatch/interviews/confirm/{id}")
    suspend fun confirmInterview(
        @Path("id") id: String
    ): Response<ConfirmResponse>
}
