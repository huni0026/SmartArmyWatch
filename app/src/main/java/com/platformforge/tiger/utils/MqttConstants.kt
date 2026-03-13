package com.platformforge.tiger.utils

import com.platformforge.tiger.BuildConfig

/**
 * MQTT 및 서버 연결 관련 상수 정의
 */
object MqttConstants {
    /**
     * 서버 주소 설정
     * BuildConfig를 통해 빌드 타입별로 자동 설정됨
     * - Debug: 개발/테스트 환경 (논산)
     * - Release: 프로덕션 환경 (앤팅)
     */
    object Server {
        val MQTT_BROKER_URL: String = BuildConfig.MQTT_BROKER_URL
        val API_BASE_URL: String = BuildConfig.API_BASE_URL
        val MESSENGER_API_URL: String = BuildConfig.MESSENGER_API_URL
        val WEBSOCKET_BASE_URL: String = BuildConfig.WEBSOCKET_BASE_URL
    }

    /**
     * 기본 전송 주기 (초)
     * MonitoringService에서 센서 데이터를 MQTT로 전송하는 주기
     */
    const val DEFAULT_TRANSMISSION_INTERVAL_SECONDS = 30

    /**
     * MQTT 토픽 접두사
     * 형식: smartarmy/data/{훈련기수}/{연대}/{중대-번호}/{디바이스ID}
     */
    const val TOPIC_PREFIX = "smartarmy/data"

    /**
     * MQTT 푸시 그룹 토픽 접두사
     * 형식: smartarmy/push/group/{계층}/{경로}/+
     */
    const val PUSH_GROUP_PREFIX = "smartarmy/push/group"

    /**
     * MQTT 푸시 디바이스 토픽 접두사
     */
    const val PUSH_DEVICE_PREFIX = "smartarmy/push/device"

    /**
     * 데이터 전송용 토픽 생성
     * @param gisu 훈련기수 (예: "M25-08")
     * @param regiment 연대 번호 (예: 25)
     * @param hunNo 훈련병 번호 (예: "124")
     * @param watchId 워치 ID (예: "SW001234")
     * @return 완전한 MQTT 토픽 경로
     */
    fun buildDataTopic(
        gisu: String,
        regiment: Int,
        hunNo: String,
        watchId: String
    ): String {
        return "$TOPIC_PREFIX/$gisu/$regiment/$hunNo/$watchId"
    }

    /**
     * 계층적 푸시 구독 토픽 생성
     * @param regiment 연대 번호 (예: 25)
     * @param battalion 교육대 번호 (예: 1)
     * @param company 중대 번호 (예: 1)
     * @param platoon 소대 번호 (예: 1)
     * @param squad 분대 번호 (예: 1)
     * @return 5개 계층의 구독 토픽 리스트 (연대, 교육대, 중대, 소대, 분대)
     */
    fun buildHierarchicalPushTopics(
        regiment: Int,
        battalion: Int,
        company: Int,
        platoon: Int,
        squad: Int
    ): List<String> {
        return listOf(
            "$PUSH_GROUP_PREFIX/regiment/$regiment/+",
            "$PUSH_GROUP_PREFIX/battalion/$regiment-$battalion/+",
            "$PUSH_GROUP_PREFIX/company/$regiment-$battalion-$company/+",
            "$PUSH_GROUP_PREFIX/platoon/$regiment-$battalion-$company-$platoon/+",
            "$PUSH_GROUP_PREFIX/squad/$regiment-$battalion-$company-$platoon-$squad/+"
        )
    }

    /**
     * 디바이스별 푸시 구독 토픽 생성
     *
     * @param watchId 서버에서 받은 디바이스 ID (예: "SW001234")
     * @return 디바이스 구독 토픽
     */
    fun buildDevicePushTopic(watchId: String): String {
        return "$PUSH_DEVICE_PREFIX/$watchId/+"
    }
}
