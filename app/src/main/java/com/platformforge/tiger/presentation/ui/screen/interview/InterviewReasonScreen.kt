package com.platformforge.tiger.presentation.ui.screen.interview

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.navOptions
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.R
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.Title
import kotlinx.coroutines.launch

@Composable
fun InterviewReasonScreen(
    navController: NavHostController,
    viewModel: InterviewReasonViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()

    // 초기 데이터 로드
    LaunchedEffect(Unit) {
        viewModel.loadReasonOptions()
    }

    // 에러 메시지 Toast 표시
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearErrorMessage()
        }
    }

    // ScalingLazyColumn 상태
    val scalingLazyListState = rememberScalingLazyListState()

    // ScreenScaffold 레이아웃
    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
        edgeButton = {
            EdgeButton(
                onClick = {
                    coroutineScope.launch {
                        viewModel.sendInterviewRequest().collect { result ->
                            when (result) {
                                is RequestResult.Success -> {
                                    Toast.makeText(context, "면담 요청이 완료되었습니다", Toast.LENGTH_SHORT).show()
                                    navController.navigate("interview_dashboard", navOptions {
                                        popUpTo("interview_reason") { inclusive = true }
                                    })
                                }
                                is RequestResult.Error -> {
                                    Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                                }
                                is RequestResult.ValidationError -> {
                                    Toast.makeText(context, "면담 사유를 선택해주세요", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                },
                enabled = uiState.edgeButtonState.isEnabled
            ) {
                EdgeButtonText(uiState.edgeButtonState.text)
            }
        }
    ) {
        // ScalingLazyColumn 콘텐츠
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp),
            state = scalingLazyListState,
            horizontalAlignment = Alignment.Start
        ) {
            item {
                Title(icon = R.drawable.interviewicon, text = "면담")
            }

            item {
                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (uiState.errorMessage != null) {
                    Text(
                        text = uiState.errorMessage!!,
                        fontSize = 12.sp,
                        color = Color.Red,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    )
                } else {
                    Text(
                        text = "면담 사유를 선택하세요.",
                        fontSize = 14.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    )
                }
            }

            when {
                uiState.reasonOptions.isNotEmpty() -> {
                    items(uiState.reasonOptions.size) { index ->
                        val option = uiState.reasonOptions[index]
                        val isSelected = uiState.selectedReasonIndex == index

                        Card(
                            onClick = { viewModel.selectReason(index) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            colors = androidx.wear.compose.material3.CardDefaults.cardColors(
                                containerColor = if (isSelected) Color(0xFFFFFFFF) else Color(0xFF95A89A),
                                contentColor = if (isSelected) Color(0xFF1C402A) else Color(0xFF597462)
                            )
                        ) {
                            Text(
                                text = option.codeName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.W600,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                color = if (isSelected) Color(0xFF1C402A) else Color(0xFF597462)
                            )
                        }
                    }
                }
                !uiState.reasonOptions.isNotEmpty() -> {
                    item {
                        Text(
                            text = "데이터가 없습니다",
                            fontSize = 12.sp,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}