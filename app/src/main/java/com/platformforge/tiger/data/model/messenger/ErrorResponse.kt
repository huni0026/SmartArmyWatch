package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * WebSocket 에러 응답
 */
data class ErrorResponse(
    @SerializedName("error")
    val error: ErrorDetail
)

data class ErrorDetail(
    @SerializedName("code")
    val code: String,

    @SerializedName("message")
    val message: String
)
