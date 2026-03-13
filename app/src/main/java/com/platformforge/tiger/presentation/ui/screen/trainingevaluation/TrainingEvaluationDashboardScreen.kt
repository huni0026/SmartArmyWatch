package com.platformforge.tiger.presentation.ui.screen.trainingevaluation

import android.util.Log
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.R
import com.platformforge.tiger.data.model.trainingevaluation.TrainingEvaluationResponse
import com.platformforge.tiger.network.ApiServiceProvider
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.StatusBadge
import com.platformforge.tiger.presentation.ui.components.Title
import com.platformforge.tiger.utils.DateTimeHelper
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun TrainingEvaluationDashboardScreen(navController: NavHostController) {
    var currentDate by remember { mutableStateOf(LocalDate.now()) }
    var trainingData by remember { mutableStateOf<TrainingEvaluationResponse?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val trainingService = remember { ApiServiceProvider.trainingEvaluationService }
    val scalingLazyListState = rememberScalingLazyListState()

    // 날짜 변경 시 데이터 로드
    LaunchedEffect(currentDate) {
        coroutineScope.launch {
            try {
                isLoading = true
                errorMessage = null

                val dateString = DateTimeHelper.formatDate(currentDate)
                Log.d("TrainingEvaluationDashboard", "Loading data for date: $dateString")

                val response = trainingService.getTrainingEvaluationList(dateString)

                if (response != null) {
                    trainingData = response
                    Log.d("TrainingEvaluationDashboard", "Data loaded: ${response.evaluationItems.size} items")
                } else {
                    errorMessage = "데이터를 불러올 수 없습니다"
                    Log.w("TrainingEvaluationDashboard", "No data received from API")
                }
            } catch (e: Exception) {
                Log.e("TrainingEvaluationDashboard", "Error loading data", e)
                errorMessage = "오류가 발생했습니다: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
        edgeButton = {
            EdgeButton(
                onClick = {
                    navController.popBackStack()
                }
            ) {
                EdgeButtonText("완료")
            }
        }
    ) {
        ScalingLazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp),
            state = scalingLazyListState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Title(icon = R.drawable.educationicon, text = "교육 훈련")
            }

            // 날짜 네비게이션
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            currentDate = currentDate.minusDays(1)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TigerColors.primary
                        ),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Text(
                            "◀"
                            , fontSize = 12.sp
                            , textAlign = TextAlign.Center)
                    }

                    Text(
                        text = DateTimeHelper.formatDate(currentDate),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.W500,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )

                    Button(
                        onClick = {
                            currentDate = currentDate.plusDays(1)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TigerColors.primary
                        ),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Text(
                            "▶"
                            , fontSize = 12.sp
                            , textAlign = TextAlign.Center)
                    }
                }
            }

            // 로딩 인디케이터
            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            // 에러 메시지
            errorMessage?.let { error ->
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.errorContainer,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Text(
                            text = error,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 데이터 표시
            trainingData?.let { data ->
                // 평가 항목들
                if (data.evaluationItems.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    TigerColors.primary,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "훈련 일정이 없습니다",
                                fontSize = 14.sp,
                                color = Color.Black,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    items(data.evaluationItems.size) { index ->
                        val item = data.evaluationItems[index]

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    TigerColors.primary,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${item.dailyOrder}교시",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.W500,
                                        color = Color.Black
                                    )

                                    StatusBadge(statusName = item.subjectResult)
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = item.subjectName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.W600,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }
            }

            // 하단 여백
            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
