package com.platformforge.tiger.data.model.messenger

/**
 * Message 관련 확장 함수
 */

/**
 * Message를 SimplifiedMessage로 변환
 */
fun Message.toSimplifiedMessage(): SimplifiedMessage {
    return SimplifiedMessage(
        content = this.content,
        createdAt = this.createdAt
    )
}