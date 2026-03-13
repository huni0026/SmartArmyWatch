package com.platformforge.tiger.service.monitoring

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.util.Log
import com.platformforge.tiger.utils.LogTags

/**
 * 배터리 상태 모니터링 클래스
 *
 * 배터리 레벨, 충전 상태, 충전 방식을 추적하고
 * 충전 상태 변화 시 콜백을 통해 알림
 */
class BatteryMonitor(
    private val context: Context,
    private val callback: BatteryMonitorCallback
) {
    companion object {
        private const val TAG = LogTags.MONITORING_SERVICE

        // 배터리 레벨 임계값
        const val BATTERY_HIGH = 50
        const val BATTERY_MEDIUM = 30
        const val BATTERY_LOW = 15
    }

    /**
     * 배터리 모니터 콜백 인터페이스
     */
    interface BatteryMonitorCallback {
        /**
         * 배터리 상태 변경 시 호출
         * @param level 배터리 레벨 (0-100)
         * @param isCharging 충전 중 여부
         * @param chargingType 충전 방식 ("AC", "USB", "Wireless", null)
         */
        fun onBatteryChanged(level: Int, isCharging: Boolean, chargingType: String?)

        /**
         * 충전 시작 시 호출
         * @param chargingType 충전 방식
         */
        fun onChargingStarted(chargingType: String?)

        /**
         * 충전 종료 시 호출
         */
        fun onChargingStopped()

        /**
         * 배터리 레벨 임계값 변경 시 호출
         * @param oldLevel 이전 레벨 ("HIGH", "MEDIUM", "LOW", "CRITICAL")
         * @param newLevel 새 레벨 ("HIGH", "MEDIUM", "LOW", "CRITICAL")
         * @param percentage 현재 배터리 퍼센트
         */
        fun onBatteryLevelThresholdChanged(oldLevel: String, newLevel: String, percentage: Int)
    }

    // 배터리 상태 변수
    private var lastBattery: Int = 0
    private var lastBatteryTimestamp: Long = 0
    private var isCharging: Boolean = false
    private var chargingType: String? = null
    private var isRegistered: Boolean = false

    // 배터리 상태 변화 감지 리시버
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                updateBatteryStatus(intent)
            }
        }
    }

    /**
     * 배터리 모니터링 시작
     */
    fun start() {
        if (isRegistered) {
            Log.w(TAG, "BatteryMonitor already started")
            return
        }

        try {
            val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            context.registerReceiver(batteryReceiver, batteryFilter)
            isRegistered = true
            Log.d(TAG, "✅ BatteryMonitor started")

            // 초기 배터리 상태 조회
            val intent = context.registerReceiver(null, batteryFilter)
            intent?.let { updateBatteryStatus(it) }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to start BatteryMonitor", e)
        }
    }

    /**
     * 배터리 모니터링 중지
     */
    fun stop() {
        if (!isRegistered) {
            Log.w(TAG, "BatteryMonitor already stopped")
            return
        }

        try {
            context.unregisterReceiver(batteryReceiver)
            isRegistered = false
            Log.d(TAG, "✅ BatteryMonitor stopped")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to stop BatteryMonitor", e)
        }
    }

    /**
     * 배터리 상태 업데이트
     */
    private fun updateBatteryStatus(intent: Intent) {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val battery = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val timestamp = System.currentTimeMillis()

        // 충전 상태 확인
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)

        val wasCharging = isCharging
        val oldBattery = lastBattery

        isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                     status == BatteryManager.BATTERY_STATUS_FULL

        // 충전 방식 확인
        chargingType = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> null
        }

        lastBattery = battery
        lastBatteryTimestamp = timestamp

        // 기본 배터리 변경 콜백
        callback.onBatteryChanged(battery, isCharging, chargingType)

        // 충전 상태 변경 콜백
        if (wasCharging != isCharging) {
            if (isCharging) {
                Log.d(TAG, "🔌 Charging started: type=$chargingType, battery=$battery%")
                callback.onChargingStarted(chargingType)
            } else {
                Log.d(TAG, "🔋 Charging stopped: battery=$battery%")
                callback.onChargingStopped()
            }
        }

        // 배터리 레벨 임계값 변경 콜백
        if (oldBattery > 0) { // 초기값 제외
            val oldLevel = getBatteryLevel(oldBattery)
            val newLevel = getBatteryLevel(battery)

            if (oldLevel != newLevel) {
                Log.d(TAG, "📊 Battery level changed: $oldLevel → $newLevel (${battery}%)")
                callback.onBatteryLevelThresholdChanged(oldLevel, newLevel, battery)
            }
        }
    }

    /**
     * 배터리 레벨 문자열 반환
     * @param battery 배터리 퍼센트 (0-100)
     * @return "HIGH", "MEDIUM", "LOW", "CRITICAL"
     */
    fun getBatteryLevel(battery: Int): String {
        return when {
            battery > BATTERY_HIGH -> "HIGH"
            battery > BATTERY_MEDIUM -> "MEDIUM"
            battery > BATTERY_LOW -> "LOW"
            else -> "CRITICAL"
        }
    }

    /**
     * 현재 배터리 정보 반환
     */
    fun getCurrentBattery(): Int = lastBattery

    /**
     * 현재 충전 상태 반환
     */
    fun isCurrentlyCharging(): Boolean = isCharging

    /**
     * 현재 충전 방식 반환
     */
    fun getCurrentChargingType(): String? = chargingType

    /**
     * 마지막 배터리 업데이트 타임스탬프 반환
     */
    fun getLastUpdateTimestamp(): Long = lastBatteryTimestamp
}
