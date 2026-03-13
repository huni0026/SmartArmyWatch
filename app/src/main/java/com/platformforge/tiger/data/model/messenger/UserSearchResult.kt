package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 사용자 검색 결과 모델
 */
data class UserSearchResult(
    @SerializedName("userId")
    val userId: String,

    @SerializedName("userType")
    val userType: String,  // "trainee" or "member"

    @SerializedName("name")
    val name: String,

    @SerializedName("rank")
    val rank: String? = null,

    @SerializedName("position")
    val position: String? = null,

    @SerializedName("organization")
    val organization: Organization,

    @SerializedName("additionalInfo")
    val additionalInfo: AdditionalInfo? = null
)

/**
 * 조직 정보
 */
data class Organization(
    @SerializedName("regiment")
    val regiment: Int? = null,

    @SerializedName("company")
    val company: Int? = null,

    @SerializedName("platoon")
    val platoon: Int? = null,

    @SerializedName("squad")
    val squad: Int? = null
)

/**
 * 추가 정보 (훈련병용)
 */
data class AdditionalInfo(
    @SerializedName("armyNo")
    val armyNo: String? = null,

    @SerializedName("gisu")
    val gisu: String? = null
)