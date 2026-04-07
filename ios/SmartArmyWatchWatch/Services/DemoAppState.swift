//
//  DemoAppState.swift
//  SmartArmyWatchWatch
//
//  데모 통합: MQTT + 심박 + BLE + 대략 30초 주기 전송
//

import Foundation
import Combine
import WatchKit

@MainActor
final class DemoAppState: ObservableObject {
    // MARK: - Published
    @Published var connectionStatus: String = "Disconnected"
    @Published var lastMessage: String = ""
    @Published var heartRateBPM: Int = 0
    @Published var toastMessage: String?
    @Published var isToastError: Bool = false
    @Published var lastSentAt: Date?

    // MARK: - Services
    private var mqtt: MQTTServiceProtocol!
    private let heartRate = HeartRateService()
    private let ble = BLEScanService()
    private var timer: AnyCancellable?
    private var cancellables = Set<AnyCancellable>()

    private let watchId = AppConfig.defaultWatchId
    private let encoder = JSONEncoder()

    func onAppear() {
        setupMQTT()
        heartRate.requestAuthorization()
        heartRate.startObserving()
        heartRate.$lastHeartRate
            .receive(on: DispatchQueue.main)
            .assign(to: &$heartRateBPM)
        ble.startScanning()

        timer = Timer.publish(every: TimeInterval(AppConfig.transmissionIntervalSeconds), on: .main, in: .common)
            .autoconnect()
            .sink { [weak self] _ in
                self?.sendPeriodicData()
            }
    }

    func onDisappear() {
        timer?.cancel()
        timer = nil
        mqtt?.disconnect()
        heartRate.stopObserving()
        ble.stopScanning()
    }

    private func setupMQTT() {
        #if canImport(CocoaMQTT)
        let svc = CocoaMQTTService(
            host: AppConfig.mqttBrokerHost,
            port: AppConfig.mqttBrokerPort,
            clientId: AppConfig.mqttClientId()
        )
        svc.onMessageReceived = { [weak self] topic, payload in
            Task { @MainActor in
                self?.lastMessage = "\(topic) → \(payload)"
            }
        }
        svc.onConnectionChanged = { [weak self] status in
            Task { @MainActor in
                self?.connectionStatus = status
                if status.contains("Error") || status.contains("Max retries") {
                    self?.showToast(status, isError: true)
                }
            }
        }
        mqtt = svc
        #else
        mqtt = StubMQTTService()
        connectionStatus = "MQTT: Add CocoaMQTT package"
        showToast("CocoaMQTT 패키지를 추가해 주세요", isError: true)
        #endif

        mqtt.connectionStatus
            .receive(on: DispatchQueue.main)
            .assign(to: &$connectionStatus)

        mqtt.lastMessage
            .receive(on: DispatchQueue.main)
            .sink { [weak self] msg in
                self?.lastMessage = msg
            }
            .store(in: &cancellables)

        let topics = [AppConfig.devicePushTopic(watchId: watchId)]
        mqtt.connect()
        mqtt.subscribe(topics: topics)
    }

    func sendPeriodicData() {
        guard mqtt.isConnected else {
            showToast("전송 실패: 연결되지 않음", isError: true)
            return
        }
        let battery = Int(WKInterfaceDevice.current().batteryLevel * 100)
        if battery < 0 { /* 시뮬레이터 */ }
        let payload = DeviceTransmissionData.makeDemo(
            watchId: watchId,
            heartRateBpm: heartRateBPM > 0 ? heartRateBPM : nil,
            batteryLevel: max(0, battery),
            isCharging: false,
            beaconId: ble.discoveredBeaconId,
            beaconRssi: ble.beaconRssi
        )
        guard let data = try? encoder.encode(payload) else { return }
        let topic = AppConfig.dataTopic(gisu: "M25-08", regiment: 25, hunNo: "124", watchId: watchId)
        mqtt.publish(topic: topic, payload: data, qos: 1)
        lastSentAt = Date()
        showToast("전송 완료", isError: false)
    }

    func showToast(_ message: String, isError: Bool) {
        toastMessage = message
        isToastError = isError
        Task { @MainActor in
            try? await Task.sleep(nanoseconds: 2_500_000_000)
            if toastMessage == message {
                toastMessage = nil
            }
        }
    }
}
