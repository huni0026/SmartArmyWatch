package com.platformforge.tiger.data.model.push

/**
 * 푸시 메시지 우선순위
 */
enum class MessagePriority {
    NORMAL,    // 일반 알림
    HIGH,      // 중요 알림
    CRITICAL   // 긴급 알림
}
