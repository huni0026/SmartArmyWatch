package com.platformforge.tiger.data.model.medicalprofile

import com.google.gson.annotations.SerializedName

/**
 * 건강 프로필 저장 요청 모델
 */
data class HealthProfileRequest(
    @SerializedName("hospitalization")
    val hospitalization: String,

    @SerializedName("surgery")
    val surgery: String,

    @SerializedName("hospitalVisit")
    val hospitalVisit: String,

    @SerializedName("allergy")
    val allergy: String
)
