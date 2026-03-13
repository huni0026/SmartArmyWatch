package com.platformforge.tiger.data.model.work

import com.google.gson.annotations.SerializedName

/**
 * API 응답 DTO: GET /api/smartwatch/duty-schedule/my
 */
data class DutyScheduleResponse(
    @SerializedName("currentDuty")
    val currentDuty: CurrentDutyDto?,

    @SerializedName("nextDuty")
    val nextDuty: NextDutyDto?
)

/**
 * 현재 근무 DTO
 */
data class CurrentDutyDto(
    @SerializedName("scheduleId")
    val scheduleId: Int,

    @SerializedName("dutyDate")
    val dutyDate: String,           // "2025-01-15"

    @SerializedName("order")
    val order: Int,                 // 근무 순서

    @SerializedName("dutyStartDatetime")
    val dutyStartDatetime: String,  // "2025-11-30 23:00:00"

    @SerializedName("dutyEndDatetime")
    val dutyEndDatetime: String,    // "2025-12-01 00:00:00"

    @SerializedName("description")
    val description: String?,

    @SerializedName("status")
    val status: String,             // "ACTIVE"

    @SerializedName("eduRgmn")
    val eduRgmn: Int,              // 연대

    @SerializedName("eduCmpn")
    val eduCmpn: Int,              // 중대

    @SerializedName("requiredPersonnel")
    val requiredPersonnel: Int,

    @SerializedName("assignedPersonnel")
    val assignedPersonnel: Int,

    @SerializedName("coWorkers")
    val coWorkers: List<DutyMemberDto>?
)

/**
 * 다음 근무 DTO
 */
data class NextDutyDto(
    @SerializedName("scheduleId")
    val scheduleId: Int,

    @SerializedName("dutyStartDatetime")
    val dutyStartDatetime: String,  // "2025-12-01 00:00:00"

    @SerializedName("dutyEndDatetime")
    val dutyEndDatetime: String,    // "2025-12-01 01:00:00"

    @SerializedName("description")
    val description: String?,

    @SerializedName("timeDifferenceMinutes")
    val timeDifferenceMinutes: Int,  // 시작까지 남은 시간 (분)

    @SerializedName("dutyMembers")
    val dutyMembers: List<DutyMemberDto>?
)

/**
 * 근무자 정보 DTO
 */
data class DutyMemberDto(
    @SerializedName("hunNo")
    val hunNo: String,      // "01-002"

    @SerializedName("hunName")
    val hunName: String,    // "정승우"

    @SerializedName("eduPltn")
    val eduPltn: Int,       // 소대

    @SerializedName("eduSqud")
    val eduSqud: Int        // 분대
)
