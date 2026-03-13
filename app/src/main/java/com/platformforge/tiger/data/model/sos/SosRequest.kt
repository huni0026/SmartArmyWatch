package com.platformforge.tiger.data.model.sos

/**
 * SOS 긴급 요청 데이터 모델
 *
 * 비콘 우선 정책:
 * - 비콘 감지 시: latitude/longitude는 null, beaconId 전송
 * - 비콘 미감지 시: latitude/longitude 전송, beaconId는 null
 * - 모든 필드는 명시적으로 null 값을 포함하여 전송
 */
data class SosRequest(
    val latitude: Double? = null,      // GPS 위도 (비콘 없을 때만)
    val longitude: Double? = null,     // GPS 경도 (비콘 없을 때만)
    val beaconId: String? = null       // 비콘 ID (비콘 감지 시)
)
