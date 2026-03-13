package com.platformforge.tiger.data.model.messenger

import com.google.gson.annotations.SerializedName

/**
 * 대화방 시작 요청 모델
 *
 * POST /api/conversation/start
 */
data class StartConversationRequest(
    @SerializedName("memberIds")
    val memberIds: List<String>  // 1명: 1:1 대화, 2명 이상: 그룹 대화
)
