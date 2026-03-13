package com.platformforge.tiger.presentation.ui.screen.health

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.R
import com.platformforge.tiger.presentation.ui.components.Title
import com.platformforge.tiger.presentation.theme.TigerColors
import kotlinx.coroutines.delay

enum class TimerState {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED
}

@Composable
fun HealthTimerScreen(
    navController: NavHostController,
    backStackEntry: NavBackStackEntry
) {
    val exerciseType = backStackEntry.arguments?.getString("type") ?: "running"
    val scalingLazyListState = rememberScalingLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var timerState by remember { mutableStateOf(TimerState.IDLE) }
    var elapsedSeconds by remember { mutableStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }

    val exerciseName = when (exerciseType) {
        "running" -> "뜀걸음"
        "situp" -> "윗몸일으키기"
        "pushup" -> "팔굽혀펴기"
        else -> "운동"
    }

    // Timer logic
    LaunchedEffect(timerState) {
        when (timerState) {
            TimerState.RUNNING -> {
                while (timerState == TimerState.RUNNING) {
                    delay(1000)
                    elapsedSeconds++
                }
            }
            else -> {}
        }
    }

    // Clean up timer when leaving screen
    DisposableEffect(Unit) {
        onDispose {
            timerState = TimerState.IDLE
        }
    }

    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        }
    ) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp),
            state = scalingLazyListState,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            item {
                Title(icon = R.drawable.healthicon, text = exerciseName)
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Timer display
            item {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(
                            when (timerState) {
                                TimerState.RUNNING -> TigerColors.background
                                TimerState.PAUSED -> TigerColors.secondary
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = formatTime(elapsedSeconds),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (timerState == TimerState.IDLE)
                                MaterialTheme.colorScheme.onSurface
                            else
                                Color.White
                        )
                        if (timerState != TimerState.IDLE) {
                            Text(
                                text = when (timerState) {
                                    TimerState.RUNNING -> "진행중"
                                    TimerState.PAUSED -> "일시정지"
                                    TimerState.COMPLETED -> "완료"
                                    else -> ""
                                },
                                fontSize = 12.sp,
                                color = if (timerState == TimerState.IDLE)
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                else
                                    Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Control buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    when (timerState) {
                        TimerState.IDLE -> {
                            // Start button
                            IconButton(
                                onClick = { timerState = TimerState.RUNNING },
                                modifier = Modifier.size(48.dp),
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = TigerColors.background
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "시작",
                                    tint = Color.White
                                )
                            }
                        }
                        TimerState.RUNNING -> {
                            // Pause button
                            IconButton(
                                onClick = { timerState = TimerState.PAUSED },
                                modifier = Modifier.size(48.dp),
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = TigerColors.secondary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Pause,
                                    contentDescription = "일시정지",
                                    tint = Color.White
                                )
                            }
                            // Stop button
                            IconButton(
                                onClick = { timerState = TimerState.COMPLETED },
                                modifier = Modifier.size(48.dp),
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = Color.Red
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = "정지",
                                    tint = Color.White
                                )
                            }
                        }
                        TimerState.PAUSED -> {
                            // Resume button
                            IconButton(
                                onClick = { timerState = TimerState.RUNNING },
                                modifier = Modifier.size(48.dp),
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = TigerColors.background
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "계속",
                                    tint = Color.White
                                )
                            }
                            // Stop button
                            IconButton(
                                onClick = { timerState = TimerState.COMPLETED },
                                modifier = Modifier.size(48.dp),
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = Color.Red
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = "정지",
                                    tint = Color.White
                                )
                            }
                        }
                        TimerState.COMPLETED -> {}
                    }
                }
            }

            // Complete button
            if (timerState == TimerState.COMPLETED && elapsedSeconds > 0) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
                item {
                    Button(
                        onClick = {
                            navController.navigate("health_result?type=$exerciseType&time=$elapsedSeconds")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TigerColors.background
                        )
                    ) {
                        Text(
                            text = "결과 입력",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            // Cancel button
            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
            item {
                Button(
                    onClick = { navController.popBackStack() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Text(
                        text = "취소",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

fun formatTime(seconds: Int): String {
    val minutes = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", minutes, secs)
}