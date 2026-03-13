package com.platformforge.tiger.utils

/**
 * 로그 태그 중앙 관리
 *
 * 사용법:
 * ```kotlin
 * import com.platformforge.tiger.utils.LogTags
 *
 * Log.d(LogTags.MONITORING_SERVICE, "message")
 * ```
 *
 * 장점:
 * - 태그 이름 일관성 유지
 * - 오타 방지 (컴파일 타임 체크)
 * - 태그 검색 및 관리 용이
 * - 전역 필터링 설정 가능
 */
object LogTags {
    // Managers
    const val AUTH_MANAGER = "AuthManager"
    const val DEVICE_MANAGER = "DeviceManager"
    const val MQTT_MANAGER = "MqttManager"
    const val MESSENGER_LIFECYCLE = "MessengerLifecycle"
    const val MESSENGER_WEBSOCKET = "MessengerWebSocket"

    // Services - API
    const val TRAINING_EVALUATION_API = "TrainingEvaluationAPI"
    const val INTERVIEW_API = "InterviewAPI"
    const val RELIGION_API = "ReligionAPI"
    const val CLINIC_API = "ClinicAPI"
    const val LOGIN_API = "LoginAPI"
    const val MESSENGER_API = "MessengerAPI"
    const val SOS_API = "SosAPI"

    // Services - Business Logic
    const val TRAINING_EVALUATION_SERVICE = "TrainingEvaluationService"
    const val INTERVIEW_SERVICE = "InterviewService"
    const val RELIGION_SERVICE = "ReligionService"
    const val CLINIC_SERVICE = "ClinicService"
    const val LOGIN_SERVICE = "LoginService"
    const val MESSENGER_SERVICE = "MessengerService"

    // Services - Background
    const val MONITORING_SERVICE = "MonitoringService"
    const val BEACON_SCAN_SERVICE = "BeaconScanService"
    const val MQTT_SERVICE = "MqttService"
    const val MESSENGER_SYNC_SERVICE = "MessengerSync"

    // Network
    const val MQTT_NETWORK_CLIENT = "MqttNetworkClient"
    const val RETROFIT_CLIENT = "RetrofitClient"
    const val AUTH_INTERCEPTOR = "AuthInterceptor"
    const val TOKEN_AUTHENTICATOR = "TokenAuthenticator"

    // UI - Screens
    const val TRAINING_EVALUATION_SCREEN = "TrainingEvaluationScreen"
    const val INTERVIEW_SCREEN = "InterviewScreen"
    const val RELIGION_SCREEN = "ReligionScreen"
    const val CLINIC_SCREEN = "ClinicScreen"
    const val MESSENGER_SCREEN = "MessengerScreen"
    const val MONITORING_SCREEN = "MonitoringScreen"
    const val HOME_SCREEN = "HomeScreen"
    const val AUTH_SCREEN = "AuthScreen"
    const val LOGIN_SCREEN = "LoginScreen"

    // UI - ViewModels
    const val INTERVIEW_DASHBOARD_VM = "InterviewDashboardVM"
    const val MESSENGER_VM = "MessengerVM"

    // Utils
    const val DATE_TIME_HELPER = "DateTimeHelper"
    const val DEVICE_UTILS = "DeviceUtils"

    // General
    const val WEAR_APP = "wearapp"
    const val UNKNOWN = "Unknown"

    /**
     * 개발/디버깅용 상세 로그 활성화 여부
     * 릴리스 빌드에서는 false로 설정
     */
    const val ENABLE_VERBOSE_LOGGING = true

    /**
     * 네트워크 통신 상세 로그 활성화 여부
     */
    const val ENABLE_NETWORK_LOGGING = true

    /**
     * 센서 데이터 상세 로그 활성화 여부
     */
    const val ENABLE_SENSOR_LOGGING = false
}
