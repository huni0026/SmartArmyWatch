package com.platformforge.tiger.presentation.ui.screen.medicalprofile

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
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
import com.platformforge.tiger.data.model.medicalprofile.HealthProfileRequest
import com.platformforge.tiger.network.RetrofitClient
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.TigerChipInput
import com.platformforge.tiger.presentation.ui.components.TigerToggleButton
import com.platformforge.tiger.presentation.ui.components.Title
import com.platformforge.tiger.service.MedicalProfileApiService
import kotlinx.coroutines.launch
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * 알러지 선택 타입
 */
enum class AllergySelectionType {
    NONE,  // 없음
    YES    // 있음
}

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun MedicalProfileAllergyScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    MedicalProfileAllergyScreen(navController)
}

@Composable
fun MedicalProfileAllergyScreen(
    navController: NavController,
    surgeryType: String = "NONE",
    hospitalizationReason: String = "_",
    surgeryReason: String = "_",
    visitType: String = "NONE",
    visitReason: String = "_"
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scalingLazyListState = rememberScalingLazyListState()

    // 이전 화면에서 전달받은 데이터 디코딩
    val decodedHospitalizationReason = remember {
        try {
            val decoded = URLDecoder.decode(hospitalizationReason, StandardCharsets.UTF_8.toString())
            if (decoded == "_") "" else decoded
        } catch (e: Exception) {
            if (hospitalizationReason == "_") "" else hospitalizationReason
        }
    }
    val decodedSurgeryReason = remember {
        try {
            val decoded = URLDecoder.decode(surgeryReason, StandardCharsets.UTF_8.toString())
            if (decoded == "_") "" else decoded
        } catch (e: Exception) {
            if (surgeryReason == "_") "" else surgeryReason
        }
    }
    val decodedVisitReason = remember {
        try {
            val decoded = URLDecoder.decode(visitReason, StandardCharsets.UTF_8.toString())
            if (decoded == "_") "" else decoded
        } catch (e: Exception) {
            if (visitReason == "_") "" else visitReason
        }
    }

    Log.d("MedicalProfile", "Allergy - surgeryType: $surgeryType, hospitalizationReason: $decodedHospitalizationReason, surgeryReason: $decodedSurgeryReason, visitType: $visitType, visitReason: $decodedVisitReason")

    // 알러지 선택 타입
    var selectionType by remember { mutableStateOf<AllergySelectionType?>(null) }
    // 알러지 내용
    var allergyDetail by remember { mutableStateOf("") }
    // 로딩 상태
    var isLoading by remember { mutableStateOf(false) }

    // 유효성 검사
    val isValid = when (selectionType) {
        AllergySelectionType.NONE -> true
        AllergySelectionType.YES -> allergyDetail.length >= 2
        null -> false
    }

    // 버튼 활성화 여부
    val isNextEnabled = selectionType != null && isValid && !isLoading

    // API 요청 데이터 생성 함수
    fun buildHealthProfileRequest(): HealthProfileRequest {
        // 입원 여부
        val hospitalizationValue = when {
            surgeryType == "NONE" -> "없음"
            surgeryType == "HOSPITALIZATION" || surgeryType == "BOTH" -> decodedHospitalizationReason.ifEmpty { "없음" }
            else -> "없음"
        }

        // 수술 여부
        val surgeryValue = when {
            surgeryType == "NONE" -> "없음"
            surgeryType == "SURGERY" || surgeryType == "BOTH" -> decodedSurgeryReason.ifEmpty { "없음" }
            else -> "없음"
        }

        // 동일증상외진
        val visitValue = when (visitType) {
            "NONE" -> "없음"
            "YES" -> decodedVisitReason.ifEmpty { "없음" }
            else -> "없음"
        }

        // 알러지
        val allergyValue = when (selectionType) {
            AllergySelectionType.NONE -> "없음"
            AllergySelectionType.YES -> allergyDetail
            null -> "없음"
        }

        return HealthProfileRequest(
            hospitalization = hospitalizationValue,
            surgery = surgeryValue,
            hospitalVisit = visitValue,
            allergy = allergyValue
        )
    }

    // API 호출 함수
    suspend fun saveHealthProfile(): Boolean {
        return try {
            val apiService = RetrofitClient.createService(MedicalProfileApiService::class.java)
            val request = buildHealthProfileRequest()

            Log.d("MedicalProfile", "Saving health profile: $request")

            val response = apiService.saveHealthProfile(request)

            if (response.isSuccessful) {
                Log.d("MedicalProfile", "Health profile saved successfully")
                true
            } else {
                Log.e("MedicalProfile", "Failed to save health profile: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            Log.e("MedicalProfile", "Error saving health profile", e)
            false
        }
    }

    if (isLoading) {
        // 로딩 인디케이터 표시
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    } else {
        ScreenScaffold(
            scrollState = scalingLazyListState,
            scrollIndicator = {
                ScrollIndicator(scalingLazyListState)
            },
            edgeButton = {
                EdgeButton(
                    onClick = {
                        if (!isNextEnabled) {
                            val message = when {
                                selectionType == null -> "항목을 선택해주세요"
                                !isValid -> "알러지 내용을 2글자 이상 입력해주세요"
                                else -> return@EdgeButton
                            }
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            return@EdgeButton
                        }

                        // API 호출
                        isLoading = true
                        coroutineScope.launch {
                            val success = saveHealthProfile()
                            isLoading = false

                            if (success) {
                                navController.navigate("medicalprofile_consent")
                            } else {
                                Toast.makeText(context, "저장에 실패했습니다. 다시 시도해주세요.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = isNextEnabled,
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
                    Title(icon = R.drawable.clinicicon, text = "알레르기")
                }

                item {
                    Text(text = "알레르기 증상이 있는지 알려주세요.")
                }

                // 없음 버튼
                item {
                    TigerToggleButton(
                        checked = selectionType == AllergySelectionType.NONE,
                        onCheckedChange = {
                            selectionType = AllergySelectionType.NONE
                            allergyDetail = ""
                        },
                        modifier = Modifier.fillMaxWidth().height(40.dp).padding(4.dp),
                        label = "없음"
                    )
                }

                // 있음 버튼
                item {
                    TigerToggleButton(
                        checked = selectionType == AllergySelectionType.YES,
                        onCheckedChange = {
                            selectionType = AllergySelectionType.YES
                        },
                        modifier = Modifier.fillMaxWidth().height(40.dp).padding(4.dp),
                        label = "있음"
                    )
                }

                // 알러지 입력
                if (selectionType == AllergySelectionType.YES) {
                    item {
                        TigerChipInput(
                            remoteInputKey = "allergy_detail",
                            remoteInputLabel = "어떤 알레르기가 있는지 입력하세요.",
                            onValueChange = { allergyDetail = it },
                            enabled = true,
                            label = {
                                Text(
                                    text = allergyDetail.ifEmpty { "알레르기 입력" },
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (allergyDetail.isEmpty()) TigerColors.onPrimaryContainer
                                            else TigerColors.onPrimary,
                                    textAlign = TextAlign.Center
                                )
                            },
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
