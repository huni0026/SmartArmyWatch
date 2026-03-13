package com.platformforge.tiger.service.monitoring

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.platformforge.tiger.data.model.push.ConfigMessage
import com.platformforge.tiger.utils.LogTags

/**
 * CONFIG 메시지 처리 모니터
 *
 * BLE_TRIGGER, RUNNING_TEST 등 설정 메시지 처리
 */
class ConfigMonitor(
    private val callback: ConfigMonitorCallback
) {
    companion object {
        private const val TAG = LogTags.MONITORING_SERVICE

        // 기본 임시 광고 시간
        private const val DEFAULT_TEMPORARY_ADVERTISE_SECONDS = 30
    }

    /**
     * Config 모니터 콜백 인터페이스
     */
    interface ConfigMonitorCallback {
        /**
         * 광고 시작 요청 시 호출
         * @param durationSeconds 광고 지속 시간 (초)
         */
        fun onStartAdvertising(durationSeconds: Int)

        /**
         * 광고 중지 요청 시 호출
         */
        fun onStopAdvertising()

        // BATTERY_CONFIG 관련 콜백
        /**
         * 비콘 스캔 모드 변경 시 호출
         * @param mode "LOW_POWER" 또는 "BALANCED"
         */
        fun onUpdateBeaconScanMode(mode: String)

        /**
         * 비콘 스캔 Report Delay 변경 시 호출
         * @param delayMs 배칭 지연 시간 (ms)
         */
        fun onUpdateBeaconReportDelay(delayMs: Long)

        /**
         * 비콘 체크 주기 변경 시 호출
         * @param idleMs 비콘 미감지 시 체크 주기 (null이면 변경 안함)
         * @param activeMs 비콘 감지 시 체크 주기 (null이면 변경 안함)
         */
        fun onUpdateBeaconCheckIntervals(idleMs: Long?, activeMs: Long?)
    }

    private val gson = Gson()

    // RUNNING_TEST 관련
    private var runningTestHandler = Handler(Looper.getMainLooper())
    private var runningTestRunnable: Runnable? = null
    private var runningTestScheduledTime: Long? = null
    private var runningTestDelaySeconds: Int = 0

    /**
     * CONFIG 메시지 처리
     */
    fun processConfigMessage(payload: JsonObject) {
        try {
            val message = gson.fromJson(payload, ConfigMessage::class.java)
            handleConfigMessage(message)
        } catch (e: Exception) {
            Log.e(TAG, "Error processing CONFIG message", e)
        }
    }

    /**
     * CONFIG 메시지 처리 - 확장 가능한 설정 변경
     */
    private fun handleConfigMessage(message: ConfigMessage) {
        val configType = message.data.get("configType")?.asString
        Log.d(TAG, "📡 CONFIG message received: configType=$configType")

        when (configType) {
            "RUNNING_TEST_1", "RUNNING_TEST_2" -> handleRunningTestConfig(message.data)
            "BLE_TRIGGER" -> handleBleTriggerConfig(message.data)
            "BATTERY_CONFIG" -> handleBatteryConfig(message.data)
            else -> Log.w(TAG, "Unknown configType: $configType")
        }
    }

    /**
     * BATTERY_CONFIG 처리 - 배터리 최적화 설정
     *
     * 지원 필드:
     * - beaconScanMode: "LOW_POWER" 또는 "BALANCED"
     * - beaconReportDelay: 배칭 지연 시간 (ms)
     * - beaconCheckIntervalIdle: 비콘 미감지 시 체크 주기 (ms)
     * - beaconCheckIntervalActive: 비콘 감지 시 체크 주기 (ms)
     */
    private fun handleBatteryConfig(data: JsonObject) {
        Log.d(TAG, "📡 BATTERY_CONFIG received")

        // BeaconScanMonitor 스캔 모드 설정
        data.get("beaconScanMode")?.asString?.let { mode ->
            Log.d(TAG, "  - beaconScanMode: $mode")
            callback.onUpdateBeaconScanMode(mode)
        }

        // BeaconScanMonitor Report Delay 설정
        data.get("beaconReportDelay")?.asLong?.let { delay ->
            Log.d(TAG, "  - beaconReportDelay: ${delay}ms")
            callback.onUpdateBeaconReportDelay(delay)
        }

        // BeaconScanReceiver 체크 주기 설정
        val idleInterval = data.get("beaconCheckIntervalIdle")?.asLong
        val activeInterval = data.get("beaconCheckIntervalActive")?.asLong
        if (idleInterval != null || activeInterval != null) {
            Log.d(TAG, "  - beaconCheckIntervalIdle: ${idleInterval}ms, active: ${activeInterval}ms")
            callback.onUpdateBeaconCheckIntervals(idleInterval, activeInterval)
        }
    }

    /**
     * BLE_TRIGGER 설정 처리 - BLE 모드 변경
     */
    private fun handleBleTriggerConfig(data: JsonObject) {
        val bleMode = data.get("bleMode")?.asString
        val duration = data.get("duration")?.asInt ?: DEFAULT_TEMPORARY_ADVERTISE_SECONDS

        when (bleMode) {
            "ADVERTISING" -> {
                Log.d(TAG, "📡 BLE_TRIGGER: Starting advertising for ${duration}s")
                callback.onStartAdvertising(duration)
            }
            else -> Log.w(TAG, "Unknown or unsupported bleMode: $bleMode")
        }
    }

    /**
     * RUNNING_TEST 설정 처리 - configType에 따라 지연 시간 결정 후 ADVERTISING 모드로 변경
     *
     * configType별 지연 시간:
     * - RUNNING_TEST_1: 240초 (4분) 후 모드 변경
     * - RUNNING_TEST_2: 600초 (10분) 후 모드 변경
     */
    private fun handleRunningTestConfig(content: JsonObject) {
        val configType = content.get("configType")?.asString ?: ""
        val bleMode = content.get("bleMode")?.asString
        val duration = content.get("duration")?.asInt ?: DEFAULT_TEMPORARY_ADVERTISE_SECONDS

        // configType에 따른 지연 시간 결정
        val changeAfterSeconds = when (configType) {
            "RUNNING_TEST_1" -> 240  // 1차: 4분 후
            "RUNNING_TEST_2" -> 600  // 2차: 10분 후
            else -> {
                Log.w(TAG, "Unknown configType: $configType, using default 600s")
                600
            }
        }

        Log.d(TAG, "📡 $configType: Will start $bleMode mode after ${changeAfterSeconds}s for ${duration}s")

        // 기존 예약된 RUNNING_TEST가 있으면 취소
        runningTestRunnable?.let { runningTestHandler.removeCallbacks(it) }
        runningTestScheduledTime = null
        runningTestDelaySeconds = 0

        if (bleMode == "ADVERTISING") {
            runningTestScheduledTime = System.currentTimeMillis()
            runningTestDelaySeconds = changeAfterSeconds
            runningTestRunnable = Runnable {
                Log.d(TAG, "📡 $configType: ${changeAfterSeconds}s elapsed, starting ADVERTISING mode for ${duration}s")
                runningTestScheduledTime = null
                runningTestDelaySeconds = 0
                callback.onStartAdvertising(duration)
            }
            runningTestHandler.postDelayed(runningTestRunnable!!, changeAfterSeconds * 1000L)
            Log.d(TAG, "✅ $configType scheduled: ADVERTISING will start in ${changeAfterSeconds}s")
        } else {
            Log.w(TAG, "$configType: Unknown or unsupported bleMode: $bleMode")
        }
    }

    /**
     * RUNNING_TEST 상태 정보 반환
     * @return "[RUNNING_TEST] X분 Y초" 또는 null
     */
    fun getRunningTestStatus(): String? {
        return runningTestScheduledTime?.let {
            val elapsedSeconds = ((System.currentTimeMillis() - it) / 1000)
            val remainingSeconds = (runningTestDelaySeconds - elapsedSeconds).coerceAtLeast(0)
            val remainingMinutes = remainingSeconds / 60
            val remainingSecs = remainingSeconds % 60
            "[RUNNING_TEST] ${remainingMinutes}분 ${remainingSecs}초"
        }
    }

    /**
     * 정리 (메모리 누수 방지)
     */
    fun cleanup() {
        runningTestRunnable?.let { runningTestHandler.removeCallbacks(it) }
        runningTestRunnable = null
        runningTestScheduledTime = null
        runningTestDelaySeconds = 0
    }
}
