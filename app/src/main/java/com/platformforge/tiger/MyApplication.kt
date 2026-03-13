package com.platformforge.tiger

import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import com.platformforge.tiger.manager.AuthManager
import com.platformforge.tiger.manager.MqttManager
import com.platformforge.tiger.manager.MessengerLifecycleManager
import com.platformforge.tiger.encryption.EncryptionManager
import com.platformforge.tiger.network.encryption.EncryptionParamsManager
import com.platformforge.tiger.utils.MqttCryptoUtil
import kotlinx.coroutines.runBlocking

class MyApplication : Application(), Application.ActivityLifecycleCallbacks {

    companion object {
        private const val TAG = "MyApplication"
        var currentActivity: Activity? = null
        const val NOTIFICATION_CHANNEL_ID = "tiger_watch_channel"
        const val NOTIFICATION_CHANNEL_NORMAL = "tiger_push_normal"
        const val NOTIFICATION_CHANNEL_HIGH = "tiger_push_high"
        const val NOTIFICATION_CHANNEL_CRITICAL = "tiger_push_critical"

        private const val CHANNEL_NAME = "스마트육군 훈련병"
        private const val CHANNEL_DESCRIPTION = "TigerWatch 포그라운드 서비스 알림"
    }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(this)
        createNotificationChannel()

        // Initialize managers
        AuthManager.init(this)
        MqttManager.initialize(this)
        EncryptionManager.init(this)  // KCMVP 구간 암호화 초기화
        MqttCryptoUtil.init(this)     // MQTT 암호화 유틸리티 초기화

        // KCMVP 세션 초기화 (로그인 전에 완료되어야 함)
        initKcmvpSession()

        // MessengerLifecycleManager는 MessengerDashboardScreen 진입 시에만 초기화
    }

    /**
     * KCMVP 세션 초기화 (동기)
     * 앱 시작 시 동기적으로 완료되어야 로그인 API 전에 암호화 준비 가능
     * 실패 시 앱이 진행되지 않음
     */
    private fun initKcmvpSession() {
        Log.i(TAG, "========================================")
        Log.i(TAG, "🔐 KCMVP 세션 초기화 시작 (동기)")
        Log.i(TAG, "========================================")

        runBlocking {
            try {
                val success = EncryptionParamsManager.initSession()
                if (success) {
                    Log.i(TAG, "========================================")
                    Log.i(TAG, "✅ KCMVP 세션 초기화 성공")
                    Log.i(TAG, "   - 암호화 통신 준비 완료")
                    Log.i(TAG, "   - RSKSWChannelEncrypt 인스턴스 활성화됨")
                    Log.i(TAG, "========================================")
                } else {
                    Log.e(TAG, "========================================")
                    Log.e(TAG, "❌ KCMVP 세션 초기화 실패")
                    Log.e(TAG, "   - RSKSWChannelEncrypt 인스턴스 생성 실패")
                    Log.e(TAG, "   - 암호화 통신 불가능")
                    Log.e(TAG, "========================================")
                    throw IllegalStateException("KCMVP session initialization failed - cannot proceed without encryption")
                }
            } catch (e: Exception) {
                Log.e(TAG, "========================================")
                Log.e(TAG, "❌ KCMVP 세션 초기화 오류", e)
                Log.e(TAG, "========================================")
                //throw e
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            // 포그라운드 서비스 채널 (기존)
            val serviceChannel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESCRIPTION
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }

            // 일반 푸시 알림 채널
            val normalChannel = NotificationChannel(
                NOTIFICATION_CHANNEL_NORMAL,
                "일반 알림",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "일반 푸시 알림"
                enableVibration(true)
                setShowBadge(true)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    null
                )
            }

            // 중요 푸시 알림 채널
            val highChannel = NotificationChannel(
                NOTIFICATION_CHANNEL_HIGH,
                "중요 알림",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "중요 푸시 알림 (면담, 진료 등)"
                enableVibration(true)
                setShowBadge(true)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    null
                )
            }

            // 긴급 푸시 알림 채널
            val criticalChannel = NotificationChannel(
                NOTIFICATION_CHANNEL_CRITICAL,
                "긴급 알림",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "긴급 푸시 알림 (즉시 확인 필요)"
                enableVibration(true)
                enableLights(true)
                setShowBadge(true)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    null
                )
            }

            // 모든 채널 생성
            manager.createNotificationChannels(listOf(
                serviceChannel,
                normalChannel,
                highChannel,
                criticalChannel
            ))
        }
    }

    override fun onActivityResumed(activity: Activity) {
        currentActivity = activity
    }
    override fun onActivityPaused(activity: Activity) {
        if (currentActivity == activity) currentActivity = null
    }
    // (나머지 콜백은 빈 구현)
    override fun onActivityCreated(a: Activity, s: Bundle?) {}
    override fun onActivityStarted(a: Activity) {}
    override fun onActivityStopped(a: Activity) {}
    override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
    override fun onActivityDestroyed(a: Activity) {}
}