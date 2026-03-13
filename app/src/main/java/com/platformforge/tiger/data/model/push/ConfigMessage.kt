package com.platformforge.tiger.data.model.push

import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

/**
 * CONFIG 타입 MQTT 메시지
 * 확장 가능한 구조로 다양한 설정 변경 지원
 *
 * 예시:
 * {
 *   "type": "CONFIG",
 *   "data": {
 *     "configType": "BLE_TRIGGER",
 *     "bleMode": "ADVERTISING",
 *     "duration": 30
 *   },
 *   ...
 * }
 */
data class ConfigMessage(
    @SerializedName("messageId") override val messageId: String,
    @SerializedName("timestamp") override val timestamp: String,
    @SerializedName("type") override val type: String = "CONFIG",
    @SerializedName("title") override val title: String,
    @SerializedName("content") override val content: String,
    @SerializedName("priority") override val priority: String,
    @SerializedName("sender") override val sender: String,
    @SerializedName("data") val data: JsonObject  // 확장 가능한 JSON 객체
) : PushMessage()
