package com.platformforge.tiger.data.model.profile

/**
 * GET /smartwatch/profile 응답 모델
 */
data class ProfileResponse(
    val success: Boolean,
    val message: String?,
    val consented: Boolean,
    val consentedAt: String?,
    val infoStatus: String,  // COMPLETED, PARTIAL, NONE
    val healthProfile: HealthProfile?,
    val timestamp: String?
)

data class HealthProfile(
    val bloodType: String?,
    val rhFactor: String?,
    val allergies: List<String>?,
    val chronicDiseases: List<String>?,
    val medications: List<String>?,
    val previousSurgeries: List<String>?,
    val familyHistory: List<String>?,
    val smokingStatus: String?,
    val drinkingStatus: String?,
    val exerciseFrequency: String?,
    val emergencyContact: EmergencyContact?,
    val additionalNotes: String?
)

data class EmergencyContact(
    val name: String?,
    val relationship: String?,
    val phone: String?
)
