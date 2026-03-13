package com.platformforge.tiger.presentation.ui.screen.clinic

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.navOptions
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import com.platformforge.tiger.R
import com.platformforge.tiger.network.ApiServiceProvider
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.TigerChipInput
import com.platformforge.tiger.presentation.ui.components.TigerToggleButton
import com.platformforge.tiger.presentation.ui.components.Title
import kotlinx.coroutines.launch

private const val TAG = "ClinicSymptomInputScreen"
private const val OTHER_SYMPTOM = "기타"

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun ClinicSymptomInputScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    ClinicSymptomInputScreen(navController, medicalKindId = 1)
}

@Composable
fun ClinicSymptomInputScreen(
    navController: NavController,
    medicalKindId: Int
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val clinicService = remember { ApiServiceProvider.clinicService }
    val scalingLazyListState = rememberScalingLazyListState()

    // 증상 목록
    var symptoms by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }

    // 선택된 증상들 (다중 선택)
    var selectedSymptoms by remember { mutableStateOf<Set<String>>(emptySet()) }

    // 기타 증상 텍스트
    var otherSymptomText by remember { mutableStateOf("") }

    // 기타가 선택되었는지 확인
    val isOtherSelected = selectedSymptoms.contains(OTHER_SYMPTOM)

    // 제출 가능 여부
    val canSubmit = selectedSymptoms.isNotEmpty() &&
            (!isOtherSelected || otherSymptomText.isNotBlank()) &&
            !isSubmitting

    // 화면 진입 시 증상 목록 로드
    LaunchedEffect(Unit) {
        try {
            val loadedSymptoms = clinicService.getSymptoms()
            // "기타"를 마지막에 추가
            symptoms = loadedSymptoms + OTHER_SYMPTOM
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load symptoms", e)
            Toast.makeText(context, "증상 목록을 불러오지 못했습니다", Toast.LENGTH_SHORT).show()
        } finally {
            isLoading = false
        }
    }

    // consultationNotes 생성 함수
    fun buildConsultationNotes(): String {
        val selectedList = selectedSymptoms.toMutableList()
        // "기타"를 제거하고 실제 텍스트로 대체
        if (isOtherSelected && otherSymptomText.isNotBlank()) {
            selectedList.remove(OTHER_SYMPTOM)
            selectedList.add(otherSymptomText)
        }
        return selectedList.joinToString(", ")
    }

    if (isLoading) {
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
                        coroutineScope.launch {
                            isSubmitting = true
                            try {
                                val consultationNotes = buildConsultationNotes()
                                val response = clinicService.postMedicalApplication(
                                    medicalKind = medicalKindId,
                                    consultationNotes = consultationNotes
                                )

                                if (response != null) {
                                    Toast.makeText(context, "진료가 신청되었습니다", Toast.LENGTH_SHORT).show()
                                    navController.navigate("home", navOptions {
                                        popUpTo("clinic_guide") { inclusive = true }
                                    })
                                } else {
                                    Log.e(TAG, "Failed to submit application")
                                    Toast.makeText(context, "진료 신청에 실패했습니다", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "Exception during submission", e)
                                Toast.makeText(context, "오류가 발생했습니다: ${e.message}", Toast.LENGTH_SHORT).show()
                            } finally {
                                isSubmitting = false
                            }
                        }
                    },
                    enabled = canSubmit
                ) {
                    EdgeButtonText("완료")
                }
            }
        ) {
            ScalingLazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                state = scalingLazyListState,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    Title(icon = R.drawable.clinicicon, text = "증상 선택")
                }

                item {
                    Text(
                        text = "해당되는 증상을 모두 선택하세요",
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 증상 목록
                items(symptoms) { symptom ->
                    val isChecked = selectedSymptoms.contains(symptom)
                    TigerToggleButton(
                        checked = isChecked,
                        onCheckedChange = { checked ->
                            selectedSymptoms = if (checked) {
                                selectedSymptoms + symptom
                            } else {
                                selectedSymptoms - symptom
                            }
                            // 기타 선택 해제 시 텍스트도 초기화
                            if (symptom == OTHER_SYMPTOM && !checked) {
                                otherSymptomText = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .padding(vertical = 1.dp),
                        label = symptom
                    )
                }

                // 기타 선택 시 텍스트 입력
                if (isOtherSelected) {
                    item {
                        TigerChipInput(
                            remoteInputKey = "other_symptom",
                            remoteInputLabel = "기타 증상을 입력하세요",
                            onValueChange = { otherSymptomText = it },
                            enabled = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(
                                    text = otherSymptomText.ifEmpty { "기타 증상 입력" },
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (otherSymptomText.isEmpty()) TigerColors.onPrimaryContainer
                                    else TigerColors.onPrimary,
                                    textAlign = TextAlign.Center
                                )
                            },
                        )
                    }
                }

                item { }
            }
        }
    }
}
