package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 메신저 사용자 모델
 */
data class MessengerUser(
    @SerializedName("id")
    val id: String,

    @SerializedName("name")
    val name: String,

    @SerializedName("rank")
    val rank: String? = null,

    @SerializedName("unit")
    val unit: String? = null,

    @SerializedName("profileImage")
    val profileImage: String? = null,

    @SerializedName("isOnline")
    val isOnline: Boolean = false,

    @SerializedName("lastSeenAt")
    val lastSeenAt: String? = null,

    @SerializedName("status")
    val status: UserStatus = UserStatus.OFFLINE
)

/**
 * 사용자 상태
 */
enum class UserStatus {
    @SerializedName("online")
    ONLINE,

    @SerializedName("away")
    AWAY,

    @SerializedName("busy")
    BUSY,

    @SerializedName("offline")
    OFFLINE
}