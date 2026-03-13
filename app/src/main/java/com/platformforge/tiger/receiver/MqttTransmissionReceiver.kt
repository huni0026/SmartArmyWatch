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
 * MQTT 데이터 전송을 위한 BroadcastReceiver
 *
 * AlarmManager에 의해 주기적으로 트리거되어 Doze 모드에서도 MQTT 전송을 보장합니다.
 * - setExactAndAllowWhileIdle()로 정확한 주기 실행
 * - PARTIAL_WAKE_LOCK으로 전송 중 CPU 깨우기
 * - 전송 완료 후 다음 알람 자동 예약
 */
class MqttTransmissionReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "MqttTransmissionRx"
        private const val ACTION_TRANSMIT = "com.platformforge.tiger.ACTION_MQTT_TRANSMIT"
        private const val EXTRA_INTERVAL_SECONDS = "interval_seconds"
        private const val WAKELOCK_TIMEOUT_MS = 15000L // 15초 (전송 완료 대기)

        /**
         * 주기적 MQTT 전송 알람 예약
         *
         * @param context Context
         * @param intervalSeconds 전송 주기 (초)
         */
        fun scheduleNextTransmission(context: Context, intervalSeconds: Int) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, MqttTransmissionReceiver::class.java).apply {
                action = ACTION_TRANSMIT
                putExtra(EXTRA_INTERVAL_SECONDS, intervalSeconds)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val triggerTime = SystemClock.elapsedRealtime() + (intervalSeconds * 1000L)

            // setExactAndAllowWhileIdle: Doze 모드에서도 정확히 실행
            // ELAPSED_REALTIME_WAKEUP: CPU를 깨워서 실행
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerTime,
                pendingIntent
            )

            Log.d(TAG, "Next MQTT transmission scheduled in $intervalSeconds seconds")
        }

        /**
         * 예약된 MQTT 전송 알람 취소
         *
         * @param context Context
         */
        fun cancelTransmission(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, MqttTransmissionReceiver::class.java).apply {
                action = ACTION_TRANSMIT
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            alarmManager.cancel(pendingIntent)
            Log.d(TAG, "MQTT transmission alarm canceled")
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TRANSMIT) {
            Log.w(TAG, "Received unknown action: ${intent.action}")
            return
        }

        val intervalSeconds = intent.getIntExtra(EXTRA_INTERVAL_SECONDS, 30)
        Log.d(TAG, "MQTT transmission triggered by AlarmManager (interval: ${intervalSeconds}s)")

        // PARTIAL_WAKE_LOCK 획득: CPU를 깨워서 MQTT 전송 수행
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "TigerWatch::MqttTransmissionWakeLock"
        )

        try {
            // WakeLock 획득 (최대 15초)
            wakeLock.acquire(WAKELOCK_TIMEOUT_MS)
            Log.d(TAG, "WakeLock acquired for MQTT transmission")

            // MonitoringService에게 즉시 MQTT 전송 요청
            val serviceIntent = Intent(context, MonitoringService::class.java).apply {
                action = MonitoringService.ACTION_TRANSMIT_NOW
            }
            context.startService(serviceIntent)

            // 다음 알람 예약
            scheduleNextTransmission(context, intervalSeconds)

        } catch (e: Exception) {
            Log.e(TAG, "Error during MQTT transmission", e)
        } finally {
            // WakeLock 해제
            if (wakeLock.isHeld) {
                wakeLock.release()
                Log.d(TAG, "WakeLock released")
            }
        }
    }
}
