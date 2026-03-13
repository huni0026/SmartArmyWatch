package com.platformforge.tiger.data.model.common

import com.platformforge.tiger.data.model.interview.InterviewRequestStatus

data class ConfirmResponse(
    val watchId: String,
    val itvwReqDt: String,
    val itvwReason: String,
    val itvwStatus: String,
    val trnConfirmDt: String,
    val updatedBy: String,
    val updatedAt: String
) {

    // DTO를 도메인 모델로 변환
    fun toDomainModel(): InterviewConfrimResult {
        return InterviewConfrimResult(
            watchId = watchId,
            itvwReqDt = itvwReqDt,
            itvwReason = itvwReason,
            itvwStatus = InterviewRequestStatus.fromString(itvwStatus),
            trnConfirmDt = trnConfirmDt,
            updatedBy = updatedBy,
            updatedAt = updatedAt
        )
    }
}

data class InterviewConfrimResult(
    val watchId: String,
    val itvwReqDt: String,
    val itvwReason: String,
    val itvwStatus: InterviewRequestStatus,
    val trnConfirmDt: String,
    val updatedBy: String,
    val updatedAt: String
)