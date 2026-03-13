package com.platformforge.tiger.presentation.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.*
import com.platformforge.tiger.data.model.beacon.BeaconData
import kotlin.math.roundToInt
import androidx.wear.compose.material3.Text

@Composable
fun BeaconScanScreen() {
    val scalingLazyListState = rememberScalingLazyListState()

    // BeaconScanService 비활성화됨 - 빈 상태 표시
    val scanState = com.platformforge.tiger.data.model.beacon.BeaconScanState()
    val orderedBeacons = emptyList<BeaconData>()

    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
    ) {
        ScalingLazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            state = scalingLazyListState,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                // 헤더
                Text(
                    text = "비콘 스캔",
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            item {
                // 스캔 상태 및 컨트롤
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.BluetoothDisabled,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier
                                .size(24.dp)
                                .padding(bottom = 8.dp)
                        )

                        Text(
                            text = "서비스 비활성화됨",
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        Text(
                            text = "${orderedBeacons.size}개 발견",
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Button(
                            onClick = { /* BeaconScanService 비활성화됨 */ },
                            modifier = Modifier.size(40.dp),
                            enabled = false,
                            colors = ButtonDefaults.buttonColors(
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "비활성화됨",
                                tint = Color.Gray,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // 오류 메시지
                scanState.error?.let { error ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                    ) {
                        Text(
                            text = error,
                            color = Color.Red,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // 비콘 목록
            items(orderedBeacons.size) { index ->
                BeaconItem(beacon = orderedBeacons[index])
            }
        }
    }
}

@Composable
fun BeaconItem(beacon: BeaconData) {
    val isSpecialDevice = beacon.deviceAddress.lowercase().replace(":", "") in listOf("fb142600013e", "fd6dac5dfcfe")
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (isSpecialDevice) Color.Blue.copy(alpha = 0.2f) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSpecialDevice) "⭐ ${beacon.deviceName ?: "특별 장치"}" else beacon.deviceName ?: "Unknown Device",
                        fontWeight = FontWeight.Medium,
                        color = if (isSpecialDevice) Color.Blue else Color.Unspecified,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Text(
                        text = beacon.deviceAddress,
                        color = if (isSpecialDevice) Color.Blue else Color.Unspecified,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
                // RSSI 인디케이터
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                beacon.rssi == 0 || beacon.rssi < -100 -> Color.Gray.copy(alpha = 0.3f)
                                beacon.rssi > -50 -> Color.Green.copy(alpha = 0.3f)
                                beacon.rssi > -70 -> Color.Yellow.copy(alpha = 0.3f)
                                else -> Color.Red.copy(alpha = 0.3f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (beacon.rssi == 0 || beacon.rssi < -100) "X" else "${beacon.rssi}",
                        fontSize = if (beacon.rssi == 0 || beacon.rssi < -100) 14.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = if (beacon.rssi == 0 || beacon.rssi < -100) Color.Gray else Color.Unspecified
                    )
                }
            }
            
            // iBeacon 정보
            if (beacon.uuid != null) {
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "UUID: ${beacon.uuid}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    beacon.major?.let {
                        Text(
                            text = "Major: $it",
                        )
                    }
                    
                    beacon.minor?.let {
                        Text(
                            text = "Minor: $it",
                        )
                    }
                }
                
                beacon.distance?.let { distance ->
                    Text(
                        text = "거리: ~${(distance * 100).roundToInt() / 100.0}m",
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}