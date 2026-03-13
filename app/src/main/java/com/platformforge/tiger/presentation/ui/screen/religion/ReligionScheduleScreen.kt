package com.platformforge.tiger.presentation.ui.screen.religion

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.R
import com.platformforge.tiger.data.model.religion.ReligionOption
import com.platformforge.tiger.presentation.ui.components.Title
import com.platformforge.tiger.service.ReligionService
import kotlinx.coroutines.launch

@Composable
fun ReligionScheduleScreen(navController: NavHostController) {
    val debugMode = 0 // 0: 디버그 비활성화, 1: 디버그 활성화
    val TAG = "Religion"


    // 기본 종교 옵션
    val defaultReligionOptions = listOf(
        ReligionOption(id = "1", displayOrder = 1, useYn = true, value = "기 독 교"),
        ReligionOption(id = "2", displayOrder = 2, useYn = true, value = "천 주 교"),
        ReligionOption(id = "3", displayOrder = 3, useYn = true, value = "불    교"),
        ReligionOption(id = "4", displayOrder = 4, useYn = true, value = "원 불 교")
    )

    var reasonOptions by remember {
        mutableStateOf(defaultReligionOptions) }
    var selectedOption by remember { mutableStateOf<Int?>(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var debugInfo by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val religionService = remember { ReligionService() }

    LaunchedEffect(Unit) {
        coroutineScope.launch {
            try {
                Log.d(TAG, "Starting API call...")
                if (debugMode == 1) {
                    debugInfo = "API 호출 시작..."
                }

                // 로딩 인디케이터 테스트를 위한 지연
                if (debugMode == 1) {
                    kotlinx.coroutines.delay(3000)
                    debugInfo = "API 호출 중... (3초 대기)"
                }

                val response = religionService.getReligionOptions()

                if (response == null) {
                    if (debugMode == 1) {
                        debugInfo = "API 응답: null 또는 오류 - 기본값 사용"
                    }
                    errorMessage = "서버에서 데이터를 가져올 수 없어 기본 종교 목록을 표시합니다"
                    reasonOptions = defaultReligionOptions
                } else {
                    if (debugMode == 1) {
                        debugInfo = "API 응답: ${response.religions.size}개 옵션 수신"
                    }
                    reasonOptions = response.religions
                    errorMessage = null // API 성공 시 에러 메시지 초기화
                    Log.d(TAG, "Received ${response.religions.size} religion options")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading religion options", e)
                errorMessage = "네트워크 오류로 기본 종교 목록을 표시합니다: ${e.message}"
                reasonOptions = defaultReligionOptions // 오류 시에도 기본값 표시
                if (debugMode == 1) {
                    debugInfo = "오류 발생: ${e.localizedMessage}"
                }
            } finally {
                isLoading = false
            }
        }
    }

    // 1. Create a state for the ScalingLazyColumn.
    // This state will be used by both the Column and the ScreenScaffold.
    val scalingLazyListState = rememberScalingLazyListState()

    // 2. Use ScreenScaffold as the main layout for the screen.
    ScreenScaffold(
        scrollState = scalingLazyListState, // Pass the state here
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
    ) {
        // 4. Place the scrollable content (ScalingLazyColumn) inside the content lambda.
        Column(
            modifier = Modifier.fillMaxSize().padding(top = 12.dp, start = 12.dp, end = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Title(icon = R.drawable.religionicon, text = "일정 조회")

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (errorMessage != null && debugMode == 1) {
                Text(
                    text = errorMessage!!,
                    fontSize = 12.sp,
                    color = Color.Red,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(8.dp)
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth()
                    .background(color = Color(0xFFCCD5CE)
                        , shape = RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "2025년 00월 00일 (일)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.W600,
                        textAlign = TextAlign.Center,
                        color = Color(0xFF1C402A),
                    )
                    Text(
                        text = "기독교",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.W600,
                        textAlign = TextAlign.Center,
                        color = Color.Black,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp)
                    )
                    Text(
                        text = "논산 훈련소 충성 교회",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.W600,
                        textAlign = TextAlign.Center,
                        color = Color(0xFF1C402A),
                    )
                }
            }
        }
    }
}