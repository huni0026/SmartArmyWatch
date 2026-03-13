package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 대화방 검색 응답 모델
 *
 * API 스펙: GET /api/conversation/search
 * 기존 대화방이 있는지 검색하여 conversationId 반환
 */
data class ConversationSearchResponse(
    /**
     * 대화 고유 ID (ULID 형식)
     * 대화방이 존재하지 않으면 null
     */
    @SerializedName("conversationId")
    val conversationId: String?
)
