package com.platformforge.tiger.data.model.common

import com.google.gson.annotations.SerializedName

/**
 * 서버 헬스체크 응답
 * GET /api/server/health
 */
data class HealthCheckResponse(
    @SerializedName("status")
    val status: String,  // "ok" | "error"

    @SerializedName("timestamp")
    val timestamp: String? = null,

    @SerializedName("message")
    val message: String? = null
)
