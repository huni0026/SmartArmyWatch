//
//  DeviceTransmissionData.swift
//  SmartArmyWatchWatch
//
//  MQTT 전송 페이로드 (Android MonitoringData.kt DeviceTransmissionData 와 동일 스키마)
//

import Foundation

struct DeviceTransmissionData: Codable {
    let deviceId: String
    let timestamp: String
    let collectedAt: String
    let location: LocationData
    let beacon: BeaconInfoData?
    let heartRate: HeartRateData?
    let deviceStatus: DeviceInfoData
}

struct LocationData: Codable {
    let latitude: Double
    let longitude: Double
    let altitude: Double?
    let gpsAccuracy: Double
    let timestamp: String
}

struct HeartRateData: Codable {
    let bpm: Int
    let heartRateConfidence: Int
    let timestamp: String
}

struct DeviceInfoData: Codable {
    let batteryLevel: Int
    let signalStrength: Int
    let temperature: Double
    let deviceStatus: String
    let bodyOff: Bool
}

struct BeaconInfoData: Codable {
    let beaconId: String
    let beaconRssi: Int
    let beaconAccuracy: Double
    let txPower: Int
    let timestamp: String
}

extension DeviceTransmissionData {
    /// 서버 형식 타임스탬프: yyyy-MM-dd HH:mm:ss (Asia/Seoul)
    static func formatTimestamp(_ date: Date = Date()) -> String {
        let formatter = DateFormatter()
        formatter.dateFormat = "yyyy-MM-dd HH:mm:ss"
        formatter.timeZone = TimeZone(identifier: "Asia/Seoul")
        formatter.locale = Locale(identifier: "en_US_POSIX")
        return formatter.string(from: date)
    }

    /// 데모용 전송 데이터 생성 (위치/비콘은 단순값, 심박/배터리 연동)
    static func makeDemo(
        watchId: String,
        heartRateBpm: Int?,
        batteryLevel: Int,
        isCharging: Bool = false,
        beaconId: String? = nil,
        beaconRssi: Int? = nil
    ) -> DeviceTransmissionData {
        let now = formatTimestamp()
        let location = LocationData(
            latitude: 0.0,
            longitude: 0.0,
            altitude: nil,
            gpsAccuracy: 0,
            timestamp: now
        )
        let beacon: BeaconInfoData? = {
            guard let id = beaconId, let rssi = beaconRssi else { return nil }
            return BeaconInfoData(
                beaconId: id,
                beaconRssi: rssi,
                beaconAccuracy: 0,
                txPower: -59,
                timestamp: now
            )
        }()
        let heartRate: HeartRateData? = {
            guard let bpm = heartRateBpm, bpm > 0 else { return nil }
            return HeartRateData(bpm: bpm, heartRateConfidence: 95, timestamp: now)
        }()
        let deviceStatus = DeviceInfoData(
            batteryLevel: batteryLevel,
            signalStrength: -65,
            temperature: 36.5,
            deviceStatus: isCharging ? "CHARGING" : "ONLINE",
            bodyOff: false
        )
        return DeviceTransmissionData(
            deviceId: watchId,
            timestamp: now,
            collectedAt: now,
            location: location,
            beacon: beacon,
            heartRate: heartRate,
            deviceStatus: deviceStatus
        )
    }
}
