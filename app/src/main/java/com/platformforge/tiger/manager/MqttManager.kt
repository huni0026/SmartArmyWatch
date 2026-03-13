package com.platformforge.tiger.manager

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.platformforge.tiger.network.client.MqttNetworkClient
import com.platformforge.tiger.utils.MqttConstants
import com.platformforge.tiger.utils.MqttCryptoUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.eclipse.paho.client.mqttv3.MqttMessage

private val Context.mqttDataStore by preferencesDataStore("mqtt_prefs")

/**
 * MQTT 연결, 설정, 토픽 관리를 담당하는 싱글톤
 * - StateFlow를 통한 반응형 상태 관리
 * - DataStore를 통한 영구 저장
 */
object MqttManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var mqttClient: MqttNetworkClient
    private var isInitialized = false
    private lateinit var appContext: Context

    // DataStore Keys
    private val MQTT_BROKER_URL_KEY = stringPreferencesKey("mqtt_broker_url")
    private val MQTT_INTERVAL_KEY = intPreferencesKey("mqtt_interval")

    // MQTT 설정
    private val _mqttBrokerUrl = MutableStateFlow(MqttConstants.Server.MQTT_BROKER_URL)
    val mqttBrokerUrl: StateFlow<String> = _mqttBrokerUrl.asStateFlow()

    private val _mqttEnabled = MutableStateFlow(false)
    val mqttEnabled: StateFlow<Boolean> = _mqttEnabled.asStateFlow()

    // 전송 주기 (초)
    private val _interval = MutableStateFlow(5)
    val interval: StateFlow<Int> = _interval.asStateFlow()

    // 상태 메시지
    private val _statusMessage = MutableStateFlow("Disconnected")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    /**
     * MqttManager 초기화 - Application.onCreate()에서 호출
     */
    fun initialize(context: Context) {
        appContext = context.applicationContext
        scope.launch {
            loadMqttSettings()
        }
    }

    /**
     * 한 번만 초기화—여기서 Client ID, 브로커 URL, 토픽, 콜백 등을 설정
     */
    fun init(
        context: Context,
        brokerUrl: String,
        clientId: String,
        subscribeTopics: List<String>,
        onMessageReceived: (String, String) -> Unit,
        onConnectionStatusChanged: (String) -> Unit,
        onConnected: () -> Unit
    ) {
        if (isInitialized) return

        mqttClient = MqttNetworkClient(
            appContext               = context.applicationContext,
            brokerUrl                = brokerUrl,
            clientId                 = clientId,
            subscribeTopics          = subscribeTopics,
            onMessageReceived        = onMessageReceived,
            onConnectionStatusChanged= onConnectionStatusChanged,
            onConnected              = onConnected
        )
        isInitialized = true
    }

    /** 백그라운드(코루틴)에서 연결 */
    fun connect(scope: CoroutineScope) {
        scope.launch {
            try {
                mqttClient.connect()
                Log.d("MqttManager", "Connected")
            } catch (e: Exception) {
                Log.e("MqttManager", "Connect failed", e)
            }
        }
    }

    fun reconnect(scope: CoroutineScope) {
        scope.launch {
            try {
                if (mqttClient.isConnected()) {
                    Log.d("MqttManager", "Reconnecting: disconnecting first")
                    mqttClient.disconnect()
                }
            } catch (e: Exception) {
                Log.w("MqttManager", "Error during disconnect in reconnect()", e)
            }
            try {
                mqttClient.connect()
                Log.d("MqttManager", "Reconnected successfully")
            } catch (e: Exception) {
                Log.e("MqttManager", "Reconnect failed", e)
            }
        }
    }

    /** 발행 API (자동 암호화 적용) */
    suspend fun publish(topic: String, message: String) {
        if (!isInitialized) {
            Log.w("MqttManager", "Cannot publish: MqttManager not initialized yet")
            return
        }

        if (!::mqttClient.isInitialized) {
            Log.w("MqttManager", "Cannot publish: mqttClient not initialized yet")
            return
        }

        try {
            // 암호화 적용
            val encryptedMessage = if (MqttCryptoUtil.isReady()) {
                MqttCryptoUtil.KCMVPencrypt(message)
            } else {
                Log.w("MqttManager", "MqttCryptoUtil not ready, sending plain text")
                message
            }
            val payload = encryptedMessage.toByteArray()
            mqttClient.publish(topic, MqttMessage(payload))
            Log.d("MqttManager", "Published encrypted message to topic: $topic")
        } catch (e: Exception) {
            Log.e("MqttManager", "Failed to publish message to topic: $topic", e)
        }
    }

    /** 연결 해제 */
    fun disconnect(scope: CoroutineScope) {
        scope.launch {
            mqttClient.disconnect()
        }
    }

    fun addSubscribes(topics: List<String>) {
        mqttClient.addTopics(topics)
    }

    fun unsubscribe(topics: List<String>) {
        mqttClient.unsubscribe(topics)
    }

    /**
     * MQTT 클라이언트가 초기화되어 사용 가능한 상태인지 확인
     * @return true if ready to publish/subscribe, false otherwise
     */
    fun isReady(): Boolean {
        val ready = isInitialized && ::mqttClient.isInitialized
        if (!ready) {
            Log.d("MqttManager", "MqttManager is not ready yet (initialized: $isInitialized, client: ${::mqttClient.isInitialized})")
        }
        return ready
    }

    // ============ MQTT Settings Management ============

    fun setMqttBrokerUrl(url: String) {
        _mqttBrokerUrl.value = url
        scope.launch {
            saveMqttBrokerUrl(url)
        }
    }

    private suspend fun saveMqttBrokerUrl(url: String) {
        appContext.mqttDataStore.edit { prefs ->
            prefs[MQTT_BROKER_URL_KEY] = url
        }
    }

    private suspend fun loadMqttSettings() {
        val brokerUrl = appContext.mqttDataStore.data.map { prefs ->
            prefs[MQTT_BROKER_URL_KEY] ?: MqttConstants.Server.MQTT_BROKER_URL
        }.first()
        _mqttBrokerUrl.value = brokerUrl

        val interval = appContext.mqttDataStore.data.map { prefs ->
            prefs[MQTT_INTERVAL_KEY] ?: 5
        }.first()
        _interval.value = interval
    }

    fun setMqttEnabled(enabled: Boolean) {
        _mqttEnabled.value = enabled
    }

    fun setInterval(seconds: Int) {
        _interval.value = seconds
        scope.launch {
            appContext.mqttDataStore.edit { prefs ->
                prefs[MQTT_INTERVAL_KEY] = seconds
            }
        }
    }

    fun setStatusMessage(message: String) {
        _statusMessage.value = message
    }

    // ============ MQTT Topic Builder ============

    /**
     * MQTT 데이터 전송용 토픽 생성
     * 형식: smartarmy/data/{훈련기수}/{연대}/{중대-번호}/{watchId}
     * 예시: smartarmy/data/M25-08/25/1-124/SW001234
     *
     * @return 완전한 MQTT 토픽 경로, 사용자 정보가 없으면 null 반환
     */
    fun buildMqttDataTopic(): String? {
        val authState = AuthManager.authState.value

        // 디버그: AuthState의 모든 관련 필드 로깅
        Log.d("MqttManager", "Building MQTT topic - AuthState values:")
        Log.d("MqttManager", "  gisu: ${authState.gisu}")
        Log.d("MqttManager", "  eduRgmn: ${authState.eduRgmn}")
        Log.d("MqttManager", "  eduCmpn: ${authState.eduCmpn}")
        Log.d("MqttManager", "  hunNo: ${authState.hunNo}")
        Log.d("MqttManager", "  watchId: ${authState.watchId}")

        // AuthManager에서 필요한 정보 가져오기
        val gisu = authState.gisu ?: return null.also {
            Log.w("MqttManager", "Cannot build topic: gisu is null")
        }
        val regiment = authState.eduRgmn
        val company = authState.eduCmpn
        val hunNo = authState.hunNo ?: return null.also {
            Log.w("MqttManager", "Cannot build topic: hunNo is null")
        }
        val watchId = authState.watchId ?: return null.also {
            Log.w("MqttManager", "Cannot build topic: watchId is null")
        }

        val topic = MqttConstants.buildDataTopic(
            gisu = gisu,
            regiment = regiment,
            hunNo = hunNo,
            watchId = watchId
        )

        Log.d("MqttManager", "Built MQTT topic: $topic")
        return topic
    }
}