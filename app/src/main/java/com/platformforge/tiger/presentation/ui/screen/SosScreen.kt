package com.platformforge.tiger.presentation.ui.screen

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.Text
import com.platformforge.tiger.R
import com.platformforge.tiger.service.MonitoringService
import com.platformforge.tiger.utils.LogTags

@Composable
fun SOSScreen(
    onBackPressed: () -> Unit = {},
    viewModel: SosViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var serviceBound by remember { mutableStateOf(false) }
    var monitoringService by remember { mutableStateOf<MonitoringService?>(null) }

    // MonitoringService 바인딩
    DisposableEffect(Unit) {
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val binder = service as? MonitoringService.LocalBinder
                monitoringService = binder?.getService()
                monitoringService?.let {
                    viewModel.bindMonitoringService(it)
                    serviceBound = true
                    Log.d(LogTags.SOS_API, "MonitoringService bound to SosScreen")
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                monitoringService = null
                serviceBound = false
                Log.d(LogTags.SOS_API, "MonitoringService unbound from SosScreen")
            }
        }

        val intent = Intent(context, MonitoringService::class.java)
        context.bindService(intent, connection, Context.BIND_AUTO_CREATE)

        onDispose {
            context.unbindService(connection)
        }
    }

    // 서비스 바인딩 완료 후 SOS 시퀀스 시작
    LaunchedEffect(serviceBound) {
        if (serviceBound) {
            viewModel.startSosSequence()
        }
    }

    // 자동 복귀 카운트다운이 0이 되면 화면 닫기
    LaunchedEffect(uiState.autoCloseCountdown) {
        if (uiState.autoCloseCountdown == 0 && uiState.isSent) {
            onBackPressed()
        }
    }

    BackHandler(onBack = {
        viewModel.cancelAutoClose()
        onBackPressed()
    })

    SOSScreenContent(
        uiState = uiState,
        onBackPressed = {
            viewModel.cancelAutoClose()
            onBackPressed()
        },
        onRetry = { viewModel.retrySos() }
    )
}

@Composable
private fun SOSScreenContent(
    uiState: SosUiState,
    onBackPressed: () -> Unit,
    onRetry: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sos_animation")

    // 펄스 애니메이션 (크기 변화)
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (uiState.isSent) Color(0xFF1C5A2E) // 성공 시 더 밝은 녹색
                else if (uiState.errorMessage != null) Color(0xFF5A1C1C) // 실패 시 어두운 빨강
                else Color(0xFF20462F) // 기본 어두운 녹색
            ),
        contentAlignment = Alignment.Center
    ) {
        // 메인 컨텐츠 (아이콘 및 상태)
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // SOS 아이콘 (중앙)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .scale(pulseScale),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.sos),
                    contentDescription = "SOS",
                    tint = Color.Unspecified,
                    modifier = Modifier.fillMaxSize()
                )

                // 로딩 중 표시
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(140.dp),
                        strokeWidth = 3.dp,
                        indicatorColor = Color.White
                    )
                }
            }
        }

        // 성공 메시지 (최상위 레이어, 화면 중앙)
        if (uiState.isSent && !uiState.successMessage.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = uiState.successMessage,
                    color = Color.White,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp,
                    modifier = Modifier
                        .background(
                            color = Color.Black.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun SensorStatusIndicator(
    label: String,
    isActive: Boolean,
    icon: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = icon,
            fontSize = 16.sp,
            color = if (isActive) Color.White else Color.Gray
        )
        Text(
            text = label,
            fontSize = 9.sp,
            color = if (isActive) Color.White else Color.Gray
        )
    }
}
