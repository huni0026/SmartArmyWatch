package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 메시지 모델
 */
data class Message(
    @SerializedName("id")
    val id: String? = null,

    @SerializedName(value = "message_id", alternate = ["messageId"])
    val messageId: String? = null,  // 커서 기반 페이지네이션용

    @SerializedName(value = "room_id", alternate = ["roomId", "conversation_id", "conversationId"])
    val roomId: String,

    @SerializedName(value = "sender_id", alternate = ["senderId"])
    val senderId: String,

    @SerializedName(value = "sender_name", alternate = ["senderName"])
    val senderName: String? = null,

    @SerializedName(value = "sender_rank", alternate = ["senderRank"])
    val senderRank: String? = null,  // 발신자 계급 (간부만 해당, 훈련병 및 시스템 메시지는 null 또는 빈 문자열)

    @SerializedName("seq")
    val seq: Int? = null,  // 메시지 순서 번호

    @SerializedName("content")
    val content: String,

    @SerializedName("type")
    val type: MessageType = MessageType.TEXT,

    @SerializedName(value = "message_type", alternate = ["messageType"])
    val messageType: String? = null,  // 서버 응답에 따라

    @SerializedName(value = "is_read", alternate = ["isRead"])
    val isRead: Boolean = false,

    @SerializedName(value = "is_deleted", alternate = ["isDeleted"])
    val isDeleted: Boolean = false,  // 삭제 여부 (항상 false, 삭제된 메시지는 조회되지 않음)

    @SerializedName(value = "created_at", alternate = ["createdAt"])
    val createdAt: String,

    @SerializedName(value = "updated_at", alternate = ["updatedAt"])
    val updatedAt: String? = null
)

/**
 * 메시지 타입
 */
enum class MessageType {
    @SerializedName("text")
    TEXT,

    @SerializedName("image")
    IMAGE,

    @SerializedName("file")
    FILE,

    @SerializedName("audio")
    AUDIO,

    @SerializedName("video")
    VIDEO,

    @SerializedName("location")
    LOCATION,

    @SerializedName("sticker")
    STICKER,

    @SerializedName("system")
    SYSTEM
}

/**
 * 메시지 목록 조회 응답 (커서 기반 페이지네이션)
 */
data class MessagesResponse(
    @SerializedName("messages")
    val messages: List<Message>,

    @SerializedName("hasMore")
    val hasMore: Boolean = false
)