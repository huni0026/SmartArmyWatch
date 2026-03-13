package com.platformforge.tiger.service.monitoring

import android.content.Context
import android.provider.Settings
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonSyntaxException
import com.platformforge.tiger.data.model.monitoring.DeviceTransmissionData
import com.platformforge.tiger.datastore.MonitoringDataStore
import com.platformforge.tiger.manager.MqttManager
import com.platformforge.tiger.utils.LogTags
import com.platformforge.tiger.utils.MqttConstants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * MQTT 통신 모니터
 *
 * MQTT 연결, 데이터 전송, 메시지 수신 처리
 */
class MqttMonitor(
    private val context: Context,
    private val scope: CoroutineScope,
    private val callback: MqttMonitorCallback
) {
    companion object {
        private const val TAG = LogTags.MONITORING_SERVICE
    }

    /**
     * MQTT 모니터 콜백 인터페이스
     */
    interface MqttMonitorCallback {
        /**
         * MQTT 연결 성공 시 호출
         */
        fun onMqttConnected()

        /**
         * MQTT 연결 해제 시 호출
         */
        fun onMqttDisconnected()

        /**
         * MQTT 메시지 수신 시 호출
         * @param topic 토픽
         * @param message 메시지 (JSON 문자열)
         */
        fun onMessageReceived(topic: String, message: String)

        /**
         * MQTT 에러 발생 시 호출
         * @param error 에러 메시지
         */
        fun onMqttError(error: String)

        /**
         * 훈련병 정보 가져오기 (토픽 생성용)
         * @return AuthState 정보
         */
        fun getAuthInfo(): AuthInfo?
    }

    /**
     * 인증 정보 데이터 클래스
     */
    data class AuthInfo(
        val isLoggedIn: Boolean,
        val watchId: String?,
        val eduRgmn: Int,
        val battalion: Int,
        val eduCmpn: Int,
        val eduPltn: Int,
        val eduSqud: Int
    )

    private val gson = Gson()

    /**
     * MQTT 초기화 및 연결
     */
    fun initialize() {
        scope.launch {
            try {
                Log.d(TAG, "Initializing MQTT...")

                val authInfo = callback.getAuthInfo()
                val watchId = authInfo?.watchId

                if (watchId == null) {
                    Log.w(TAG, "Cannot initialize MQTT: watchId is null")
                    return@launch
                }

                Log.d(TAG, "AuthState - isLoggedIn: ${authInfo.isLoggedIn}, watchId: $watchId")

                val brokerUrl = MqttManager.mqttBrokerUrl.value

                Log.d(TAG, "Broker URL: $brokerUrl")

                // 계층적 구독 토픽 생성
                val subscribeTopics = if (authInfo.isLoggedIn &&
                    authInfo.eduRgmn > 0 &&
                    authInfo.battalion > 0 &&
                    authInfo.eduCmpn > 0 &&
                    authInfo.eduPltn > 0 &&
                    authInfo.eduSqud > 0
                ) {
                    val topics = MqttConstants.buildHierarchicalPushTopics(
                        regiment = authInfo.eduRgmn,
                        battalion = authInfo.battalion,
                        company = authInfo.eduCmpn,
                        platoon = authInfo.eduPltn,
                        squad = authInfo.eduSqud
                    ).toMutableList()

                    // 개인 디바이스 푸시 토픽 추가
                    val deviceTopic = MqttConstants.buildDevicePushTopic(watchId)
                    topics.add(deviceTopic)
                    Log.d(TAG, "Device push topic added: $deviceTopic")

                    Log.d(TAG, "All push topics: $topics")
                    topics
                } else {
                    Log.w(TAG, "User not logged in or missing unit info - no subscriptions")
                    emptyList()
                }

                // Device ID (ANDROID_ID)
                val deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
                val mqttClientId = "WATCH_${deviceId}"
                Log.d(TAG, "MQTT Client ID: $mqttClientId")

                Log.d(TAG, "Calling MqttManager.init()...")
                MqttManager.init(
                    context = context,
                    brokerUrl = brokerUrl,
                    clientId = mqttClientId,
                    subscribeTopics = subscribeTopics,
                    onMessageReceived = ::handleMqttMessage,
                    onConnectionStatusChanged = { status ->
                        Log.d(TAG, "MQTT connection status: $status")
                        if (status == "Connect Error") {
                            MqttManager.reconnect(scope)
                        }
                    },
                    onConnected = ::onMqttConnected
                )

                Log.d(TAG, "MqttManager.init() completed, starting connection...")
                MqttManager.connect(scope)
                Log.d(TAG, "MQTT initialization completed")

            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize MQTT", e)
                callback.onMqttError("MQTT initialization failed: ${e.message}")
            }
        }
    }

    /**
     * MQTT 연결 성공 콜백
     */
    private fun onMqttConnected() {
        Log.d(TAG, "MQTT connected successfully")
        callback.onMqttConnected()
    }

    /**
     * MQTT 메시지 수신 처리
     */
    private fun handleMqttMessage(topic: String, message: String) {
        try {
            Log.d(TAG, "MQTT message received on topic [$topic]: $message")

            // JSON 파싱 시도
            val payload = try {
                gson.fromJson(message, JsonObject::class.java)
            } catch (e: JsonSyntaxException) {
                Log.w(TAG, "Non-JSON message received on topic [$topic]: $message", e)
                callback.onMessageReceived(topic, message)
                return
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse MQTT message: $message", e)
                return
            }

            if (payload == null) {
                Log.w(TAG, "Null payload received from topic [$topic]")
                return
            }

            // 콜백으로 전달 (Service에서 CONFIG/일반 메시지 분기 처리)
            callback.onMessageReceived(topic, message)

        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error handling MQTT message: $message", e)
        }
    }

    /**
     * MQTT 데이터 전송
     */
    suspend fun transmitData(data: DeviceTransmissionData) {
        try {
            val topic = MqttManager.buildMqttDataTopic()
            if (topic == null) {
                Log.w(TAG, "Cannot send MQTT data: topic is null (trainee info not available)")
                return
            }

            val json = gson.toJson(data)
            MqttManager.publish(topic, json)

            // 전송 카운트 증가
            MonitoringDataStore.updateTxCount(context)

            // 송신 로그 출력
            val bodyStatus = if (data.deviceStatus.bodyOff) "OFF" else "ON"
            val dataInfo = if (data.beacon != null) {
                "MQTT TX → Topic: $topic | DeviceID: ${data.deviceId} | HR: ${data.heartRate?.bpm ?: "N/A"}bpm | GPS: (${data.location.latitude}, ${data.location.longitude}) | Beacon: ${data.beacon.beaconId}(${data.beacon.beaconRssi}dBm) | Battery: ${data.deviceStatus.batteryLevel}% | Body: $bodyStatus"
            } else {
                "MQTT TX → Topic: $topic | DeviceID: ${data.deviceId} | HR: ${data.heartRate?.bpm ?: "N/A"}bpm | GPS: (${data.location.latitude}, ${data.location.longitude}) | Battery: ${data.deviceStatus.batteryLevel}% | Body: $bodyStatus"
            }
            Log.i(TAG, dataInfo)

        } catch (e: Exception) {
            Log.e(TAG, "Failed to send data via MQTT", e)
            callback.onMqttError("MQTT transmission failed: ${e.message}")
        }
    }

    /**
     * MQTT 연결 해제
     */
    fun disconnect() {
        try {
            MqttManager.disconnect(scope)
            Log.d(TAG, "MQTT disconnected")
            callback.onMqttDisconnected()
        } catch (e: Exception) {
            Log.e(TAG, "Error disconnecting MQTT", e)
        }
    }
}
