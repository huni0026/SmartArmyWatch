package com.platformforge.tiger.network

import com.platformforge.tiger.utils.MqttConstants

/**
 * 채팅(메신저) WebSocket 관련 상수 관리
 *
 * WebSocket 연결 URL, 타임아웃, 재연결 설정 등을 중앙에서 관리
 */
object ChatConstants {

    // WebSocket URLs
    object WebSocket {
        /**
         * WebSocket 베이스 URL (개발/운영 환경에 따라 변경)
         */
        val BASE_URL = MqttConstants.Server.WEBSOCKET_BASE_URL

        /**
         * WebSocket 엔드포인트 경로
         */
        const val PATH = "/ws"

        /**
         * 전체 WebSocket URL 생성
         * @param token 인증 토큰 (optional)
         * @return 완성된 WebSocket URL
         */
        fun getFullUrl(token: String? = null): String {
            val urlBuilder = StringBuilder(BASE_URL).append(PATH)
            token?.let {
                urlBuilder.append("?token=").append(it)
            }
            return urlBuilder.toString()
        }
    }

    // WebSocket 메시지 타입 (서버와 통신 시 사용)
    object MessageType {
        // 수신 메시지 타입
        const val MESSAGE = "msg/new"  // 실시간 메시지 수신
        const val ERROR = "error"       // 에러
    }

    // 재연결 설정
    object Reconnection {
        /**
         * 최대 재연결 시도 횟수
         */
        const val MAX_ATTEMPTS = 5

        /**
         * 초기 재연결 대기 시간 (밀리초)
         */
        const val INITIAL_DELAY_MS = 1000L

        /**
         * 재연결 지수 백오프 베이스 (2^n * INITIAL_DELAY_MS)
         */
        const val BACKOFF_BASE = 2.0
    }

    // Ping/Pong 설정
    object Ping {
        /**
         * Ping 전송 주기 (초)
         */
        const val INTERVAL_SECONDS = 30L
    }

    // WebSocket 종료 코드
    object CloseCode {
        /**
         * 정상 종료
         */
        const val NORMAL = 1000

        /**
         * Policy Violation
         */
        const val POLICY_VIOLATION = 1008

        /**
         * 토큰 만료 (커스텀 코드)
         */
        const val TOKEN_EXPIRED = 4401
    }

    // 에러 코드
    object ErrorCode {
        const val TOKEN_EXPIRED = "TOKEN_EXPIRED"
        const val UNAUTHORIZED = "UNAUTHORIZED"
    }

    // 로그 태그
    object LogTag {
        const val WEBSOCKET_MANAGER = "MessengerWebSocket"
        const val CHAT_SCREEN = "MessengerChatScreen"
    }
}
