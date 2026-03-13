package com.platformforge.tiger.presentation.ui.screen.messenger

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect // ✅ 변경: 추가
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import com.platformforge.tiger.R
import com.platformforge.tiger.manager.MessengerWebSocketManager
import com.platformforge.tiger.presentation.ui.components.TigerToggleButton
import com.platformforge.tiger.presentation.ui.components.Title
import com.platformforge.tiger.service.MessengerSyncService
import com.platformforge.tiger.service.MonitoringService

import kotlinx.coroutines.delay // ✅ 변경: 추가 (선택적 딜레이 갱신용)
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun MessengerDashboardScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    MessengerDashboardScreen(navController)
}

@Composable
fun MessengerDashboardScreen(navController: NavController) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // ✅ 기존: MonitoringService 바인딩해서 monitoringService 변수 확보
    var monitoringService by remember { mutableStateOf<MonitoringService?>(null) }
    var isServiceBound by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val binder = service as? MonitoringService.LocalBinder
                monitoringService = binder?.getService()
                isServiceBound = (monitoringService != null)
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                monitoringService = null
                isServiceBound = false
            }
        }

        // 서비스가 떠있지 않을 수 있으니 startService 후 bind
        try {
            context.startService(Intent(context, MonitoringService::class.java))
        } catch (_: Exception) {
            // 필요 시 무시 (이미 떠있으면 문제없음)
        }

        context.bindService(
            Intent(context, MonitoringService::class.java),
            conn,
            Context.BIND_AUTO_CREATE
        )

        onDispose {
            if (isServiceBound) {
                context.unbindService(conn)
            }
        }
    }

    // WebSocket 연결 상태 관찰 (현재는 사용 안하지만 남겨둠)
    val connectionState by MessengerWebSocketManager.connectionState.collectAsStateWithLifecycle()
    val webSocketEvent by MessengerWebSocketManager.events.collectAsStateWithLifecycle()

    // 동기화된 대화 목록 관찰 (현재는 사용 안하지만 남겨둠)
    val rooms by MessengerSyncService.rooms.collectAsStateWithLifecycle()
    val syncState by MessengerSyncService.syncState.collectAsStateWithLifecycle()

    val isLoading = syncState is MessengerSyncService.SyncState.Syncing

    val scalingLazyListState = rememberScalingLazyListState()

    // ✅ 변경 1) UI에 표시될 값은 서비스에서 매번 읽지 말고 "상태"로 관리
    var beaconEnabled by remember { mutableStateOf(false) }
    var uuidText by remember { mutableStateOf("-") }
    var advText by remember { mutableStateOf("OFF") }   // "ON"/"OFF"

    // ✅ 변경 2) monitoringService가 연결(또는 변경)될 때 UI 상태를 동기화
    LaunchedEffect(monitoringService) {
        monitoringService?.let { svc ->
            beaconEnabled = svc.isUiUuidNameModeEnabled()
            uuidText = svc.getCurrentAdvertiseUuidText()
            advText = if (svc.isAdvertisingActive()) "ON" else "OFF"
        }
    }

    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = { ScrollIndicator(scalingLazyListState) },
    ) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = scalingLazyListState,
        ) {
            // 1) 헤더
            item {
                Title(icon = R.drawable.messageicon, text = "비콘")
            }

            // ✅ 변경 3) 상태 텍스트는 "상태 변수"를 그대로 표시 (서비스 즉석 조회 제거)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    androidx.wear.compose.material3.Text("UUID: $uuidText")
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    androidx.wear.compose.material3.Text("BLE: $advText")
                }
            }

            // 2) 토글
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TigerToggleButton(
                        checked = beaconEnabled,
                        label = if (beaconEnabled) "비콘 ON" else "비콘 OFF",
                        onCheckedChange = { checked ->

                            Log.d("Quuppa-BLE", "setUiUuidNameModeEnabled")

                            val ok = monitoringService?.setUiUuidNameModeEnabled(checked) ?: false
                            if (!ok) {
                                Toast.makeText(context, "BLE 전환 실패", Toast.LENGTH_SHORT).show()
                                return@TigerToggleButton
                            }

                            // ✅ 변경 4) 성공 시 UI 상태를 즉시 갱신
                            beaconEnabled = checked


                            if(beaconEnabled)
                            {
                                uuidText = "";
                                advText = "OFF";

                            }else{

                                uuidText = "123456789012";
                                advText = "ON";
                            }


                            var value = monitoringService?.isAdvertisingActive()

                            Log.d("LOG", "Quuppa-BLE:monitoringService=$value")

                            // BLE start/stop은 비동기라서, 살짝 텀 두고 다시 읽으면 더 안정적
//                            coroutineScope.launch {
//                                // 즉시 한번 갱신
//                                uuidText = if (monitoringService?.isAdvertisingActive() == true) "ON" else "OFF"
//                                advText = if (monitoringService?.isAdvertisingActive() == true) "ON" else "OFF"
//
//                                // ✅ 선택: 콜백 반영 지연 대비(짧은 딜레이 후 재확인)
//                                delay(150)
//                                uuidText = if (monitoringService?.isAdvertisingActive() == true) "ON" else "OFF"
//                                advText = if (monitoringService?.isAdvertisingActive() == true) "ON" else "OFF"
//                            }
                        }
                    )
                }
            }

            // (선택) 항목 간 공백
            item {
                Box(modifier = Modifier.padding(vertical = 6.dp))
            }
        }
    }
}

/**
 * ISO 8601 날짜 형식을 사용자 친화적인 형식으로 변환
 */
fun formatDate(dateString: String): String {
    return try {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
        inputFormat.timeZone = TimeZone.getTimeZone("UTC")
        val date = inputFormat.parse(dateString) ?: return dateString

        val now = Calendar.getInstance()
        val messageTime = Calendar.getInstance().apply { time = date }

        when {
            now.get(Calendar.YEAR) == messageTime.get(Calendar.YEAR) &&
                    now.get(Calendar.DAY_OF_YEAR) == messageTime.get(Calendar.DAY_OF_YEAR) -> {
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
            }

            now.get(Calendar.YEAR) == messageTime.get(Calendar.YEAR) &&
                    now.get(Calendar.DAY_OF_YEAR) - messageTime.get(Calendar.DAY_OF_YEAR) == 1 -> {
                "어제"
            }

            now.get(Calendar.YEAR) == messageTime.get(Calendar.YEAR) -> {
                SimpleDateFormat("MM/dd", Locale.getDefault()).format(date)
            }

            else -> {
                SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()).format(date)
            }
        }
    } catch (e: Exception) {
        dateString
    }
}
