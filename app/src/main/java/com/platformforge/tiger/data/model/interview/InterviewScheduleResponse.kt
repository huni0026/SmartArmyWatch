package com.platformforge.tiger.data.model.interview

import com.platformforge.tiger.utils.DateTimeHelper
import java.time.LocalDateTime
import kotlin.String

enum class InterviewRequestStatus(
    val value: String,
    val displayName: String  // 한글 표시명
) {
    REQUESTED("REQUESTED", "요청됨"),
    SCHEDULED("SCHEDULED", "확인됨"),
    NOTIFIED("NOTIFIED", "확인됨"),
    CONFIRMED("CONFIRMED", "확인됨"),
    STARTED("STARTED", "시작됨"),
    COMPLETED("COMPLETED", "완료됨"),
    CANCELED("CANCELED", "취소됨");

    companion object {
        fun fromString(value: String): InterviewRequestStatus {
            return values().find { it.value == value }
                ?: throw IllegalArgumentException("Unknown interview status: $value")
        }
    }
}

// API 응답용 (배열로 받음)
data class InterviewScheduleResponse(
    val interviewPlans: List<InterviewPlanResponse>?,
    val interviewRequests: List<InterviewRequestResponse>?
)

data class InterviewPlanResponse(
    val id: Int?,
    val itvwSchdDt: String?,
    val itvwType: String?,              // "PLAN"
    val itvwKind: Int?,                 // 1 (정기 면담 고정값)
    val itvwKindName: String?,          // 면담 종류 한글명
    val itvwName: String?,
    val itvwNote: String? = null,      // 면담 장소
    val itvwReqDt: String? = null,     // Plan에서는 null
    val trnConfirmDt: String? = null   // 훈련병 확인 일시 (null, "", 또는 유효한 날짜)
) {
    // DTO를 도메인 모델로 변환 (빈 객체 {} 또는 null 필드는 null 반환)
    fun toDomainModel(): InterviewPlan? {
        // 필수 필드 검증: id, itvwSchdDt (정기 면담의 핵심 데이터)
        if (id == null || itvwSchdDt.isNullOrBlank()) {
            return null
        }

        return try {
            InterviewPlan(
                id = id,
                interviewScheduleDateTime = DateTimeHelper.parseDateTime(itvwSchdDt),
                interviewType = itvwType ?: "PLAN",
                interviewKind = itvwKind ?: 1,
                interviewKindName = itvwKindName ?: "",
                interviewName = itvwName ?: "",
                interviewLocation = itvwNote,
                trnConfirmDt = trnConfirmDt
            )
        } catch (e: Exception) {
            // 날짜 파싱 실패 시 null 반환
            null
        }
    }
}

// API 응답 DTO (면담 신청 응답 및 스케줄 조회 응답 공용)
data class InterviewRequestResponse(
    val id: Int? = null,
    val eduRgmn: Int? = null,                  // 훈련 연대
    val hunNo: String? = null,                 // 훈련번호
    val itvwReqDt: String? = null,
    val itvwSchdDt: String? = null,            // null 가능
    val itvwType: String? = null,              // "REQUEST"
    val itvwKind: Int? = null,                 // 2~7 (요청 면담 종류)
    val itvwKindName: String? = null,          // 면담 종류 한글명
    val itvwName: String? = null,              // null 가능
    val itvwNote: String? = null,              // 면담 장소
    val trnConfirmDt: String? = null,          // 훈련병 확인 일시 (null, "", 또는 유효한 날짜)
    val createdBy: String? = null,             // 생성자
    val createdAt: String? = null              // 생성 일시
) {
    // DTO를 도메인 모델로 변환 (빈 객체 {} 또는 null 필드는 null 반환)
    fun toDomainModel(): InterviewRequest? {
        // 핵심 필수 필드 체크: id, itvwReqDt (요청이 존재하는지만 확인)
        // itvwKind가 null이어도 요청 자체는 유효함 (중복 요청 방지를 위해)
        if (id == null || itvwReqDt.isNullOrBlank()) {
            return null
        }

        return try {
            InterviewRequest(
                id = id,
                interviewRequestDate = DateTimeHelper.parseDateTime(itvwReqDt),
                interviewScheduleDateTime = if (!itvwSchdDt.isNullOrBlank())
                    DateTimeHelper.parseDateTime(itvwSchdDt) else null,
                interviewType = itvwType ?: "REQUEST",
                interviewKind = itvwKind ?: 0,  // null이면 기본값 0
                interviewKindName = itvwKindName ?: "",
                interviewName = itvwName,
                interviewLocation = itvwNote,
                trnConfirmDt = trnConfirmDt
            )
        } catch (e: Exception) {
            // 파싱 실패 시 null 반환
            null
        }
    }
}

// 내부 사용 도메인 모델 (배열로 변환)
data class InterviewSchedule(
    val interviewPlans: List<InterviewPlan>,
    val interviewRequests: List<InterviewRequest>
)

data class InterviewPlan (
    val id: Int,
    val interviewScheduleDateTime: LocalDateTime,
    val interviewType: String,
    val interviewKind: Int,
    val interviewKindName: String,
    val interviewName: String,
    val interviewLocation: String? = null,  // 면담 장소
    val trnConfirmDt: String? = null   // 훈련병 확인 일시
)

data class InterviewRequest(
    val id: Int,
    val interviewRequestDate: LocalDateTime,
    val interviewScheduleDateTime: LocalDateTime? = null,
    val interviewType: String,
    val interviewKind: Int,
    val interviewKindName: String,
    val interviewName: String?,
    val interviewLocation: String? = null,  // 면담 장소
    val trnConfirmDt: String? = null   // 훈련병 확인 일시
)