package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 대화(Conversation) 데이터 모델
 *
 * API 스펙에 맞춘 대화 목록 조회 응답 모델
 * Endpoint: GET /api/conversations
 */
data class Conversation(
    /**
     * 대화 고유 ID (ULID 형식)
     */
    @SerializedName("conversationId")
    val conversationId: String,

    /**
     * 대화 유형
     * - "DIRECT": 1:1 대화
     * - "GROUP": 그룹 대화
     */
    @SerializedName("conversationType")
    val conversationType: ConversationType,

    /**
     * 사용자가 설정한 커스텀 대화명
     * null인 경우 기본명 사용 (1:1은 상대방 이름, 그룹은 멤버 목록)
     */
    @SerializedName("customName")
    val customName: String? = null,

    /**
     * 최신 메시지 내용
     * - TEXT 타입: 텍스트 내용
     * - 기타 타입: JSON 메타데이터 (예: {"url": "..."})
     * - null: 메시지 없음
     */
    @SerializedName("lastMessage")
    val lastMessage: String? = null,

    /**
     * 최신 메시지 시각 (ISO 8601 UTC 형식)
     * null인 경우 메시지 없음
     */
    @SerializedName("lastMessageAt")
    val lastMessageAt: String? = null,

    /**
     * 읽지 않은 메시지 개수
     * (내가 보낸 메시지는 제외)
     */
    @SerializedName("unreadCount")
    val unreadCount: Int = 0,

    /**
     * 대화 가시성
     * hidden_at 이후에 새 메시지가 있으면 true, 없으면 false
     */
    @SerializedName("isVisible")
    val isVisible: Boolean = true
)

/**
 * 대화 유형 열거형
 */
enum class ConversationType {
    @SerializedName("DIRECT")
    DIRECT,     // 1:1 대화

    @SerializedName("GROUP")
    GROUP       // 그룹 대화
}
