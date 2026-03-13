package com.platformforge.tiger.network

import com.platformforge.tiger.utils.MqttConstants

/**
 * API 엔드포인트 및 URL 상수 관리
 *
 * 각 서비스별로 다른 베이스 URL을 사용할 수 있도록 분리 관리
 */
object ApiConstants {

    // Base URLs
    object BaseUrl {
        val MAIN_API_BASE = MqttConstants.Server.API_BASE_URL  // HttpURLConnection용 (슬래시 없음)
        val MESSENGER_API = "${MqttConstants.Server.MESSENGER_API_URL}/"
    }

    // Main API Endpoints
    object MainEndpoints {
        // Health Check (공통)
        const val HEALTH_CHECK = "api/server/health"

        // Auth
        const val LOGIN = "smartwatch/login"
        const val TOKEN_REFRESH = "smartwatch/refresh"

        // Beacon Masters
        const val BEACON_MASTERS = "smartwatch/beacon-masters"

        // Religion
        const val RELIGION_TYPES = "smartwatch/religion-types"
        const val RELIGION_SCHEDULE = "smartwatch/religion-schedule"
        const val RELIGION_REQUEST = "smartwatch/religion-request"
        const val RELIGION_CANCEL = "smartwatch/religion-cancel"

        // Clinic
        const val CLINIC_SYMPTOMS = "smartwatch/symptoms"
        const val CLINIC_REQUEST = "smartwatch/clinic-request"
        const val CLINIC_HISTORY = "smartwatch/clinic-history"
        const val CLINIC_CANCEL = "smartwatch/clinic-cancel"

        // Training Evaluation
        const val TRAINING_EVALUATION_LIST = "smartwatch/training-evaluation/list"

        // SOS
        const val SOS_REQUEST = "smartwatch/sos/request"
    }

    // Messenger API Endpoints
    object MessengerEndpoints {
        const val CONVERSATIONS = "api/conversations"
        const val SEARCH_CONVERSATION = "api/conversation/search"
        const val START_CONVERSATION = "api/conversation/start"
        const val SEND_CONVERSATION_MESSAGE = "api/conversation/{id}/messages"
        const val GET_CONVERSATION_MESSAGES = "api/conversation/{id}/messages"
        const val LEAVE_CONVERSATION = "api/conversation/{id}/leave"
        const val GET_ROOM = "api/rooms/{roomId}"
        const val DELETE_ROOM = "api/rooms/{roomId}"

        const val MESSAGES = "api/rooms/{roomId}/messages"
        const val GET_MESSAGES = "api/rooms/{roomId}/messages"
        const val READ_MESSAGE = "api/rooms/{roomId}/messages/{messageId}/read"

        const val UNREAD_COUNT = "api/rooms/{roomId}/unread-count"

        const val USERS = "api/users"
        const val GET_USER = "api/users/{userId}"
        const val GET_USERS = "api/users"
        const val SEARCH_USERS = "api/users/search"

        const val MEMBERS = "api/rooms/{roomId}/members"
        const val ADD_MEMBER = "api/rooms/{roomId}/members"
        const val REMOVE_MEMBER = "api/rooms/{roomId}/members/{userId}"
    }

    // Timeout configurations (milliseconds)
    object Timeout {
        const val CONNECT = 30000L  // 30 seconds
        const val READ = 30000L     // 30 seconds
        const val WRITE = 30000L    // 30 seconds
    }
}