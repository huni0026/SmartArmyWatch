package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 채팅방 목록 응답 모델
 *
 * API 응답 형식:
 * {
 *   "rooms": [...]
 * }
 */
data class RoomsResponse(
    @SerializedName("rooms")
    val rooms: List<Room>
)