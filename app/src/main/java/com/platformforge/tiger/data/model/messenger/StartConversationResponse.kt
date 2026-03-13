package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 대화방 시작 응답 모델
 *
 * API 응답 형식:
 * {
 *   "conversationId": "01HQXX..."
 * }
 */
data class StartConversationResponse(
    @SerializedName("conversationId")
    val conversationId: String
)
