package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 대화방 메시지 전송 요청 모델
 *
 * POST /api/conversation/:id/messages
 */
data class SendConversationMessageRequest(
    @SerializedName("content")
    val content: String,

    @SerializedName("messageType")
    val messageType: String = "TEXT",  // TEXT, IMAGE, FILE, AUDIO, VIDEO, LOCATION, STICKER, SYSTEM

    @SerializedName("clientMsgId")
    val clientMsgId: String  // 멱등 키 (클라이언트 로컬 ULID/UUID)
)
