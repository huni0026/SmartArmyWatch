package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 채팅방 모델
 */
data class Room(
    @SerializedName("roomId")
    val roomId: String,

    @SerializedName("name")
    val name: String,

    @SerializedName("description")
    val description: String? = null,

    @SerializedName("memberCount")
    val memberCount: Int = 0,

    @SerializedName("lastMessage")
    val lastMessage: SimplifiedMessage? = null,

    @SerializedName("unreadCount")
    val unreadCount: Int = 0,

    @SerializedName("createdAt")
    val createdAt: String
)