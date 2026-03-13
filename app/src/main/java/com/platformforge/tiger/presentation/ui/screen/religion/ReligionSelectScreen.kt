package com.platformforge.tiger.presentation.ui.screen.religion

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.R
import com.platformforge.tiger.data.model.religion.ReligionOption
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.Title
import com.platformforge.tiger.service.ReligionService
import kotlinx.coroutines.launch

@Composable
fun ReligionSelectScreen(navController: NavHostController) {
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
        edgeButton = {
            // 3. Place the EdgeButton inside the edgeButton lambda.
            EdgeButton(
                onClick = {
                    // 선택된 종교를 네비게이션 argument로 전달
                    selectedOption?.let { index ->
                        if (index < reasonOptions.size) {
                            val selectedReligion = reasonOptions[index].value
                            Log.d(TAG, "Selected religion: $selectedReligion")
                            // URL 인코딩하여 전달
                            val encodedReligion = java.net.URLEncoder.encode(selectedReligion, "UTF-8")
                            navController.navigate("religion_confirm/$encodedReligion")
                        }
                    }
                },
                enabled = !isLoading && selectedOption != null
            ) {
                EdgeButtonText("선택")
            }
        }
    ) {
        // 4. Place the scrollable content (ScalingLazyColumn) inside the content lambda.
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp),
            state = scalingLazyListState,
            horizontalAlignment = Alignment.Start
        ) {
            item {
                Title(icon=R.drawable.religionicon, text = "종교 선택")
            }

            item {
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
            }

            item {
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .background(color = Color(0xFFCCD5CE)
                            , shape = RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center) {
                    Text(text = "신청 할 종교를 선택하세요.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.W600,
                        textAlign = TextAlign.Center,
                        color = Color.Black,
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 16.dp)
                    )
                }
            }

            items(reasonOptions.size) { index ->
                val option = reasonOptions[index]
                Button(
                    onClick = { selectedOption = index },
                    modifier = Modifier.fillMaxWidth().height(40.dp).padding(vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedOption == index) Color(0xFFFFFFFF) else Color(0xFF95A89A),
                        contentColor = if (selectedOption == index) Color(0xFF1C402A) else Color(0xFF597462)
                    )
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.value,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.W600,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}