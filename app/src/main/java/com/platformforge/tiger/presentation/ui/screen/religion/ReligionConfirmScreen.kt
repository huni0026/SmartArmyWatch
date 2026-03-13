package com.platformforge.tiger.presentation.ui.screen.religion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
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
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.R
import com.platformforge.tiger.presentation.ui.components.Title
import com.platformforge.tiger.service.ReligionService

@Composable
fun ReligionConfirmScreen(
    navController: NavHostController,
    selectedReligion: String = "종교"
) {
    val debugMode = 0 // 0: 디버그 비활성화, 1: 디버그 활성화
    val TAG = "Religion"

    // URL 디코딩 및 공백 제거
    val decodedReligion = java.net.URLDecoder.decode(selectedReligion, "UTF-8").replace(" ", "")

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var debugInfo by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val religionService = remember { ReligionService() }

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
            modifier = Modifier.fillMaxSize().padding(top = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Title(icon=R.drawable.religionicon, text = "종교 선택")

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center) {
                Text(text = "'$decodedReligion' 종교활동\n신청을 하시겠습니까?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.W600,
                    textAlign = TextAlign.Center,
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                // 확인 버튼 (O)
                Button(
                    onClick = {
                        // 종교 활동 신청 처리
                        navController.popBackStack("religion_dashboard", inclusive = false)
                    },
                    modifier = Modifier
                        .width(90.dp)
                        .height(70.dp)
                        .padding(start = 30.dp, end = 2.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFFFFF),
                        contentColor = Color(0xFF1C402A)
                    ),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "확인",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // 취소 버튼 (X)
                Button(
                    onClick = {
                        navController.popBackStack()
                    },
                    modifier = Modifier
                        .width(90.dp)
                        .height(70.dp)
                        .padding(start = 2.dp, end = 30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF95A89A),
                        contentColor = Color(0xFF2A5034)
                    ),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "취소",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}