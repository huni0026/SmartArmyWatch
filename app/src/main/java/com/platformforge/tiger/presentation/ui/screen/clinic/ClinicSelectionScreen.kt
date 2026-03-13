package com.platformforge.tiger.presentation.ui.screen.clinic

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import androidx.wear.compose.navigation.currentBackStackEntryAsState
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import com.platformforge.tiger.R
import com.platformforge.tiger.data.model.clinic.MedicalKind
import com.platformforge.tiger.network.ApiServiceProvider
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.TigerToggleButton
import com.platformforge.tiger.presentation.ui.components.Title
import kotlinx.coroutines.launch

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun ClinicSelectionScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    ClinicSelectionScreen(navController)
}

@Composable
fun ClinicSelectionScreen(
    navController: NavHostController,
) {
    // 목업 데이터 주석 처리 - API에서 가져옴
    // val clinicItems = listOf(
    //     "두통", "가슴 통증", "호흡 곤란", "어지럼증", "메스꺼움", "구토", "복통", "설사", "기침", "가래", "콧물"
    //     , "코막힘", "목 통증", "발열", "오한", "근육통"
    // )

    var medicalKinds by remember { mutableStateOf<List<MedicalKind>>(emptyList()) }
    var selectedItems by remember { mutableStateOf<Int?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scalingLazyListState = rememberScalingLazyListState()
    val backStackEntry = navController.currentBackStackEntryAsState()
    val coroutineScope = rememberCoroutineScope()
    val clinicService = remember { ApiServiceProvider.clinicService }

    // API 호출
    LaunchedEffect(Unit) {
        coroutineScope.launch {
            try {
                isLoading = true
                errorMessage = null
                val kinds = clinicService.getMedicalKinds()

                if (kinds.isEmpty()) {
                    errorMessage = "진료 종류를 가져올 수 없습니다"
                } else {
                    medicalKinds = kinds
                }
            } catch (e: Exception) {
                Log.e("ClinicSelectionScreen", "Error loading medical kinds", e)
                errorMessage = "네트워크 오류: ${e.message}"
            } finally {
                isLoading = false
            }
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
                    selectedItems?.let { index ->
                        val medicalKindId = medicalKinds[index].id
                        navController.navigate("clinic_symptom/$medicalKindId")
                    }
                },
                enabled = selectedItems != null && !isLoading
            ) {
                EdgeButtonText("다음")
            }
        }
    ) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp),
            state = scalingLazyListState,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            item {
                Title(icon = R.drawable.clinicicon, text = "진료")
            }

            // 로딩 상태
            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            // 에러 상태
            if (errorMessage != null) {
                item {
                    Text(
                        text = errorMessage ?: "",
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        textAlign = TextAlign.Center,
                        color = Color.Red,
                        fontSize = 14.sp
                    )
                }
            }

            // 데이터 로드 완료
            if (!isLoading && errorMessage == null) {
                items(medicalKinds.size) { index ->
                    TigerToggleButton (
                        checked = selectedItems == index,
                        onCheckedChange = { isChecked ->
                            selectedItems = if (isChecked) {
                                index
                            } else {
                                index
                            }
                        },
                        modifier = Modifier.padding(vertical = 2.dp)
                            .fillMaxWidth(),
                        label = medicalKinds[index].codeName
                    )
                }
            }

            item {}
        }
    }
}