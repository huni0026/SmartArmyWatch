package com.platformforge.tiger.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import com.platformforge.tiger.service.MonitoringService

/**
 * 비콘 스캔 체크를 위한 BroadcastReceiver
 *
 * AlarmManager에 의해 주기적으로 트리거되어 Doze 모드에서도 비콘 스캔 상태를 체크합니다.
 * - setExactAndAllowWhileIdle()로 정확한 주기 실행
 * - PARTIAL_WAKE_LOCK으로 체크 중 CPU 깨우기
 * - 비콘 타임아웃 정리 및 연속 스캔 모드 유지
 *
 * 적응형 주기:
 * - 비콘 미감지 시: 자주 체크 (기본 5초) - 비콘을 빨리 찾기 위해
 * - 비콘 감지 시: 덜 체크 (기본 30초) - 이미 위치 파악됨
 * - MQTT CONFIG로 주기 동적 변경 가능
 */
class BeaconScanReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BeaconScanReceiver"
        private const val ACTION_BEACON_SCAN_CHECK = "com.platformforge.tiger.ACTION_BEACON_SCAN_CHECK"
        private const val WAKELOCK_TIMEOUT_MS = 5000L // 5초

        // 기본값 (MQTT CONFIG로 변경 가능)
        private const val DEFAULT_BEACON_CHECK_INTERVAL_IDLE_MS = 5000L    // 비콘 미감지: 5초 (자주 체크)
        private const val DEFAULT_BEACON_CHECK_INTERVAL_ACTIVE_MS = 30000L // 비콘 감지: 30초 (덜 체크)

        // MQTT CONFIG로 변경된 값 (런타임)
        @Volatile
        private var beaconCheckIntervalIdleMs = DEFAULT_BEACON_CHECK_INTERVAL_IDLE_MS
        @Volatile
        private var beaconCheckIntervalActiveMs = DEFAULT_BEACON_CHECK_INTERVAL_ACTIVE_MS

        /**
         * MQTT CONFIG로 주기 설정 변경
         *
         * @param idleMs 비콘 미감지 시 체크 주기 (null이면 변경 안함)
         * @param activeMs 비콘 감지 시 체크 주기 (null이면 변경 안함)
         */
        fun updateIntervals(idleMs: Long? = null, activeMs: Long? = null) {
            idleMs?.let {
                beaconCheckIntervalIdleMs = it.coerceIn(1000L, 60000L)
            }
            activeMs?.let {
                beaconCheckIntervalActiveMs = it.coerceIn(5000L, 120000L)
            }
            Log.d(TAG, "📡 Intervals updated: idle=${beaconCheckIntervalIdleMs}ms, active=${beaconCheckIntervalActiveMs}ms")
        }

        /**
         * 적응형 주기로 다음 알람 예약
         *
         * @param context Context
         * @param isBeaconActive 비콘 감지 상태
         */
        fun scheduleNextCheck(context: Context, isBeaconActive: Boolean = false) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, BeaconScanReceiver::class.java).apply {
                action = ACTION_BEACON_SCAN_CHECK
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                1, // MQTT와 구분하기 위해 requestCode = 1 사용
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // 비콘 활성 상태에 따라 주기 결정
            // - 미감지(idle): 자주 체크 → 비콘 빨리 찾기
            // - 감지(active): 덜 체크 → 이미 위치 확보됨
            val intervalMs = if (isBeaconActive) {
                beaconCheckIntervalActiveMs
            } else {
                beaconCheckIntervalIdleMs
            }

            val triggerTime = SystemClock.elapsedRealtime() + intervalMs

            // setExactAndAllowWhileIdle: Doze 모드에서도 정확히 실행
            // ELAPSED_REALTIME_WAKEUP: CPU를 깨워서 실행
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerTime,
                pendingIntent
            )

            val stateStr = if (isBeaconActive) "active" else "idle"
            Log.d(TAG, "Next check in ${intervalMs / 1000}s (beacon $stateStr)")
        }

        /**
         * 예약된 비콘 스캔 체크 알람 취소
         *
         * @param context Context
         */
        fun cancelCheck(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, BeaconScanReceiver::class.java).apply {
                action = ACTION_BEACON_SCAN_CHECK
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                1,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            alarmManager.cancel(pendingIntent)
            Log.d(TAG, "Beacon scan check alarm canceled")
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_BEACON_SCAN_CHECK) {
            Log.w(TAG, "Received unknown action: ${intent.action}")
            return
        }

        Log.d(TAG, "🔍 Beacon scan check triggered by AlarmManager")

        // PARTIAL_WAKE_LOCK 획득: CPU를 깨워서 비콘 체크 수행
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "TigerWatch::BeaconScanCheckWakeLock"
        )

        try {
            // WakeLock 획득
            wakeLock.acquire(WAKELOCK_TIMEOUT_MS)
            Log.d(TAG, "WakeLock acquired for beacon scan check")

            // MonitoringService에게 비콘 스캔 체크 요청
            // MonitoringService가 비콘 상태를 확인 후 적응형 주기로 다음 알람을 예약함
            val serviceIntent = Intent(context, MonitoringService::class.java).apply {
                action = MonitoringService.ACTION_BEACON_SCAN_CHECK
            }
            context.startService(serviceIntent)

        } catch (e: Exception) {
            Log.e(TAG, "Error during beacon scan check", e)
            // 에러 발생 시에도 다음 알람 예약 (idle 상태로)
            scheduleNextCheck(context, false)
        } finally {
            // WakeLock 해제
            if (wakeLock.isHeld) {
                wakeLock.release()
                Log.d(TAG, "WakeLock released")
            }
        }
    }
}
