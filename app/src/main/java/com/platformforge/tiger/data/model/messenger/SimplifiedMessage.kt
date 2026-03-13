package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 간소화된 메시지 모델
 *
 * 채팅방 목록에서 마지막 메시지를 표시할 때 사용
 */
data class SimplifiedMessage(
    @SerializedName("content")
    val content: String,

    @SerializedName("createdAt")
    val createdAt: String
)