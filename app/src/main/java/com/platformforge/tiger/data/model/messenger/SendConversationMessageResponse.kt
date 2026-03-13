package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 대화방 메시지 전송 응답 모델
 *
 * API 응답 형식:
 * {
 *   "messageId": "01JCMSG001",
 *   "conversationId": "01JCABC123DEF456GHI789",
 *   "createdAt": "2025-10-16T10:05:00.000Z",
 *   "isDuplicate": false
 * }
 */
data class SendConversationMessageResponse(
    @SerializedName("messageId")
    val messageId: String,

    @SerializedName("conversationId")
    val conversationId: String,

    @SerializedName("createdAt")
    val createdAt: String,

    @SerializedName("isDuplicate")
    val isDuplicate: Boolean = false
)
