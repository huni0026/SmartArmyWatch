package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 대화 목록 조회 응답 모델
 *
 * Endpoint: GET /api/conversations
 * 정렬: pinned_at DESC, last_message_at DESC
 */
data class ConversationsResponse(
    /**
     * 대화 목록
     * 고정된 대화가 먼저, 그 다음 최신 메시지 순으로 정렬됨
     */
    @SerializedName("conversations")
    val conversations: List<Conversation>
)
