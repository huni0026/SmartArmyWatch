package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 사용자 검색 API 응답 모델
 */
data class UserSearchResponse(
    @SerializedName("users")
    val users: List<UserSearchResult>,

    @SerializedName("total")
    val total: Int
)