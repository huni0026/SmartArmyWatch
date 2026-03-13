package com.platformforge.tiger.service.monitoring

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.ActivityCompat
import com.platformforge.tiger.utils.LogTags

/**
 * 심박수 모니터링 클래스
 *
 * 배터리 레벨에 따라 간헐적으로 심박수를 측정하여 배터리 절약
 * - HIGH (>50%): 30초마다 10초 샘플링
 * - MEDIUM (30-50%): 60초마다 10초 샘플링
 * - LOW (15-30%): 120초마다 10초 샘플링
 * - CRITICAL (<15%): 180초마다 5초 샘플링
 */
class HeartRateMonitor(
    private val context: Context,
    private val callback: HeartRateMonitorCallback
) : SensorEventListener {

    companion object {
        private const val TAG = LogTags.MONITORING_SERVICE

        // 심박수 0일 때 fallback 사용 횟수
        private const val MAX_ZERO_FALLBACK_COUNT = 2

        // 배터리 레벨 임계값
        private const val BATTERY_HIGH = 50
        private const val BATTERY_MEDIUM = 30
        private const val BATTERY_LOW = 15

        // 샘플링 타임아웃 (유효한 심박수를 못 얻을 경우 최대 대기 시간)
        private const val SAMPLING_TIMEOUT_MS = 30_000L  // 30초

        // 간헐적 측정 Intent Actions
        private const val ACTION_START_SAMPLING = "com.platformforge.tiger.HEART_RATE_START_SAMPLING"
        private const val ACTION_STOP_SAMPLING = "com.platformforge.tiger.HEART_RATE_STOP_SAMPLING"

        // PendingIntent Request Codes
        private const val REQUEST_CODE_START = 5001
        private const val REQUEST_CODE_STOP = 5002
    }

    /**
     * 심박수 모니터 콜백 인터페이스
     */
    interface HeartRateMonitorCallback {
        /**
         * 심박수 변경 시 호출
         * @param heartRate 현재 심박수 (bpm)
         * @param isValid 유효한 값인지 (0보다 큰 값)
         */
        fun onHeartRateChanged(heartRate: Int, isValid: Boolean)

        /**
         * 센서 정확도 변경 시 호출
         * @param accuracy 센서 정확도 (SensorManager.SENSOR_STATUS_*)
         */
        fun onAccuracyChanged(accuracy: Int)

        /**
         * 센서 에러 발생 시 호출
         * @param error 에러 메시지
         */
        fun onHeartRateError(error: String)
    }

    // 센서 관련
    private val sensorManager: SensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private var heartRateSensor: Sensor? = null
    private var offBodySensor: Sensor? = null  // 착용 감지 센서
    private var isMonitoring: Boolean = false
    private var isSensorActive: Boolean = false  // 실제 센서 리스닝 여부
    private var isOffBodyListening: Boolean = false  // Off-body 센서 리스닝 여부

    // 심박수 데이터
    private var lastHeartRate: Int = 0
    private var lastHeartRateTimestamp: Long = 0
    private var lastValidHeartRate: Int = 0  // 마지막 유효한 심박수 (0보다 큰 값)
    private var zeroHeartRateTransmitCount: Int = 0  // 심박수 0일 때 전송 횟수 카운트
    private var lastLoggedHeartRate: Int = -1  // 마지막 로그 출력된 심박수 (중복 로그 방지)

    // 착용 상태
    private var isOnBody: Boolean = true  // 착용 중 여부 (기본값: 착용 중)

    // 배터리 기반 간헐적 측정
    private var currentBatteryLevel: Int = 100
    private val alarmManager: AlarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private var startSamplingReceiver: BroadcastReceiver? = null
    private var stopSamplingReceiver: BroadcastReceiver? = null

    init {
        heartRateSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE)
        offBodySensor = sensorManager.getDefaultSensor(Sensor.TYPE_LOW_LATENCY_OFFBODY_DETECT)

        if (heartRateSensor == null) {
            Log.w(TAG, "❌ Heart rate sensor not available on this device")
        } else {
            Log.d(TAG, "✅ Heart rate sensor found: ${heartRateSensor?.name}")
        }

        if (offBodySensor == null) {
            Log.w(TAG, "⚠️ Off-body sensor not available, assuming always on-body")
        } else {
            Log.d(TAG, "✅ Off-body sensor found: ${offBodySensor?.name}")
        }
    }

    /**
     * 심박수 센서 사용 가능 여부
     */
    fun isSensorAvailable(): Boolean = heartRateSensor != null

    /**
     * 심박수 모니터링 시작 (간헐적 측정)
     */
    fun start(): Boolean {
        if (isMonitoring) {
            Log.w(TAG, "HeartRateMonitor already started")
            return true
        }

        if (heartRateSensor == null) {
            val error = "Heart rate sensor not available"
            Log.e(TAG, "❌ $error")
            callback.onHeartRateError(error)
            return false
        }

        // 권한 확인
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.BODY_SENSORS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            val error = "Body sensors permission not granted"
            Log.e(TAG, "❌ $error")
            callback.onHeartRateError(error)
            return false
        }

        isMonitoring = true
        registerReceivers()

        // Off-body 센서 시작 (착용 감지용, 항상 켜져 있음)
        startOffBodyDetection()

        // 즉시 첫 번째 샘플링 시작 (알람 대기 없이)
        startSensorSampling()

        Log.d(TAG, "✅ HeartRateMonitor started (battery-based intermittent sampling)")
        return true
    }

    /**
     * Off-body 센서 시작 (착용 감지)
     */
    private fun startOffBodyDetection() {
        if (offBodySensor == null) {
            Log.w(TAG, "⚠️ Off-body sensor not available, skipping")
            return
        }

        if (isOffBodyListening) {
            Log.w(TAG, "Off-body sensor already listening")
            return
        }

        val registered = sensorManager.registerListener(
            offBodyListener,
            offBodySensor,
            SensorManager.SENSOR_DELAY_NORMAL
        )

        if (registered) {
            isOffBodyListening = true
            Log.d(TAG, "✅ Off-body sensor started")
        } else {
            Log.e(TAG, "❌ Failed to register off-body sensor")
        }
    }

    /**
     * Off-body 센서 중지
     */
    private fun stopOffBodyDetection() {
        if (!isOffBodyListening) {
            return
        }

        sensorManager.unregisterListener(offBodyListener)
        isOffBodyListening = false
        Log.d(TAG, "✅ Off-body sensor stopped")
    }

    /**
     * Off-body 센서 리스너
     */
    private var isFirstOffBodyEvent = true  // 첫 번째 이벤트 여부

    private val offBodyListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type == Sensor.TYPE_LOW_LATENCY_OFFBODY_DETECT) {
                val wasOnBody = isOnBody
                val rawValue = event.values[0]
                isOnBody = rawValue == 1.0f

                Log.d(TAG, "⌚ Off-body sensor event: rawValue=$rawValue, isOnBody=$isOnBody")

                // 첫 번째 이벤트이거나 상태가 변경된 경우
                if (isFirstOffBodyEvent || wasOnBody != isOnBody) {
                    isFirstOffBodyEvent = false

                    if (isOnBody) {
                        Log.d(TAG, "⌚ Watch is ON BODY")
                    } else {
                        Log.d(TAG, "⌚ Watch is OFF BODY")
                        // 미착용: 심박수를 0으로 설정
                        lastHeartRate = 0
                        lastLoggedHeartRate = -1
                        callback.onHeartRateChanged(0, false)
                    }
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
            Log.d(TAG, "⌚ Off-body sensor accuracy changed: $accuracy")
        }
    }

    /**
     * BroadcastReceiver 등록
     */
    private fun registerReceivers() {
        // Start Sampling Receiver
        startSamplingReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                Log.d(TAG, "🔔 Start sampling alarm triggered")
                startSensorSampling()
            }
        }
        context.registerReceiver(
            startSamplingReceiver,
            IntentFilter(ACTION_START_SAMPLING),
            Context.RECEIVER_NOT_EXPORTED
        )

        // Stop Sampling Receiver
        stopSamplingReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                Log.d(TAG, "🔔 Stop sampling alarm triggered")
                stopSensorSampling()
                Log.d(TAG, "🔔 Scheduling next sampling...")
                scheduleNextSampling()  // 다음 샘플링 예약
            }
        }
        context.registerReceiver(
            stopSamplingReceiver,
            IntentFilter(ACTION_STOP_SAMPLING),
            Context.RECEIVER_NOT_EXPORTED
        )

        Log.d(TAG, "✅ Sampling receivers registered")
    }

    /**
     * 센서 샘플링 시작
     */
    private fun startSensorSampling() {
        Log.d(TAG, "🔄 startSensorSampling() called, isSensorActive=$isSensorActive, heartRateSensor=${heartRateSensor?.name}")

        if (isSensorActive) {
            Log.w(TAG, "Sensor already active")
            return
        }

        if (heartRateSensor == null) {
            Log.e(TAG, "❌ Cannot start sampling: heartRateSensor is null")
            return
        }

        // 미착용 시 심박수 측정 스킵, 다음 주기로 예약만 함
        if (!isOnBody) {
            Log.d(TAG, "⌚ Watch is off body, skipping heart rate sampling")
            scheduleNextSampling()
            return
        }

        try {
            val registered = sensorManager.registerListener(
                this,
                heartRateSensor,
                SensorManager.SENSOR_DELAY_NORMAL
            )

            Log.d(TAG, "🔄 sensorManager.registerListener returned: $registered")

            if (registered) {
                isSensorActive = true
                val timeout = getSamplingTimeout()
                Log.d(TAG, "✅ Heart rate sensor started (timeout: ${timeout}ms, will stop early when valid HR obtained)")

                // 타임아웃 예약 (유효한 심박수를 못 얻을 경우 대비)
                scheduleSamplingStop(timeout)
            } else {
                Log.e(TAG, "❌ Failed to register heart rate sensor")
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error starting sensor sampling", e)
        }
    }

    /**
     * 센서 샘플링 중지
     */
    private fun stopSensorSampling() {
        if (!isSensorActive) {
            return
        }

        try {
            sensorManager.unregisterListener(this)
            isSensorActive = false
            Log.d(TAG, "✅ Heart rate sensor stopped (called from stopSensorSampling)")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error stopping sensor sampling", e)
        }
    }

    /**
     * 다음 샘플링 시작 예약
     */
    private fun scheduleNextSampling() {
        val interval = getSamplingInterval(currentBatteryLevel)
        val triggerTime = SystemClock.elapsedRealtime() + interval

        val intent = Intent(ACTION_START_SAMPLING).apply {
            setPackage(context.packageName)  // 명시적 브로드캐스트
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_START,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            triggerTime,
            pendingIntent
        )

        val batteryLevel = getBatteryLevelDescription(currentBatteryLevel)
        Log.d(TAG, "⏰ Next sampling scheduled in ${interval}ms (battery: $batteryLevel)")
    }

    /**
     * 샘플링 종료 예약
     */
    private fun scheduleSamplingStop(durationMs: Long) {
        val triggerTime = SystemClock.elapsedRealtime() + durationMs

        val intent = Intent(ACTION_STOP_SAMPLING).apply {
            setPackage(context.packageName)  // 명시적 브로드캐스트
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_STOP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            triggerTime,
            pendingIntent
        )

        Log.d(TAG, "⏰ Sampling timeout scheduled in ${durationMs}ms")
    }

    /**
     * 샘플링 타임아웃 알람 취소 (유효한 심박수를 얻었을 때)
     */
    private fun cancelStopSamplingAlarm() {
        try {
            val intent = Intent(ACTION_STOP_SAMPLING).apply {
                setPackage(context.packageName)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_STOP,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
            Log.d(TAG, "⏰ Sampling timeout alarm cancelled")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error cancelling stop sampling alarm", e)
        }
    }

    /**
     * 배터리 레벨에 따른 샘플링 주기 반환 (밀리초)
     */
    private fun getSamplingInterval(battery: Int): Long {
        return when {
            battery > BATTERY_HIGH -> 30_000L      // 30초
            battery > BATTERY_MEDIUM -> 60_000L    // 60초
            battery > BATTERY_LOW -> 120_000L      // 120초
            else -> 180_000L                        // 180초
        }
    }

    /**
     * 샘플링 타임아웃 반환 (밀리초)
     * 유효한 심박수를 얻으면 즉시 중지하고, 못 얻으면 타임아웃까지 대기
     */
    private fun getSamplingTimeout(): Long {
        return SAMPLING_TIMEOUT_MS  // 30초 타임아웃
    }

    /**
     * 배터리 레벨 설명 반환
     */
    private fun getBatteryLevelDescription(battery: Int): String {
        return when {
            battery > BATTERY_HIGH -> "HIGH ($battery%)"
            battery > BATTERY_MEDIUM -> "MEDIUM ($battery%)"
            battery > BATTERY_LOW -> "LOW ($battery%)"
            else -> "CRITICAL ($battery%)"
        }
    }

    /**
     * 심박수 모니터링 중지
     */
    fun stop() {
        if (!isMonitoring) {
            Log.w(TAG, "HeartRateMonitor already stopped")
            return
        }

        // 센서 중지
        stopSensorSampling()

        // Off-body 센서 중지
        stopOffBodyDetection()

        // 알람 취소
        cancelScheduledAlarms()

        // Receiver 해제
        unregisterReceivers()

        isMonitoring = false
        Log.d(TAG, "✅ HeartRateMonitor stopped")
    }

    /**
     * 예약된 알람 취소
     */
    private fun cancelScheduledAlarms() {
        try {
            // Start Sampling 알람 취소
            val startIntent = Intent(ACTION_START_SAMPLING)
            val startPendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_START,
                startIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(startPendingIntent)

            // Stop Sampling 알람 취소
            val stopIntent = Intent(ACTION_STOP_SAMPLING)
            val stopPendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_STOP,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(stopPendingIntent)

            Log.d(TAG, "✅ Scheduled alarms cancelled")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error cancelling alarms", e)
        }
    }

    /**
     * BroadcastReceiver 해제
     */
    private fun unregisterReceivers() {
        try {
            startSamplingReceiver?.let {
                context.unregisterReceiver(it)
                startSamplingReceiver = null
            }
            stopSamplingReceiver?.let {
                context.unregisterReceiver(it)
                stopSamplingReceiver = null
            }
            Log.d(TAG, "✅ Sampling receivers unregistered")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error unregistering receivers", e)
        }
    }

    /**
     * 배터리 레벨 업데이트
     * BatteryMonitor에서 호출하여 샘플링 주기 조정
     */
    fun updateBatteryLevel(batteryLevel: Int) {
        val oldLevel = getBatteryLevelDescription(currentBatteryLevel)
        val newLevel = getBatteryLevelDescription(batteryLevel)

        currentBatteryLevel = batteryLevel

        if (oldLevel != newLevel) {
            Log.d(TAG, "📊 Battery level changed: $oldLevel → $newLevel")
            // 배터리 레벨이 변경되면 다음 샘플링 시 새로운 주기 적용
        }
    }

    /**
     * 현재 심박수 반환 (착용 상태 기반)
     *
     * - 착용 중: 마지막 유효 심박수 반환 (0보다 큰 값이 있으면)
     * - 미착용: 0 반환
     *
     * @return 전송할 심박수 값
     */
    fun getCurrentHeartRate(): Int {
        return if (!isOnBody) {
            // 미착용: 0 반환
            Log.d(TAG, "Heart rate: OFF BODY, returning 0")
            0
        } else if (lastValidHeartRate > 0) {
            // 착용 중이고 유효한 심박수가 있으면 반환
            lastValidHeartRate
        } else {
            // 착용 중이지만 아직 유효한 심박수가 없음
            Log.d(TAG, "Heart rate: ON BODY but no valid HR yet, returning 0")
            0
        }
    }

    /**
     * 심박수 0일 때 전송 카운트 증가 (deprecated - 착용 상태 기반으로 변경됨)
     * 호환성을 위해 유지하지만 아무 동작도 하지 않음
     */
    @Deprecated("착용 상태 기반 로직으로 변경되어 더 이상 사용되지 않음")
    fun incrementZeroTransmitCount() {
        // 착용 상태 기반으로 변경되어 더 이상 필요 없음
    }

    /**
     * 마지막 심박수 반환 (fallback 없음, 실제 측정값)
     */
    fun getRawHeartRate(): Int = lastHeartRate

    /**
     * 마지막 유효 심박수 반환 (0보다 큰 값)
     */
    fun getLastValidHeartRate(): Int = lastValidHeartRate

    /**
     * 마지막 심박수 측정 타임스탬프 반환
     */
    fun getLastUpdateTimestamp(): Long = lastHeartRateTimestamp

    /**
     * 모니터링 중인지 여부 반환
     */
    fun isMonitoringActive(): Boolean = isMonitoring

    /**
     * 현재 착용 상태 반환
     * @return true: 착용 중, false: 미착용 (off body)
     */
    fun isOnBody(): Boolean = isOnBody

    // ==================== SensorEventListener 구현 ====================

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_HEART_RATE) {
            val heartRate = event.values[0].toInt()
            val timestamp = System.currentTimeMillis()

            // 0 값도 처리하여 시계를 벗은 상태 반영
            lastHeartRate = heartRate
            lastHeartRateTimestamp = timestamp

            // 유효한 심박수(0보다 큰 값)를 받으면 저장하고 카운터 리셋
            if (heartRate > 0) {
                lastValidHeartRate = heartRate
                zeroHeartRateTransmitCount = 0

                // 유효한 심박수를 얻었으므로 즉시 센서 중지 및 다음 샘플링 예약
                Log.d(TAG, "✅ Valid heart rate obtained: ${heartRate}bpm, stopping sensor early")
                cancelStopSamplingAlarm()  // 타임아웃 알람 취소
                stopSensorSampling()
                scheduleNextSampling()
            }

            // 콜백 호출
            callback.onHeartRateChanged(heartRate, heartRate > 0)

            // 로깅: 값이 변경될 때만 출력 (중복 로그 방지)
            if (heartRate != lastLoggedHeartRate) {
                lastLoggedHeartRate = heartRate
                if (heartRate == 0) {
                    Log.d(TAG, "Heart rate sensor returned 0 (sensor reading, not necessarily off wrist)")
                } else {
                    Log.d(TAG, "Heart rate updated: ${heartRate}bpm")
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        if (sensor.type == Sensor.TYPE_HEART_RATE) {
            Log.d(TAG, "Heart rate sensor accuracy changed: $accuracy")
            callback.onAccuracyChanged(accuracy)
        }
    }
}
