package com.platformforge.tiger.presentation.model

/**
 * MQTT로 전송할 디바이스 데이터 모델
 */
data class DeviceData(
    val deviceId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val latitude: Double? = null,
    val longitude: Double? = null,
    val heartRate: Float? = null,
    val battery: Int? = null,
    val extra: Map<String, Any>? = null
)
