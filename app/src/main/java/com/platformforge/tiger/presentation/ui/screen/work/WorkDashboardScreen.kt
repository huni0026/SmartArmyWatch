package com.platformforge.tiger.presentation.ui.screen.work

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.Text
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import com.platformforge.tiger.R
import com.platformforge.tiger.manager.AuthManager
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.presentation.ui.components.DutyScheduleSection
import com.platformforge.tiger.presentation.ui.components.Title

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun WorkDashboardScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    WorkDashboardScreen(navController)
}

@Composable
fun WorkDashboardScreen(
    navController: NavHostController,
    viewModel: WorkDashboardViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val authState by AuthManager.authState.collectAsState()
    val myHunNo = authState.hunNo
    val scalingLazyListState = rememberScalingLazyListState()

    // 화면 진입 시 데이터 로드
    LaunchedEffect(Unit) {
        viewModel.loadDutySchedule()
    }

    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
    ) {
        ScalingLazyColumn(
            state = scalingLazyListState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 16.dp)
        ) {
            // 타이틀
            item {
                Title(icon = R.drawable.workicon, text = "근무 일정")
            }

            // 로딩 상태
            if (uiState.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            // 에러 상태
            if (uiState.errorMessage != null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .background(
                                color = Color(0xFFFFEBEE),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            text = uiState.errorMessage ?: "오류 발생",
                            color = Color(0xFFC62828),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 데이터 표시
            val schedule = uiState.dutySchedule
            if (schedule != null && !uiState.isLoading) {
                // 나의 근무 (강조)
                if (schedule.currentDuty != null) {
                    DutyScheduleSection(
                        startTime = schedule.currentDuty.startTime,
                        endTime = schedule.currentDuty.endTime,
                        members = schedule.currentDuty.coWorkers,
                        myHunNo = myHunNo,
                        isHighlighted = true
                    )
                }

                // 다음 근무 섹션
                if (schedule.nextDuty != null) {
                    DutyScheduleSection(
                        startTime = schedule.nextDuty.startTime,
                        endTime = schedule.nextDuty.endTime,
                        members = schedule.nextDuty.members,
                        myHunNo = myHunNo,
                        isHighlighted = false
                    )
                }

                // 데이터가 하나도 없을 경우
                if (schedule.currentDuty == null && schedule.nextDuty == null) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "근무 일정이 없습니다.",
                                color = TigerColors.onPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
