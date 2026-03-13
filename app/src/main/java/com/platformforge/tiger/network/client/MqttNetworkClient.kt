package com.platformforge.tiger.network.client

import android.util.Log
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import com.platformforge.tiger.presentation.model.DeviceData
import com.platformforge.tiger.utils.MqttCryptoUtil
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.launch
import org.eclipse.paho.client.mqttv3.MqttClient
import java.util.concurrent.atomic.AtomicBoolean


class MqttNetworkClient(private val appContext: Context,
                        private val brokerUrl: String,
                        private val clientId: String,
                        private val subscribeTopics: List<String>,
                        private val onMessageReceived: ((topic: String, message: String) -> Unit)? = null,
                        private val onConnectionStatusChanged: ((status: String) -> Unit)? = null,
                        private val onConnected: (() -> Unit)? = null
) {
    companion object {
        private const val TAG = "MqttNetworkClient"
        private const val MAX_RETRY_COUNT = 3
        private const val RETRY_DELAY_MS = 2000L
        private const val CONNECTION_TIMEOUT = 30
        private const val KEEP_ALIVE_INTERVAL = 60
    }



    // Compose 에서 바로 observe 가능한 상태
    val connectionStatus: MutableState<String> = mutableStateOf("Disconnected")
    val lastMessage:    MutableState<String> = mutableStateOf("")

    private val isConnecting = AtomicBoolean(false)
    private val isManualDisconnect = AtomicBoolean(false)
    private var retryCount = 0

    // 메인 스레드 핸들러를 멤버 변수로 선언하여 재사용
    private val mainHandler = Handler(Looper.getMainLooper())

    private val mqttClient by lazy {
        MqttClient(brokerUrl, clientId, MemoryPersistence()).apply {
            setCallback(object : MqttCallbackExtended {
                override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                    Log.d(TAG, "Connected (reconnect=$reconnect) to $serverURI")
                    isConnecting.set(false)
                    retryCount = 0
                    resubscribeAll()
                    val status = "Connected"
                    updateStatus(status)
                    onConnectionStatusChanged?.invoke(status)
                    onConnected?.invoke()
                }

                override fun connectionLost(cause: Throwable?) {
                    Log.e(TAG, "Connection lost", cause)
                    isConnecting.set(false)

                    // 수동 연결 해제가 아닌 경우에만 재연결 시도
                    if (!isManualDisconnect.get()) {
                        val status = "Connection Lost - Retrying..."
                        updateStatus(status)
                        onConnectionStatusChanged?.invoke(status)
                        attemptReconnect()
                    } else {
                        val status = "Disconnected"
                        updateStatus(status)
                        onConnectionStatusChanged?.invoke(status)
                    }
                }

                override fun messageArrived(topic: String?, message: MqttMessage?) {
                    try {
                        val payload = message?.toString().orEmpty()
                        val topicStr = topic.orEmpty()

                        // 복호화 적용 (ENC: prefix가 없으면 평문 그대로 반환)
                        val decryptedPayload = if (MqttCryptoUtil.isReady()) {
                            MqttCryptoUtil.KCMVPdecrypt(payload)
                        } else {
                            Log.w(TAG, "MqttCryptoUtil not ready, using raw payload")
                            payload
                        }

                        Log.d(TAG, "Message arrived: $decryptedPayload on $topic")
                        updateLastMessage("$topic → $decryptedPayload")

                        // 외부 콜백으로 복호화된 메시지 전달
                        onMessageReceived?.invoke(topicStr, decryptedPayload)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error processing message", e)
                    }
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) {
                    Log.d(TAG, "Delivery complete")
                }
            })
        }
    }

    /** 리소스 정리 */
    fun cleanup() {
        try {
            isManualDisconnect.set(true)
            if (mqttClient.isConnected) {
                mqttClient.disconnect()
            }
            mqttClient.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error during cleanup", e)
        }
    }

    /** 연결 해제 */
    suspend fun disconnect() = withContext(Dispatchers.IO) {
        try {
            isManualDisconnect.set(true)
            retryCount = MAX_RETRY_COUNT // 재연결 방지

            if (mqttClient.isConnected) {
                mqttClient.disconnect()
                Log.d(TAG, "Disconnected")
            }

            updateStatus("Disconnected")
            onConnectionStatusChanged?.invoke("Disconnected")
        } catch (e: Exception) {
            Log.e(TAG, "Error during disconnect", e)
        } finally {
            isConnecting.set(false)
        }
    }

    suspend fun connect() = withContext(Dispatchers.IO) {
        if (mqttClient.isConnected) {
            Log.d(TAG, "Already connected")
            return@withContext
        }

        if (isConnecting.get()) {
            Log.d(TAG, "Connection already in progress")
            return@withContext
        }

        isConnecting.set(true)
        isManualDisconnect.set(false)
        updateStatus("Connecting...")

        // Wear OS에 최적화된 연결 옵션
        val opts = MqttConnectOptions().apply {
            isCleanSession = true
            connectionTimeout = CONNECTION_TIMEOUT
            keepAliveInterval = KEEP_ALIVE_INTERVAL
            isAutomaticReconnect = true

            // Wear OS의 배터리 최적화를 위한 설정
            maxInflight = 10

            // 네트워크 불안정을 고려한 설정
            mqttVersion = MqttConnectOptions.MQTT_VERSION_3_1_1
        }

        try {
            mqttClient.connect()
        } catch (e: Exception) {
            Log.e(TAG, "Exception during connect", e)
            isConnecting.set(false)
            val status = "Connect Error"
            updateStatus(status)
            onConnectionStatusChanged?.invoke(status)
        }
    }

    fun isConnected(): Boolean {
        return mqttClient.isConnected
    }

    /** 재연결 시도 로직 */
    private fun attemptReconnect() {
        if (isManualDisconnect.get() || retryCount >= MAX_RETRY_COUNT) {
            if (retryCount >= MAX_RETRY_COUNT) {
                updateStatus("Max retries reached")
                Log.w(TAG, "Max retry count reached")
            }
            return
        }

        retryCount++
        Log.d(TAG, "Attempting reconnect $retryCount/$MAX_RETRY_COUNT")

        // 백그라운드에서 지연 후 재연결 시도
        mainHandler.postDelayed({
            if (!isManualDisconnect.get() && !mqttClient.isConnected) {
                Log.d(TAG, "Executing reconnect attempt $retryCount")
                kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                    connect()
                }
            }
        }, RETRY_DELAY_MS * retryCount) // 지수 백오프
    }

    /** 재구독 로직 */
    private fun resubscribeAll() {
        subscribeTopics.forEach { topic ->
            try {
                Log.d("SendService", "topic: ${topic}")
                mqttClient.subscribe(topic, 1)
            } catch (e: Exception) {
                Log.e(TAG, "🚨 Exception during subscribing to \"$topic\"", e)
            }
        }
    }

    fun addTopics(topics: List<String>) {
        topics.forEach { topic ->
            try {
                Log.d("SendService", "topic: ${topic}")
                mqttClient.subscribe(topic, 1)
            } catch (e: Exception) {
                Log.e(TAG, "🚨 Exception during subscribing to \"$topic\"", e)
            }
        }
    }

    /** Compose 상태 업데이트 (메인 스레드) */
    private fun updateStatus(text: String) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            connectionStatus.value = text
        } else {
            mainHandler.post { connectionStatus.value = text }
        }
    }

    private fun updateLastMessage(text: String) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            lastMessage.value = text
        } else {
            mainHandler.post { lastMessage.value = text }
        }
    }

    /** 메시지 발행 */
    suspend fun publish(topic: String, message: MqttMessage, qos: Int = 1) = withContext(Dispatchers.IO) {
        try {
            if (!mqttClient.isConnected) {
                Log.w(TAG, "Cannot publish - not connected")
                return@withContext false
            }

            val mqttMessage = message.apply {
                this.qos = qos
                isRetained = false
            }

            mqttClient.publish(topic, mqttMessage)
            Log.d(TAG, "Published message to $topic")
            return@withContext true
        } catch (e: Exception) {
            Log.e(TAG, "Error publishing message", e)
            return@withContext false
        }
    }

    fun unsubscribe(topics: List<String>) {
        topics.forEach { topic ->
            try {
                mqttClient.unsubscribe(topic)
            } catch (e: Exception) {
                Log.e(TAG, "🚨 Exception during unsubscribing to \"$topic\"", e)
            }
        }
    }

    suspend fun sendData(
        deviceData: DeviceData,
        topic: String
    ) : Boolean = withContext(Dispatchers.IO){
        try {
            // 1) JSON 으로 직렬화
            val json = Gson().toJson(deviceData)

            // 2) MqttMessage 생성
            val mqttMsg = MqttMessage(json.toByteArray()).apply {
                qos = 1
                isRetained = false
            }

            // 3) 연결 여부 확인 후 발행
            val client = mqttClient
            if (client?.isConnected != true) {
                Log.w(TAG, "Not connected to MQTT broker — skipping send")
                return@withContext false
            }
            client.publish(topic, mqttMsg)
            Log.i(TAG, "sendDataByMqtt: published to '$topic'")

            return@withContext true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send data by MQTT", e)
            // 필요시 재시도 로직 추가 가능
        }

        return@withContext false
    }
}