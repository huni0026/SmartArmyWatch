package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 미읽은 메시지 수 조회 응답 모델
 *
 * API 응답 형식:
 * {
 *   "roomId": "01JCABCDEFGHIJK123456789",
 *   "unreadCount": 5
 * }
 */
data class UnreadCountResponse(
    @SerializedName("roomId")
    val roomId: String,

    @SerializedName("unreadCount")
    val unreadCount: Int
)