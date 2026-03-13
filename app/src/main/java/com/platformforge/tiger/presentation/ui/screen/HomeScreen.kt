package com.platformforge.tiger.presentation.ui.screen

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.Text
import com.platformforge.tiger.data.model.common.getMenuItems
import com.platformforge.tiger.manager.AuthManager
import com.platformforge.tiger.presentation.ui.components.RadialMenu
import com.platformforge.tiger.presentation.ui.components.TigerBackground
import com.platformforge.tiger.service.MonitoringService

@Composable
fun HomeScreen(navController: NavHostController) {
    val TAG = "wearapp"
    val context = LocalContext.current
    val items = getMenuItems(navController, context)

    // MonitoringService 바인딩을 위한 상태
    var monitoringService by remember { mutableStateOf<MonitoringService?>(null) }
    var isBound by remember { mutableStateOf(false) }

    val serviceConnection = remember {
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val binder = service as? MonitoringService.LocalBinder
                monitoringService = binder?.getService()
                isBound = true
                Log.d(TAG, "MonitoringService bound successfully")
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                monitoringService = null
                isBound = false
                Log.d(TAG, "MonitoringService unbound")
            }
        }
    }

    // 서비스 바인딩 및 언바인딩
    DisposableEffect(Unit) {
        val intent = Intent(context, MonitoringService::class.java)
        try {
            context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
            Log.d(TAG, "Binding to MonitoringService")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to bind MonitoringService", e)
        }

        onDispose {
            if (isBound) {
                try {
                    context.unbindService(serviceConnection)
                    Log.d(TAG, "Unbound from MonitoringService")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to unbind MonitoringService", e)
                }
            }
        }
    }

    // 충전 상태 구독
    val monitoringState by (monitoringService?.state?.collectAsState()
        ?: remember { mutableStateOf(com.platformforge.tiger.data.model.monitoring.MonitoringState()) })

    // 앱 재시작 시 서비스 상태 확인 및 자동 시작
    LaunchedEffect(Unit) {
        val authState = AuthManager.authState.value
        if (authState.isLoggedIn && authState.watchId != null) {
            Log.d(TAG, "HomeScreen: User logged in with watchId=${authState.watchId}")

            // MonitoringService 확인 및 시작 (MQTT 포함)
            if (!isServiceRunning(context, MonitoringService::class.java)) {
                try {
                    Log.d(TAG, "Starting MonitoringService (includes MQTT)")
                    context.startForegroundService(Intent(context, MonitoringService::class.java))
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to start MonitoringService", e)
                }
            } else {
                Log.d(TAG, "MonitoringService already running")
            }

            // 비콘 로드는 MainActivity에서 처리됨 (더 이상 필요 없음)
        } else {
            Log.w(TAG, "HomeScreen: User not logged in or watchId is null")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF6A5200))
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        TigerBackground()

        RadialMenu(
            items = items,
            buttonSizeDp = 56.dp,
            edgePaddingDp = 0.dp,
            startAngleDeg = -90f
        )

        // Center menu button (Test messenger navigation)
        // 충전 중일 때 빨간색, 일반 상태일 때 초록색
        val centerButtonColor = if (monitoringState.isCharging) {
            Color(0xFFFF4444) // 빨간색
        } else {
            Color(0xFF6A5200) // 초록색
        }

        Box(
            modifier = Modifier
                .size(77.dp)
                .background(
                    color = centerButtonColor,
                    shape = androidx.compose.foundation.shape.CircleShape
                )
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            try {
                                Log.d(TAG, "중앙 버튼 클릭 - 교육 훈련 대시보드로 이동")
                                navController.navigate("training_evaluation_dashboard")
                            } catch (e: Exception) {
                                Log.e(TAG, "중앙 버튼 네비게이션 실패", e)
                            }
                        },
                        onLongPress = {
                            Log.d(TAG, "롱프레스 감지됨 - SOS 화면으로 이동")
                            navController.navigate("sos")
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(id = com.platformforge.tiger.R.drawable.educationicon),
                    contentDescription = "교육 훈련",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(52.dp)
                )
                Text(
                    text = "안전 관리",
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * 서비스가 실행 중인지 확인하는 헬퍼 함수
 */
private fun isServiceRunning(context: Context, serviceClass: Class<*>): Boolean {
    val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    @Suppress("DEPRECATION")
    for (service in manager.getRunningServices(Integer.MAX_VALUE)) {
        if (serviceClass.name == service.service.className) {
            return true
        }
    }
    return false
}

