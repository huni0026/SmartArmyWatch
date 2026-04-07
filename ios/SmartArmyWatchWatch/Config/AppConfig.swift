//
//  AppConfig.swift
//  SmartArmyWatchWatch
//
//  watchOS 데모용 설정 (Android build.gradle.kts / MqttConstants 와 동일)
//

import Foundation

enum AppConfig {
    // MARK: - Server (개발 환경)
    static let mqttBrokerHost = "106.241.31.17"
    static let mqttBrokerPort: UInt16 = 21883
    static let apiBaseURL = "http://106.241.31.17:20081"
    static let websocketBaseURL = "ws://106.241.31.17:20082"

    // MARK: - MQTT
    static let mqttBrokerURL = "tcp://\(mqttBrokerHost):\(mqttBrokerPort)"
    /// 대략 30초 주기 (데모)
    static let transmissionIntervalSeconds: Int = 30
    /// 재연결 대기 (초)
    static let reconnectDelaySeconds: Int = 2
    static let maxReconnectAttempts: Int = 5

    // MARK: - Topic
    static let topicPrefix = "smartarmy/data"
    static let pushGroupPrefix = "smartarmy/push/group"
    static let pushDevicePrefix = "smartarmy/push/device"

    /// 데이터 전송 토픽: smartarmy/data/{gisu}/{regiment}/{hunNo}/{watchId}
    static func dataTopic(gisu: String, regiment: Int, hunNo: String, watchId: String) -> String {
        "\(topicPrefix)/\(gisu)/\(regiment)/\(hunNo)/\(watchId)"
    }

    /// 디바이스 푸시 구독: smartarmy/push/device/{watchId}/+
    static func devicePushTopic(watchId: String) -> String {
        "\(pushDevicePrefix)/\(watchId)/+"
    }

    /// 데모용 기본 watchId (로그인 없이 사용)
    static let defaultWatchId = "SW-DEMO-001"
    /// 데모용 clientId
    static func mqttClientId() -> String {
        "WATCH_\(defaultWatchId)_\(UUID().uuidString.prefix(8))"
    }
}
