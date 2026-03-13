package com.platformforge.tiger.manager

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.platformforge.tiger.service.MessengerSyncService
import kotlinx.coroutines.*

/**
 * 메신저 앱 생명주기 관리자
 * 앱의 가시성 변경 감지 및 WebSocket/동기화 관리
 */
object MessengerLifecycleManager : DefaultLifecycleObserver {
    private const val TAG = "MessengerLifecycle"

    private var isAppInForeground = false
    private var context: Context? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    /**
     * 초기화 - MessengerDashboardScreen 진입 시 호출
     */
    fun init(context: Context) {
        if (this.context != null) {
            Log.d(TAG, "MessengerLifecycleManager already initialized")
            return
        }

        Log.d(TAG, "Initializing MessengerLifecycleManager")
        this.context = context.applicationContext

        // 초기 연결 (화면 진입 시에만)
        onAppForeground()
    }

    /**
     * 정리 - MessengerDashboard 화면 나갈 때 호출
     */
    fun dispose() {
        Log.d(TAG, "Disposing MessengerLifecycleManager")
        onAppBackground()
        context = null
    }

    // Lifecycle 콜백은 더 이상 사용하지 않음 (화면 진입/이탈로 제어)

    /**
     * 앱이 포그라운드로 전환될 때
     */
    private fun onAppForeground() {
        context?.let { ctx ->
            Log.d(TAG, "App foreground - reconnecting and syncing")

            // WebSocket 연결
            val token = AuthManager.getAccessToken()
            if (token != null) {
                MessengerWebSocketManager.connect(token)
            }

            // 동기화 시작
            MessengerSyncService.startSync(ctx)
        }
    }

    /**
     * 앱이 백그라운드로 전환될 때
     */
    private fun onAppBackground() {
        Log.d(TAG, "App background - stopping sync")

        // 동기화 중지 (WebSocket은 유지)
        MessengerSyncService.stopSync()

        // 필요시 WebSocket도 연결 해제 가능
        // MessengerWebSocketManager.disconnect()
    }

    /**
     * 수동으로 동기화 트리거
     */
    fun triggerSync() {
        context?.let { ctx ->
            scope.launch {
                MessengerSyncService.syncNow(ctx)
            }
        }
    }

    /**
     * WebSocket 재연결
     */
    fun reconnectWebSocket() {
        val token = AuthManager.getAccessToken()
        if (token != null && isAppInForeground) {
            MessengerWebSocketManager.disconnect()
            MessengerWebSocketManager.connect(token)
        }
    }

    /**
     * 정리
     */
    fun cleanup() {
        MessengerWebSocketManager.disconnect()
        MessengerSyncService.stopSync()
        context = null
    }
}