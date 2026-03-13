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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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

@Composable
fun HealthResultScreen(
    navController: NavHostController,
    backStackEntry: NavBackStackEntry
) {
    val exerciseType = backStackEntry.arguments?.getString("type") ?: "running"
    val elapsedSeconds = backStackEntry.arguments?.getInt("time") ?: 0
    val scalingLazyListState = rememberScalingLazyListState()

    var count by remember { mutableStateOf(0) }
    var distance by remember { mutableStateOf("0.0") }
    var laps by remember { mutableStateOf(0) }

    val exerciseName = when (exerciseType) {
        "running" -> "뜀걸음"
        "situp" -> "윗몸일으키기"
        "pushup" -> "팔굽혀펴기"
        else -> "운동"
    }

    val timeString = formatTime(elapsedSeconds)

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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Title(icon = R.drawable.healthicon, text = "$exerciseName 결과")
            }

            // 소요 시간 표시
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerLow,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "소요 시간",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = timeString,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // 운동별 입력 필드
            when (exerciseType) {
                "running" -> {
                    // 거리 입력
                    item {
                        Text(
                            text = "거리 (km)",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerLow,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(12.dp)
                        ) {
                            BasicTextField(
                                value = distance,
                                onValueChange = { newValue ->
                                    // Allow only numbers and one decimal point
                                    if (newValue.matches(Regex("^\\d*\\.?\\d*$"))) {
                                        distance = newValue
                                    }
                                },
                                textStyle = TextStyle(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal
                                ),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // 바퀴수 입력 (선택사항)
                    item {
                        Text(
                            text = "바퀴수 (선택)",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    item {
                        CounterInput(
                            value = laps,
                            onIncrease = { laps++ },
                            onDecrease = { if (laps > 0) laps-- }
                        )
                    }
                }
                "situp", "pushup" -> {
                    // 개수 입력
                    item {
                        Text(
                            text = "개수",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    item {
                        CounterInput(
                            value = count,
                            onIncrease = { count++ },
                            onDecrease = { if (count > 0) count-- }
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }

            // 저장 버튼
            item {
                Button(
                    onClick = {
                        // TODO: 결과 저장 로직
                        navController.navigate("health_dashboard") {
                            popUpTo("health_dashboard") { inclusive = true }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TigerColors.background
                    ),
                    enabled = when (exerciseType) {
                        "running" -> distance.toFloatOrNull() ?: 0f > 0
                        else -> count > 0
                    }
                ) {
                    Text(
                        text = "저장",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // 취소 버튼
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

            item {}
        }
    }
}

@Composable
fun CounterInput(
    value: Int,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onDecrease,
            modifier = Modifier.size(40.dp),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = "감소",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        Box(
            modifier = Modifier
                .size(60.dp)
                .background(
                    TigerColors.secondary,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value.toString(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        IconButton(
            onClick = onIncrease,
            modifier = Modifier.size(40.dp),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "증가",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}