package com.platformforge.tiger.data.model.push

import com.google.gson.annotations.SerializedName

/**
 * MQTT 푸시 메시지 봉인 클래스
 */
sealed class PushMessage {
    abstract val messageId: String
    abstract val timestamp: String
    abstract val type: String
    abstract val title: String
    abstract val content: String
    abstract val priority: String
    abstract val sender: String

    /**
     * 우선순위를 enum으로 변환
     */
    fun getPriorityEnum(): MessagePriority {
        return when (priority.lowercase()) {
            "critical" -> MessagePriority.CRITICAL
            "high" -> MessagePriority.HIGH
            else -> MessagePriority.NORMAL
        }
    }
}

/**
 * 채팅 메시지
 */
data class ChatMessage(
    @SerializedName("messageId") override val messageId: String,
    @SerializedName("timestamp") override val timestamp: String,
    @SerializedName("type") override val type: String = "chat",
    @SerializedName("title") override val title: String,
    @SerializedName("content") override val content: String,
    @SerializedName("priority") override val priority: String,
    @SerializedName("sender") override val sender: String
) : PushMessage()

/**
 * 일반 푸시 메시지
 */
data class GeneralMessage(
    @SerializedName("messageId") override val messageId: String,
    @SerializedName("timestamp") override val timestamp: String,
    @SerializedName("type") override val type: String = "general",
    @SerializedName("title") override val title: String,
    @SerializedName("content") override val content: String,
    @SerializedName("priority") override val priority: String,
    @SerializedName("sender") override val sender: String,
    @SerializedName("expiry") val expiry: String? = null
) : PushMessage()

/**
 * 면담 알림
 */
data class InterviewMessage(
    @SerializedName("messageId") override val messageId: String,
    @SerializedName("timestamp") override val timestamp: String,
    @SerializedName("type") override val type: String = "interview",
    @SerializedName("title") override val title: String,
    @SerializedName("content") override val content: String,
    @SerializedName("priority") override val priority: String,
    @SerializedName("sender") override val sender: String,
    @SerializedName("location") val location: String? = null,
    @SerializedName("appointmentTime") val appointmentTime: String? = null
) : PushMessage()

/**
 * 긴급 알림
 */
data class EmergencyMessage(
    @SerializedName("messageId") override val messageId: String,
    @SerializedName("timestamp") override val timestamp: String,
    @SerializedName("type") override val type: String = "emergency",
    @SerializedName("title") override val title: String,
    @SerializedName("content") override val content: String,
    @SerializedName("priority") override val priority: String,
    @SerializedName("sender") override val sender: String,
    @SerializedName("location") val location: String? = null,
    @SerializedName("requireAck") val requireAck: Boolean = false
) : PushMessage()

/**
 * 근무 배정 알림
 */
data class DutyAssignmentMessage(
    @SerializedName("messageId") override val messageId: String,
    @SerializedName("timestamp") override val timestamp: String,
    @SerializedName("type") override val type: String = "duty_assignment",
    @SerializedName("title") override val title: String,
    @SerializedName("content") override val content: String,
    @SerializedName("priority") override val priority: String,
    @SerializedName("sender") override val sender: String,
    @SerializedName("data") val data: DutyAssignmentData? = null
) : PushMessage()

/**
 * 근무 배정 상세 데이터
 */
data class DutyAssignmentData(
    @SerializedName("scheduleId") val scheduleId: Int,
    @SerializedName("dutyDate") val dutyDate: String,
    @SerializedName("dutyStartDatetime") val dutyStartDatetime: String,
    @SerializedName("dutyEndDatetime") val dutyEndDatetime: String,
    @SerializedName("requiredPersonnel") val requiredPersonnel: Int,
    @SerializedName("description") val description: String? = null
)
