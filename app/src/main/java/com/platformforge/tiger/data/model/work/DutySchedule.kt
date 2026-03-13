package com.platformforge.tiger.data.model.work

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 근무 일정 도메인 모델 (UI용)
 */
data class DutySchedule(
    val currentDuty: CurrentDuty?,
    val nextDuty: NextDuty?
)

/**
 * 현재 근무
 */
data class CurrentDuty(
    val scheduleId: Int,
    val dutyDate: String,
    val order: Int,
    val startTime: LocalDateTime,
    val endTime: LocalDateTime,
    val description: String?,
    val status: String,
    val eduRgmn: Int,
    val eduCmpn: Int,
    val requiredPersonnel: Int,
    val assignedPersonnel: Int,
    val coWorkers: List<DutyMember>
)

/**
 * 다음 근무
 */
data class NextDuty(
    val scheduleId: Int,
    val startTime: LocalDateTime,
    val endTime: LocalDateTime,
    val description: String?,
    val timeDifferenceMinutes: Int,
    val members: List<DutyMember>
)

/**
 * 근무자 정보
 */
data class DutyMember(
    val hunNo: String,
    val hunName: String,
    val eduPltn: Int,
    val eduSqud: Int
) {
    /**
     * 표시용 이름 포맷: "01-002 (정승우)"
     */
    fun getDisplayName(): String = "$hunNo ($hunName)"
}

// ===== DTO to Domain 변환 함수 =====

private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

/**
 * DutyScheduleResponse → DutySchedule 변환
 */
fun DutyScheduleResponse.toDomainModel(): DutySchedule {
    return DutySchedule(
        currentDuty = currentDuty?.toDomainModel(),
        nextDuty = nextDuty?.toDomainModel()
    )
}

/**
 * CurrentDutyDto → CurrentDuty 변환
 */
fun CurrentDutyDto.toDomainModel(): CurrentDuty {
    return CurrentDuty(
        scheduleId = scheduleId,
        dutyDate = dutyDate,
        order = order,
        startTime = LocalDateTime.parse(dutyStartDatetime, dateTimeFormatter),
        endTime = LocalDateTime.parse(dutyEndDatetime, dateTimeFormatter),
        description = description,
        status = status,
        eduRgmn = eduRgmn,
        eduCmpn = eduCmpn,
        requiredPersonnel = requiredPersonnel,
        assignedPersonnel = assignedPersonnel,
        coWorkers = coWorkers?.map { it.toDomainModel() } ?: emptyList()
    )
}

/**
 * NextDutyDto → NextDuty 변환
 */
fun NextDutyDto.toDomainModel(): NextDuty {
    return NextDuty(
        scheduleId = scheduleId,
        startTime = LocalDateTime.parse(dutyStartDatetime, dateTimeFormatter),
        endTime = LocalDateTime.parse(dutyEndDatetime, dateTimeFormatter),
        description = description,
        timeDifferenceMinutes = timeDifferenceMinutes,
        members = dutyMembers?.map { it.toDomainModel() } ?: emptyList()
    )
}

/**
 * DutyMemberDto → DutyMember 변환
 */
fun DutyMemberDto.toDomainModel(): DutyMember {
    return DutyMember(
        hunNo = hunNo,
        hunName = hunName,
        eduPltn = eduPltn,
        eduSqud = eduSqud
    )
}
