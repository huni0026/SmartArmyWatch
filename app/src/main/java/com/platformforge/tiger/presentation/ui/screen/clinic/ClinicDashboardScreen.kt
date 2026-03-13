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
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import com.platformforge.tiger.R
import com.platformforge.tiger.data.model.clinic.MedicalApplicationResponse
import com.platformforge.tiger.network.ApiServiceProvider
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.MedicalApplicationCard
import com.platformforge.tiger.presentation.ui.components.Title
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun ClinicDashboardScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    ClinicDashboardScreen(navController)
}

@Composable
fun ClinicDashboardScreen(
    navController: NavHostController,
) {
    val TAG = "ClinicDashboard"
    val scalingLazyListState = rememberScalingLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val clinicService = remember { ApiServiceProvider.clinicService }

    var applications by remember { mutableStateOf<List<MedicalApplicationResponse>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // 진료 신청 목록 로드 함수
    fun loadApplications() {
        coroutineScope.launch {
            try {
                Log.d(TAG, "Loading medical applications...")
                isLoading = true
                errorMessage = null

                val result = clinicService.getAllMedicalApplications()
                applications = result
                Log.d(TAG, "Loaded ${applications.size} medical applications")

                if (applications.isEmpty()) {
                    Log.d(TAG, "No medical applications found")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading medical applications", e)
                errorMessage = "진료 일정을 불러오는데 실패했습니다."
            } finally {
                isLoading = false
            }
        }
    }

    // 초기 로드
    LaunchedEffect(Unit) {
        loadApplications()
    }

    ScreenScaffold (
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
        edgeButton = {
            EdgeButton(
                onClick = {
                    //huni navController.navigate("clinic_selection")
                    navController.navigate("home")
                },
            ) {
                EdgeButtonText("확인")
            }
        }
    ) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp),
            state = scalingLazyListState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Title(icon = R.drawable.clinicicon, text = "공지 사항")
            }

            // 로딩 중
            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            // 에러 발생
            else if (errorMessage != null) {
                item {
                    Text(
                        text = errorMessage ?: "오류가 발생했습니다.",
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            // 진료 신청 목록 표시
            else if (applications.isNotEmpty()) {
                items(applications.size) { index ->
                    val app = applications[index]
                    MedicalApplicationCard(
                        medicalKindName = app.medicalKindName,
                        statusName = app.statusName,
                        consultationNotes = app.consultationNotes,
                        applicationDt = parseDateTime(app.applicationDt),
                        approvalDt = app.approvalDt?.let { parseDateTime(it) },
                        approver = app.approver,
                        approvalNotes = app.approvalNotes
                    )
                }
            }
            // 진료 신청이 없는 경우
            else {
                item {
                    Text(
                        text = "진료 신청 내역이 없습니다.",
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    )
                }
            }

            item {}
        }
    }
}

/**
 * 날짜 문자열을 LocalDateTime으로 파싱
 * 지원 형식:
 * - "yyyy-MM-dd HH:mm:ss" (예: "2025-11-30 18:09:28")
 * - ISO 8601 (예: "2025-11-30T09:06:16.069Z")
 */
private fun parseDateTime(dateTimeString: String): LocalDateTime? {
    return try {
        // 공백 포함 형식 (yyyy-MM-dd HH:mm:ss)
        if (dateTimeString.contains(" ")) {
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            LocalDateTime.parse(dateTimeString, formatter)
        }
        // ISO 8601 형식
        else {
            val formatter = DateTimeFormatter.ISO_DATE_TIME
            LocalDateTime.parse(dateTimeString.replace("Z", ""), formatter)
        }
    } catch (e: Exception) {
        Log.e("ClinicDashboard", "Failed to parse datetime: $dateTimeString", e)
        null
    }
}
