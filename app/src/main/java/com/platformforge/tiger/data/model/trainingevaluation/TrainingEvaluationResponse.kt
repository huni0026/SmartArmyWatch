package com.platformforge.tiger.data.model.trainingevaluation

/**
 * 교육 훈련 일정 API 응답 모델
 */
data class TrainingEvaluationResponse(
    val week: String,
    val dateInfo: String,
    val evaluationItems: List<EvaluationItem>
)

/**
 * 개별 평가 항목
 */
data class EvaluationItem(
    val dailyOrder: Int,
    val subjectId: Int,
    val subjectName: String,
    val subjectResult: String
)
