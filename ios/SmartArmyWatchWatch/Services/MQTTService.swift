//
//  MQTTService.swift
//  SmartArmyWatchWatch
//
//  MQTT 연결/구독/수신/송신 + 재연결 (Android MqttManager / MqttNetworkClient 대응)
//

import Foundation
import Combine
#if canImport(CocoaMQTT)
import CocoaMQTT
#endif

// MARK: - Protocol (의존성 교체용)

protocol MQTTServiceProtocol: AnyObject {
    var connectionStatus: AnyPublisher<String, Never> { get }
    var lastMessage: AnyPublisher<String, Never> { get }
    var isConnected: Bool { get }
    func connect()
    func disconnect()
    func publish(topic: String, payload: Data, qos: Int)
    func subscribe(topics: [String])
}

// MARK: - CocoaMQTT 구현 (iOS/watchOS)

#if canImport(CocoaMQTT)
final class CocoaMQTTService: NSObject, MQTTServiceProtocol {
    private var mqtt: CocoaMQTT?
    private let host: String
    private let port: UInt16
    private let clientId: String
    private var subscribeTopicsList: [String] = []

    private let connectionStatusSubject = CurrentValueSubject<String, Never>("Disconnected")
    private let lastMessageSubject = PassthroughSubject<String, Never>()

    private var reconnectAttempts = 0
    private var reconnectWorkItem: DispatchWorkItem?
    private let queue = DispatchQueue(label: "com.smartarmy.mqtt")

    var connectionStatus: AnyPublisher<String, Never> { connectionStatusSubject.eraseToAnyPublisher() }
    var lastMessage: AnyPublisher<String, Never> { lastMessageSubject.eraseToAnyPublisher() }
    var isConnected: Bool { mqtt?.connState == .connected }

    var onMessageReceived: ((String, String) -> Void)?
    var onConnectionChanged: ((String) -> Void)?

    init(host: String, port: UInt16, clientId: String) {
        self.host = host
        self.port = port
        self.clientId = clientId
        super.init()
    }

    func connect() {
        queue.async { [weak self] in
            guard let self = self else { return }
            if self.mqtt?.connState == .connected {
                self.connectionStatusSubject.send("Connected")
                return
            }
            self.connectionStatusSubject.send("Connecting...")
            self.onConnectionChanged?("Connecting...")

            let mqtt = CocoaMQTT(clientID: self.clientId, host: self.host, port: self.port)
            mqtt.keepAlive = 60
            mqtt.autoReconnect = true
            mqtt.cleanSession = true
            mqtt.delegate = self
            self.mqtt = mqtt
            _ = mqtt.connect()
        }
    }

    func disconnect() {
        reconnectWorkItem?.cancel()
        reconnectWorkItem = nil
        reconnectAttempts = AppConfig.maxReconnectAttempts
        mqtt?.disconnect()
        mqtt = nil
        connectionStatusSubject.send("Disconnected")
        onConnectionChanged?("Disconnected")
    }

    func publish(topic: String, payload: Data, qos: Int = 1) {
        guard isConnected, let mqtt = mqtt else { return }
        let qos = CocoaMQTTQoS(rawValue: UInt8(qos)) ?? .qos1
        mqtt.publish(topic, withString: String(data: payload, encoding: .utf8) ?? "", qos: qos)
    }

    func subscribe(topics: [String]) {
        subscribeTopicsList = topics
        guard let mqtt = mqtt, mqtt.connState == .connected else { return }
        for topic in topics {
            mqtt.subscribe(topic, qos: .qos1)
        }
    }

    private func resubscribe() {
        for topic in subscribeTopicsList {
            mqtt?.subscribe(topic, qos: .qos1)
        }
    }

    private func attemptReconnect() {
        guard reconnectAttempts < AppConfig.maxReconnectAttempts else {
            connectionStatusSubject.send("Max retries reached")
            onConnectionChanged?("Max retries reached")
            return
        }
        reconnectAttempts += 1
        let delay = AppConfig.reconnectDelaySeconds * reconnectAttempts
        connectionStatusSubject.send("Reconnecting... (\(reconnectAttempts)/\(AppConfig.maxReconnectAttempts))")
        onConnectionChanged?("Reconnecting...")

        let item = DispatchWorkItem { [weak self] in
            self?.connect()
        }
        reconnectWorkItem = item
        queue.asyncAfter(deadline: .now() + .seconds(delay), execute: item)
    }
}

extension CocoaMQTTService: CocoaMQTTDelegate {
    func mqtt(_ mqtt: CocoaMQTT, didConnectAck ack: CocoaMQTTConnAck) {
        DispatchQueue.main.async { [weak self] in
            self?.reconnectAttempts = 0
            self?.connectionStatusSubject.send("Connected")
            self?.onConnectionChanged?("Connected")
            self?.resubscribe()
        }
    }

    func mqtt(_ mqtt: CocoaMQTT, didPublishMessage message: CocoaMQTTMessage, id: UInt16) {}

    func mqtt(_ mqtt: CocoaMQTT, didPublishAck id: UInt16) {}

    func mqtt(_ mqtt: CocoaMQTT, didReceiveMessage message: CocoaMQTTMessage, id: UInt16) {
        let topic = message.topic
        let payload = message.string ?? ""
        DispatchQueue.main.async { [weak self] in
            self?.lastMessageSubject.send("\(topic) → \(payload)")
            self?.onMessageReceived?(topic, payload)
        }
    }

    func mqtt(_ mqtt: CocoaMQTT, didSubscribeTopics success: NSDictionary, failed: [String]) {}

    func mqtt(_ mqtt: CocoaMQTT, didUnsubscribeTopics topics: [String]) {}

    func mqttDidPing(_ mqtt: CocoaMQTT) {}

    func mqttDidReceivePong(_ mqtt: CocoaMQTT) {}

    func mqttDidDisconnect(_ mqtt: CocoaMQTT, withError err: Error?) {
        DispatchQueue.main.async { [weak self] in
            guard let self = self else { return }
            self.connectionStatusSubject.send("Connection Lost")
            self.onConnectionChanged?("Connection Lost")
            self.attemptReconnect()
        }
    }
}
#else
// CocoaMQTT 미사용 시 스텁 (watchOS 전용 빌드 시 다른 패키지로 교체)
final class StubMQTTService: MQTTServiceProtocol {
    let connectionStatus = Just("Unavailable (add CocoaMQTT)").eraseToAnyPublisher()
    let lastMessage = Empty<String, Never>().eraseToAnyPublisher()
    var isConnected: Bool { false }
    func connect() {}
    func disconnect() {}
    func publish(topic: String, payload: Data, qos: Int) {}
    func subscribe(topics: [String]) {}
}
#endif
