package com.platformforge.tiger.presentation.ui.screen.interview

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.navigation.currentBackStackEntryAsState
import com.platformforge.tiger.R
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.StackedCardItem
import com.platformforge.tiger.presentation.ui.components.StackedCards
import com.platformforge.tiger.presentation.ui.components.Title

@Composable
fun InterviewDashboardScreen(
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

    ScreenScaffold (
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
        edgeButton = {
            EdgeButton(
                onClick = {
                    when (val action = uiState.edgeButtonState.action) {
                        is EdgeButtonAction.NavigateToReason -> {

                            navController.navigate("home")

                            // huni navController.navigate("interview_reason")
                        }
                        is EdgeButtonAction.None -> {
                            // Do nothing
                        }
                    }
                },
                enabled = uiState.edgeButtonState.isEnabled
            ) {
                EdgeButtonText(uiState.edgeButtonState.text)
            }
        }
    ) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp),
            state = scalingLazyListState,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            item {
                Title(icon = R.drawable.interviewicon, text = "상황 전파")
            }

            // 정기 면담 일정 (스택 카드)
            item {
                val plans = uiState.scheduleData?.interviewPlans ?: emptyList()
                val previewPlan = plans.firstOrNull()

                StackedCards(
                    title = "상시 상황 전파",
                    itemCount = plans.size,
                    previewItem = previewPlan?.let {
                        StackedCardItem(
                            id = it.id,
                            kindName = it.interviewKindName,
                            dateTime = it.interviewScheduleDateTime,
                            interviewerName = it.interviewName,
                            isConfirmed = false
                        )
                    },
                    onClick = {
                        if (plans.isNotEmpty()) {
                            navController.navigate("interview_plans")
                        }
                    },
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }

            // 요청 면담 일정 (스택 카드)
            item {
                val requests = uiState.scheduleData?.interviewRequests ?: emptyList()
                val previewRequest = requests.firstOrNull()

                StackedCards(
                    title = "비상 상황 전파",
                    itemCount = requests.size,
                    previewItem = previewRequest?.let {
                        StackedCardItem(
                            id = it.id,
                            kindName = it.interviewKindName,
                            dateTime = it.interviewScheduleDateTime ?: it.interviewRequestDate,
                            interviewerName = it.interviewName,
                            isConfirmed = !it.trnConfirmDt.isNullOrBlank()
                        )
                    },
                    onClick = {
                        if (requests.isNotEmpty()) {
                            navController.navigate("interview_requests")
                        }
                    },
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            item {}
        }
    }
}