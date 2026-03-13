package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 대화방 나가기 응답 모델
 *
 * API 응답 형식:
 * {
 *   "success": true
 * }
 */
data class LeaveConversationResponse(
    @SerializedName("success")
    val success: Boolean
)
