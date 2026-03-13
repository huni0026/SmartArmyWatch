package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 대화 메시지 목록 조회 응답 모델
 *
 * API 스펙:
 * Endpoint: GET /api/conversation/:id/messages
 * 정렬: ULID 정순 (오래된 메시지 → 최신 메시지 순)
 * 페이지네이션: before 커서 + nextCursor
 */
data class ConversationMessagesResponse(
    /**
     * 메시지 목록
     * ULID 정순 정렬 (배열의 첫 번째 = 가장 오래된 메시지, 마지막 = 가장 최신 메시지)
     */
    @SerializedName("messages")
    val messages: List<Message>,

    /**
     * 추가 메시지 존재 여부
     * true: before 커서를 사용하여 과거 메시지를 더 조회 가능
     */
    @SerializedName("hasMore")
    val hasMore: Boolean = false,

    /**
     * 다음 페이지 조회용 커서 (마지막 메시지 ID)
     * before 쿼리 파라미터에 사용
     * null인 경우 더 이상 조회할 메시지 없음
     */
    @SerializedName("nextCursor")
    val nextCursor: String? = null
)
