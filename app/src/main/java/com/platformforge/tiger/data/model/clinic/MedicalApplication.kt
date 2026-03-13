package com.platformforge.tiger.data.model.clinic

import com.google.gson.annotations.SerializedName

/**
 * 진료 신청 요청 모델
 */
data class MedicalApplicationRequest(
    @SerializedName("medicalKind")
    val medicalKind: Int,

    @SerializedName("consultationNotes")
    val consultationNotes: String
)

/**
 * 진료 신청 응답 모델
 */
data class MedicalApplicationResponse(
    @SerializedName("id")
    val id: Int,

    @SerializedName("eduYear")
    val eduYear: Int,

    @SerializedName("gisu")
    val gisu: String,

    @SerializedName("eduRgmn")
    val eduRgmn: Int,

    @SerializedName("eduCmpn")
    val eduCmpn: Int,

    @SerializedName("hunNo")
    val hunNo: String,

    @SerializedName("hunName")
    val hunName: String,

    @SerializedName("medicalKind")
    val medicalKind: Int,

    @SerializedName("medicalKindName")
    val medicalKindName: String,

    @SerializedName("consultationNotes")
    val consultationNotes: String,

    @SerializedName("status")
    val status: String,

    @SerializedName("statusName")
    val statusName: String,

    @SerializedName("applicationDt")
    val applicationDt: String,

    @SerializedName("approvalDt")
    val approvalDt: String?,

    @SerializedName("approver")
    val approver: String?,

    @SerializedName("approvalNotes")
    val approvalNotes: String?,

    @SerializedName("createdAt")
    val createdAt: String,

    @SerializedName("updatedAt")
    val updatedAt: String
)
