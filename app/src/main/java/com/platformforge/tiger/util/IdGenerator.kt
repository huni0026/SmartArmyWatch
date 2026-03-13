package com.platformforge.tiger.util

import java.util.UUID

/**
 * ID 생성 유틸리티
 */
object IdGenerator {
    /**
     * ULID 형식의 ID 생성 (간단한 구현)
     * 실제로는 01J로 시작하는 ULID를 사용해야 하지만, 여기서는 UUID 기반으로 생성
     */
    fun generateClientMsgId(): String {
        // UUID를 사용하여 고유 ID 생성
        return "cli_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20)
    }

    /**
     * 타임스탬프 기반 메시지 ID 생성
     */
    fun generateTimestampId(): String {
        val timestamp = System.currentTimeMillis()
        val random = (0..9999).random()
        return "${timestamp}_${random}"
    }
}