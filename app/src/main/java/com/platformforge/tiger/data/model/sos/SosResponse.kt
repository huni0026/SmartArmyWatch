package com.platformforge.tiger.data.model.sos

/**
 * SOS 긴급 요청 응답 데이터 모델
 */
data class SosResponse(
    val success: Boolean,
    val sosId: Int? = null,
    val requestTime: String? = null,
    val message: String? = null,
    val hunName: String? = null,
    val eduCmpn: Int? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val medicalFacilities: List<MedicalFacility>? = null
)

/**
 * 인근 의료시설 정보 모델
 */
data class MedicalFacility(
    val name: String,
    val distance: String,
    val latitude: Double,
    val longitude: Double
)
