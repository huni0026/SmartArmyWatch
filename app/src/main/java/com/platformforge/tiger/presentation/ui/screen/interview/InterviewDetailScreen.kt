package com.platformforge.tiger.presentation.ui.screen.interview

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import androidx.wear.compose.navigation.currentBackStackEntryAsState
import com.platformforge.tiger.R
import com.platformforge.tiger.data.model.interview.InterviewPlan
import com.platformforge.tiger.data.model.interview.InterviewRequest
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.Title
import java.time.format.DateTimeFormatter

/**
 * 정기 면담 상세 목록 화면
 */
@Composable
fun InterviewPlansScreen(
    navController: NavHostController,
    viewModel: InterviewDashboardViewModel = viewModel()
) {
    val scalingLazyListState = rememberScalingLazyListState()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val backStackEntry = navController.currentBackStackEntryAsState()

    LaunchedEffect(backStackEntry.value) {
        viewModel.loadInterviewData()
    }

    // 에러 메시지 Toast 표시
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearErrorMessage()
        }
    }

    // 성공 메시지 Toast 표시
    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearSuccessMessage()
        }
    }

    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
        edgeButton = {
            EdgeButton(
                onClick = { navController.popBackStack() }
            ) {
                EdgeButtonText("뒤로")
            }
        }
    ) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp),
            state = scalingLazyListState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Title(icon = R.drawable.interviewicon, text = "정기 면담")
            }

            val plans = uiState.scheduleData?.interviewPlans ?: emptyList()

            if (uiState.isLoading) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (plans.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "일정이 없습니다",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                }
            } else {
                items(plans.size) { index ->
                    val plan = plans[index]
                    InterviewPlanCard(plan = plan)
                }
            }

            item {}
        }
    }
}

/**
 * 요청 면담 상세 목록 화면
 */
@Composable
fun InterviewRequestsScreen(
    navController: NavHostController,
    viewModel: InterviewDashboardViewModel = viewModel()
) {
    val scalingLazyListState = rememberScalingLazyListState()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val backStackEntry = navController.currentBackStackEntryAsState()

    LaunchedEffect(backStackEntry.value) {
        viewModel.loadInterviewData()
    }

    // 에러 메시지 Toast 표시
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearErrorMessage()
        }
    }

    // 성공 메시지 Toast 표시
    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearSuccessMessage()
        }
    }

    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
        edgeButton = {
            EdgeButton(
                onClick = { navController.popBackStack() }
            ) {
                EdgeButtonText("뒤로")
            }
        }
    ) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp),
            state = scalingLazyListState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Title(icon = R.drawable.interviewicon, text = "요청 면담")
            }

            val requests = uiState.scheduleData?.interviewRequests ?: emptyList()

            if (uiState.isLoading) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (requests.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "요청이 없습니다",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                }
            } else {
                items(requests.size) { index ->
                    val request = requests[index]
                    InterviewRequestCard(
                        request = request,
                        onConfirmClick = {
                            viewModel.confirmInterviewRequest(request.id)
                        },
                        isConfirming = uiState.isConfirmingRequest
                    )
                }
            }

            item {}
        }
    }
}

/**
 * 정기 면담 카드
 */
@Composable
private fun InterviewPlanCard(
    plan: InterviewPlan
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TigerColors.primary)
            .padding(12.dp)
    ) {
        Column {
            // 면담 종류
            Text(
                text = plan.interviewKindName,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TigerColors.onPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            // 일시
            Text(
                text = "일시: ${formatDateTime(plan.interviewScheduleDateTime)}",
                fontSize = 12.sp,
                color = TigerColors.onPrimary
            )

            // 면담자
            Text(
                text = "면담자: ${plan.interviewName}",
                fontSize = 12.sp,
                color = TigerColors.onPrimary,
                modifier = Modifier.padding(top = 2.dp)
            )

            // 장소
            plan.interviewLocation?.let { location ->
                Text(
                    text = "장소: $location",
                    fontSize = 12.sp,
                    color = TigerColors.onPrimary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

/**
 * 요청 면담 카드
 */
@Composable
private fun InterviewRequestCard(
    request: InterviewRequest,
    onConfirmClick: () -> Unit,
    isConfirming: Boolean
) {
    val isConfirmed = !request.trnConfirmDt.isNullOrBlank()
    val hasSchedule = request.interviewScheduleDateTime != null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TigerColors.primary)
            .padding(12.dp)
    ) {
        Column {
            // 면담 종류
            Text(
                text = request.interviewKindName,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TigerColors.onPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            // 요청 일시
            Text(
                text = "요청: ${formatDateTime(request.interviewRequestDate)}",
                fontSize = 12.sp,
                color = TigerColors.onPrimary
            )

            // 확정 일시
            if (hasSchedule) {
                Text(
                    text = "일시: ${formatDateTime(request.interviewScheduleDateTime!!)}",
                    fontSize = 12.sp,
                    color = TigerColors.onPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )

                // 면담자
                request.interviewName?.let { name ->
                    Text(
                        text = "면담자: $name",
                        fontSize = 12.sp,
                        color = TigerColors.onPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                // 장소
                request.interviewLocation?.let { location ->
                    Text(
                        text = "장소: $location",
                        fontSize = 12.sp,
                        color = TigerColors.onPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                // 확인 버튼
                if (isConfirmed) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "✓ 확인됨",
                        fontSize = 12.sp,
                        color = TigerColors.onPrimary
                    )
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onConfirmClick,
                        enabled = !isConfirming,
                        modifier = Modifier.fillMaxWidth().height(32.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TigerColors.onPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        if (isConfirming) {
                            CircularProgressIndicator(
                                modifier = Modifier.height(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "확인",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "일정 확정 대기 중",
                    fontSize = 12.sp,
                    color = TigerColors.onPrimaryContainer,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

private fun formatDateTime(dateTime: java.time.LocalDateTime): String {
    val formatter = DateTimeFormatter.ofPattern("MM/dd HH:mm")
    return dateTime.format(formatter)
}
