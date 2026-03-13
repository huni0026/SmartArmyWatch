package com.platformforge.tiger.presentation.ui.screen.monitoring

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Card
import androidx.wear.compose.material.Text
import androidx.wear.compose.material3.MaterialTheme
import com.platformforge.tiger.data.model.monitoring.GpsStatus
import com.platformforge.tiger.data.model.monitoring.SensorStatus
import com.platformforge.tiger.data.model.monitoring.MonitoringState
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.TigerBackground
import com.platformforge.tiger.service.MonitoringService
import com.platformforge.tiger.utils.PermissionUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MonitoringDashboardScreen(navController: NavHostController) {
    val context = LocalContext.current
    var service by remember { mutableStateOf<MonitoringService?>(null) }
    var permissionGranted by remember { mutableStateOf(false) }
    var showPermissionWarning by remember { mutableStateOf(false) }
    val activity = context as? Activity

    val monitoringState by produceState(initialValue = MonitoringState()) {
        service?.state?.collect { state ->
            value = state
        }
    }

    val requestActivityRecognitionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                // 허용되면 다시 서비스 시작 (Start 버튼 눌렀던 흐름 그대로 실행)
                val intent = Intent(context, MonitoringService::class.java).apply {
                    action = MonitoringService.ACTION_START_MONITORING
                }
                context.startForegroundService(intent)
                Log.d("monitoring", "Starting service (after ACTIVITY_RECOGNITION granted)")
            } else {
                // 거부 시: health 타입 FGS 시작하면 또 SecurityException 날 수 있음
                showPermissionWarning = true
            }
        }


    // 권한 확인
    LaunchedEffect(Unit) {
//        permissionGranted = PermissionUtils.hasLocationPermission(context) &&
//                           PermissionUtils.hasBodySensorsPermission(context)

        val arGranted =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED
            } else true

        permissionGranted = PermissionUtils.hasLocationPermission(context) &&
                PermissionUtils.hasBodySensorsPermission(context) &&
                arGranted


        Log.d("monitoring", "Permissions granted: $permissionGranted")

        if (!permissionGranted) {
            showPermissionWarning = true
        }
    }

    // 서비스 연결
    DisposableEffect(context) {
        val serviceConnection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                service = (binder as? MonitoringService.LocalBinder)?.getService()
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
            }
        }

        val intent = Intent(context, MonitoringService::class.java)
        context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)

        onDispose {
            context.unbindService(serviceConnection)
        }
    }

    val scalingLazyListState = rememberScalingLazyListState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (monitoringState.isCharging) {
                    Color(0xFF87CEEB) // 하늘색 배경 (충전 중)
                } else {
                    MaterialTheme.colorScheme.background
                }
            )
    ) {
        if (!monitoringState.isCharging) {
            TigerBackground()
        }

        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = scalingLazyListState,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
            }

            // 충전 중 표시 (충전 중일 때만)
            if (monitoringState.isCharging) {
                item {
                    ChargingIndicatorCard(monitoringState)
                }
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            // 상태 표시
            item {
                StatusSection(monitoringState)
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }

            // 심박수 표시
            item {
                HeartRateSection(monitoringState)
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }

            // GPS 정보 표시
            item {
                LocationSection(monitoringState)
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }

            // 권한 경고 (권한 없을 때)
            if (showPermissionWarning && !permissionGranted) {
                item {
                    PermissionWarningCard()
                }
            }

            // GPS 설정 경고 (GPS 꺼져있을 때)
            if (monitoringState.gpsStatus == GpsStatus.DISABLED && permissionGranted) {
                item {
                    GpsDisabledWarningCard()
                }
            }

            // 에러 메시지
            if (monitoringState.error != null) {
                item {
                    ErrorCard(monitoringState.error!!)
                }
            }

            // 컨트롤 버튼
            item {
                ControlSection(
                    isMonitoring = monitoringState.isMonitoring,
                    permissionGranted = permissionGranted,
                    onStart = {
//                        if (permissionGranted) {
//                            val intent = Intent(context, MonitoringService::class.java).apply {
//                                action = MonitoringService.ACTION_START_MONITORING
//                            }
//                            context.startForegroundService(intent)
//                            Log.d("monitoring", "Starting service")
//                        } else {
//                            showPermissionWarning = true
//                        }

                        // 위치/센서(기존) 먼저 체크
                        val basicGranted =
                            PermissionUtils.hasLocationPermission(context) &&
                                    PermissionUtils.hasBodySensorsPermission(context)

                        if (!basicGranted) {
                            showPermissionWarning = true
                            return@ControlSection
                        }

                        // ACTIVITY_RECOGNITION 체크 (health FGS anyOf 만족용)
                        val arGranted =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACTIVITY_RECOGNITION
                                ) == PackageManager.PERMISSION_GRANTED
                            } else true

                        if (!arGranted) {
                            // 여기서 사용자 승인 요청
                            if (activity != null) {
                                requestActivityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                            } else {
                                showPermissionWarning = true
                            }
                            return@ControlSection
                        }

                        // 다 OK면 서비스 시작
                        val intent = Intent(context, MonitoringService::class.java).apply {
                            action = MonitoringService.ACTION_START_MONITORING
                        }
                        context.startForegroundService(intent)
                        Log.d("monitoring", "Starting service")




                    },
                    onStop = {
                        val intent = Intent(context, MonitoringService::class.java).apply {
                            action = MonitoringService.ACTION_STOP_MONITORING
                        }
                        context.startService(intent)
                        Log.d("monitoring", "Stopping service")
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }

        // 뒤로가기 버튼
        EdgeButtonText(
            title = "뒤로",
            onClick = { navController.popBackStack() }
        )
    }
}

@Composable
fun ChargingIndicatorCard(state: MonitoringState) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onClick = {}
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "🔋 충전 중",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E90FF) // 진한 파란색
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${state.batteryLevel}%",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E90FF)
            )
            if (state.chargingType != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "충전 방식: ${state.chargingType}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "센서 동작 중지됨",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun StatusSection(state: MonitoringState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        // GPS 상태
        StatusIndicator(
            label = "GPS",
            status = when (state.gpsStatus) {
                GpsStatus.FIXED -> "연결됨"
                GpsStatus.SEARCHING -> "검색중"
                GpsStatus.DISABLED -> "비활성"
                GpsStatus.LOST -> "신호손실"
                GpsStatus.ERROR -> "오류"
            },
            color = when (state.gpsStatus) {
                GpsStatus.FIXED -> Color.Green
                GpsStatus.SEARCHING -> Color.Yellow
                else -> Color.Red
            }
        )

        // 심박수 센서 상태
        StatusIndicator(
            label = "센서",
            status = when (state.heartRateStatus) {
                SensorStatus.CONNECTED -> "연결됨"
                SensorStatus.CONNECTING -> "연결중"
                SensorStatus.DISCONNECTED -> "끊김"
                SensorStatus.UNAVAILABLE -> "없음"
                SensorStatus.ERROR -> "오류"
            },
            color = when (state.heartRateStatus) {
                SensorStatus.CONNECTED -> Color.Green
                SensorStatus.CONNECTING -> Color.Yellow
                else -> Color.Red
            }
        )
    }
}

@Composable
fun StatusIndicator(label: String, status: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
        Text(
            text = status,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}

@Composable
fun HeartRateSection(state: MonitoringState) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Text(
            text = "❤️",
            fontSize = 32.sp
        )

        Text(
            text = if (state.currentData?.heartRate ?: 0 > 0) {
                "${state.currentData?.heartRate} BPM"
            } else {
                "-- BPM"
            },
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        if (state.lastHeartRateUpdate > 0) {
            Text(
                text = "업데이트: ${formatTime(state.lastHeartRateUpdate)}",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
fun LocationSection(state: MonitoringState) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Text(
            text = "📍 GPS 위치",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(4.dp))

        val data = state.currentData
        if (data != null && state.isGpsActive) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "위도: %.6f".format(data.latitude),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "경도: %.6f".format(data.longitude),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "정확도: ${data.accuracy.toInt()}m",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                    Text(
                        text = "위성: ${data.satelliteCount}개",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                }

                if (data.speed != null && data.speed > 0) {
                    Text(
                        text = "속도: %.1f km/h".format(data.speed * 3.6),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                }
            }
        } else {
            Text(
                text = "위치 정보 없음",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            )
        }

        if (state.lastGpsUpdate > 0) {
            Text(
                text = "업데이트: ${formatTime(state.lastGpsUpdate)}",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Composable
fun PermissionWarningCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onClick = {}
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "⚠️ 권한 필요",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Red
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "위치 및 센서 권한이 필요합니다.\n시계 설정에서 권한을 허용해주세요.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun GpsDisabledWarningCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onClick = {}
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "📍 GPS 꺼짐",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Yellow
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "시계 설정에서 GPS를 켜주세요.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun ErrorCard(error: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onClick = {}
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "❌ 오류",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Red
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = error,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun ControlSection(
    isMonitoring: Boolean,
    permissionGranted: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    Button(
        onClick = if (isMonitoring) onStop else onStart,
        // enabled = permissionGranted,
        enabled = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        colors = ButtonDefaults.buttonColors(
            backgroundColor = if (isMonitoring) Color.Red else MaterialTheme.colorScheme.primary,
            disabledBackgroundColor = Color.Gray
        )
    ) {
        Text(
            text = if (isMonitoring) "모니터링 중지" else if (permissionGranted) "모니터링 시작" else "권한 필요",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

fun formatTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return sdf.format(Date(timestamp))
}