package com.platformforge.tiger.data.model.monitoring

import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * GPS 위치, 심박수, 배터리 데이터를 담는 데이터 클래스
 */
data class MonitoringData(
    val latitude: Double,           // 위도
    val longitude: Double,          // 경도
    val accuracy: Float,            // GPS 정확도 (미터)
    val altitude: Double?,          // 고도 (미터, nullable)
    val speed: Float?,              // 속도 (m/s, nullable)
    val bearing: Float?,            // 방향 (도, nullable)
    val satelliteCount: Int,        // 수신된 위성 개수
    val heartRate: Int,             // 심박수 (BPM)
    val heartRateAccuracy: Int,     // 심박수 센서 정확도
    val timestamp: Long             // 측정 시간 (밀리초)
) {
    companion object {
        fun empty() = MonitoringData(
            latitude = 0.0,
            longitude = 0.0,
            accuracy = 0f,
            altitude = null,
            speed = null,
            bearing = null,
            satelliteCount = 0,
            heartRate = 0,
            heartRateAccuracy = 0,
            timestamp = System.currentTimeMillis()
        )
    }

    /**
     * MQTT 전송용 데이터로 변환
     * @param watchId 워치 ID
     * @param battery 배터리 잔량 (%)
     * @param isCharging 충전 중 여부
     * @param bodyOff 센서 미착용 여부 (true: 벗음, false: 착용)
     * @param beaconMacAddress 비콘 MAC 주소 (nullable)
     * @param beaconRssi 비콘 신호 세기 (nullable)
     * @param beaconDistance 비콘까지의 거리 (nullable)
     * @param beaconTxPower 비콘 TX Power (nullable)
     * @param beaconTimestamp 비콘 감지 시점 (nullable)
     * @param heartRateTimestamp 심박수 측정 시점 (nullable)
     * @return MQTT 전송 형식의 데이터
     */
    fun toTransmissionData(
        watchId: String,
        battery: Int,
        isCharging: Boolean = false,
        bodyOff: Boolean = false,
        beaconMacAddress: String? = null,
        beaconRssi: Int? = null,
        beaconDistance: Double? = null,
        beaconTxPower: Int? = null,
        beaconTimestamp: Long? = null,
        heartRateTimestamp: Long? = null
    ): DeviceTransmissionData {
        // 전체 패킷의 timestamp는 전송 시점 (현재 시간)
        val now = System.currentTimeMillis()
        val transmissionTimestamp = DeviceTransmissionData.formatTimestamp(now)
        // collectedAt은 GPS 측정 시점 (MonitoringData의 timestamp)
        val collectedAtTimestamp = DeviceTransmissionData.formatTimestamp(this.timestamp)

        // 비콘 데이터 생성 (비콘이 있을 때만)
        val beaconData = if (beaconMacAddress != null && beaconRssi != null) {
            // 비콘 MAC 주소를 서버 형식으로 정규화 (콜론 제거, 대문자)
            val normalizedMacAddress = com.platformforge.tiger.manager.BeaconManager.normalizeBeaconMacAddress(beaconMacAddress)
            BeaconInfoData(
                beaconId = normalizedMacAddress,
                beaconRssi = beaconRssi,
                beaconAccuracy = beaconDistance ?: 0.0,
                txPower = beaconTxPower ?: -59, // 기본값 -59 dBm
                timestamp = DeviceTransmissionData.formatTimestamp(beaconTimestamp ?: now)
            )
        } else null

        // GPS 데이터 생성 (항상 포함)
        val locationData = LocationData(
            latitude = this.latitude,
            longitude = this.longitude,
            altitude = this.altitude,
            gpsAccuracy = this.accuracy,
            timestamp = collectedAtTimestamp
        )

        // 심박수 데이터 (심박수가 있을 때만)
        val heartRateData = if (this.heartRate > 0) {
            HeartRateData(
                bpm = this.heartRate,
                heartRateConfidence = 95, // 기본값 95% (센서 정확도 높음)
                timestamp = DeviceTransmissionData.formatTimestamp(heartRateTimestamp ?: now)
            )
        } else null

        return DeviceTransmissionData(
            deviceId = watchId,
            timestamp = transmissionTimestamp,
            collectedAt = collectedAtTimestamp,
            location = locationData,
            beacon = beaconData,
            heartRate = heartRateData,
            deviceStatus = DeviceInfoData(
                batteryLevel = battery,
                signalStrength = -65, // 기본값 -65 dBm (RSSI)
                temperature = 36.5,   // 기본값 36.5도 (체온)
                deviceStatus = if (isCharging) "CHARGING" else "ONLINE",
                bodyOff = bodyOff
            )
        )
    }
}

/**
 * MQTT 전송용 데이터 모델
 * 형식: smartarmy/data/{훈련기수}/{연대}/{중대-번호}/{watchId}
 */
@Serializable
data class DeviceTransmissionData(
    val deviceId: String,
    val timestamp: String,      // 전송 시점 (yyyy-MM-dd HH:mm:ss)
    val collectedAt: String,    // 데이터 수집 시점 (yyyy-MM-dd HH:mm:ss)
    val location: LocationData,
    val beacon: BeaconInfoData?,
    val heartRate: HeartRateData?,
    val deviceStatus: DeviceInfoData
) {
    companion object {
        /**
         * Unix timestamp(밀리초)를 서버 형식으로 변환
         * 예: "2025-09-23 10:30:00"
         */
        fun formatTimestamp(timestampMillis: Long): String {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            dateFormat.timeZone = TimeZone.getTimeZone("Asia/Seoul") // 한국 시간 사용
            return dateFormat.format(Date(timestampMillis))
        }
    }
}

@Serializable
data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double?,
    val gpsAccuracy: Float,
    val timestamp: String       // GPS 측정 시점 (yyyy-MM-dd HH:mm:ss)
)

@Serializable
data class HeartRateData(
    val bpm: Int,
    val heartRateConfidence: Int,
    val timestamp: String       // 심박수 측정 시점 (yyyy-MM-dd HH:mm:ss)
)

@Serializable
data class DeviceInfoData(
    val batteryLevel: Int,     // 배터리 잔량 (%)
    val signalStrength: Int,   // 신호 세기 (RSSI, dBm)
    val temperature: Double,   // 온도 (체온 등)
    val deviceStatus: String,  // "ONLINE" 또는 "OFFLINE"
    val bodyOff: Boolean       // 센서 미착용 여부 (true: 벗음, false: 착용)
)

@Serializable
data class BeaconInfoData(
    val beaconId: String,       // 비콘 MAC 주소
    val beaconRssi: Int,        // 신호 세기 (RSSI, dBm)
    val beaconAccuracy: Double, // 비콘 정확도 (추정 거리, 미터)
    val txPower: Int,           // 송신 출력 (TX Power, dBm)
    val timestamp: String       // 비콘 감지 시점 (yyyy-MM-dd HH:mm:ss)
)

/**
 * 충전 중 전용 MQTT 전송 데이터 모델
 * 충전 중에는 GPS, 심박수 데이터를 전송하지 않고 충전 상태만 전송
 *
 * 더 이상 사용하지 않음 - 충전 중에도 일반 DeviceTransmissionData를 사용
 */
/*
@Serializable
data class ChargingStatusData(
    val watchId: String,
    val timestamp: String, // ISO 8601 형식
    val status: String = "charging", // 상태: "charging"
    val batteryLevel: Int, // 배터리 잔량 (%)
    val chargingType: String? = null // 충전 방식 (AC/USB/Wireless)
)
*/

/**
 * GPS 상태 열거형
 */
enum class GpsStatus {
    DISABLED,       // GPS 비활성화
    SEARCHING,      // 위성 검색 중
    FIXED,         // 위치 고정됨
    LOST,          // 신호 손실
    ERROR          // 오류
}

/**
 * 센서 상태 열거형
 */
enum class SensorStatus {
    UNAVAILABLE,    // 센서 없음
    CONNECTING,     // 연결 중
    CONNECTED,      // 연결됨
    DISCONNECTED,   // 연결 끊김
    ERROR          // 오류
}

/**
 * 모니터링 서비스의 상태를 관리하는 데이터 클래스
 */
data class MonitoringState(
    val isMonitoring: Boolean = false,
    val currentData: MonitoringData? = null,
    val gpsStatus: GpsStatus = GpsStatus.DISABLED,
    val heartRateStatus: SensorStatus = SensorStatus.UNAVAILABLE,
    val lastGpsUpdate: Long = 0L,
    val lastHeartRateUpdate: Long = 0L,
    val currentBeaconId: String? = null,  // 현재 감지된 비콘 ID (MAC 주소)
    val isCharging: Boolean = false,       // 충전 중 여부
    val chargingType: String? = null,      // 충전 타입 (AC/USB/Wireless)
    val batteryLevel: Int = 0,             // 배터리 레벨 (%)
    val satelliteCount: Int = 0,           // GNSS 위성 개수 (Fix에 사용 중)
    val totalSatellites: Int = 0,          // GNSS 전체 위성 개수 (시야 내)
    val error: String? = null
) {
    val isGpsActive: Boolean
        get() = gpsStatus == GpsStatus.FIXED

    val isHeartRateActive: Boolean
        get() = heartRateStatus == SensorStatus.CONNECTED

    val hasValidData: Boolean
        get() = currentData != null && isGpsActive && isHeartRateActive
}