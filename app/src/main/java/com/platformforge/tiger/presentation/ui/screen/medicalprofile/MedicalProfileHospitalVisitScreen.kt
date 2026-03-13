package com.platformforge.tiger.presentation.ui.screen.medicalprofile

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import com.platformforge.tiger.R
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.TigerChipInput
import com.platformforge.tiger.presentation.ui.components.TigerToggleButton
import com.platformforge.tiger.presentation.ui.components.Title
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * 외진 여부 선택 타입
 */
enum class HospitalVisitSelectionType {
    NONE,  // 없음
    YES    // 있음
}

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun MedicalProfileHospitalVisitScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    MedicalProfileHospitalVisitScreen(navController, "NONE", "", "")
}

@Composable
fun MedicalProfileHospitalVisitScreen(
    navController: NavController,
    surgeryType: String = "NONE",
    hospitalizationReason: String = "",
    surgeryReason: String = ""
) {
    val context = LocalContext.current
    val scalingLazyListState = rememberScalingLazyListState()

    // 이전 화면에서 전달받은 데이터 디코딩 ("_"는 빈 문자열로 처리)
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

    Log.d("MedicalProfile", "HospitalVisit - surgeryType: $surgeryType, hospitalizationReason: $decodedHospitalizationReason, surgeryReason: $decodedSurgeryReason")

    // 단일 선택 타입
    var selectionType by remember { mutableStateOf<HospitalVisitSelectionType?>(null) }
    // 외진 사유
    var reason by remember { mutableStateOf("") }

    // 유효성 검사
    val isValid = when (selectionType) {
        HospitalVisitSelectionType.NONE -> true
        HospitalVisitSelectionType.YES -> reason.length >= 2
        null -> false
    }

    // 버튼 활성화 여부
    val isNextEnabled = selectionType != null && isValid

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
                            !isValid -> "사유를 2글자 이상 입력해주세요"
                            else -> return@EdgeButton
                        }
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        return@EdgeButton
                    }

                    // 다음 화면으로 데이터 전달 (이전 화면 데이터 + 현재 화면 데이터)
                    val encodedSurgeryType = surgeryType
                    val encodedHospitalizationReason = URLEncoder.encode(decodedHospitalizationReason.ifEmpty { "_" }, StandardCharsets.UTF_8.toString())
                    val encodedSurgeryReason = URLEncoder.encode(decodedSurgeryReason.ifEmpty { "_" }, StandardCharsets.UTF_8.toString())
                    val encodedVisitType = selectionType?.name ?: "NONE"
                    val encodedVisitReason = URLEncoder.encode(reason.ifEmpty { "_" }, StandardCharsets.UTF_8.toString())

                    Log.d("MedicalProfile", "HospitalVisit -> Allergy: surgeryType=$encodedSurgeryType, hospitalizationReason=$encodedHospitalizationReason, surgeryReason=$encodedSurgeryReason, visitType=$encodedVisitType, visitReason=$encodedVisitReason")

                    navController.navigate("medicalprofile_allergy/$encodedSurgeryType/$encodedHospitalizationReason/$encodedSurgeryReason/$encodedVisitType/$encodedVisitReason")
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
                Title(icon = R.drawable.clinicicon, text = "동일 증상 외진")
            }

            item {
                Text(text = "동일 증상으로 병원을 방문한 적이 있는지 알려주세요.")
            }

            // 없음 버튼
            item {
                TigerToggleButton(
                    checked = selectionType == HospitalVisitSelectionType.NONE,
                    onCheckedChange = {
                        selectionType = HospitalVisitSelectionType.NONE
                        reason = ""
                    },
                    modifier = Modifier.fillMaxWidth().height(40.dp).padding(4.dp),
                    label = "없음"
                )
            }

            // 있음 버튼
            item {
                TigerToggleButton(
                    checked = selectionType == HospitalVisitSelectionType.YES,
                    onCheckedChange = {
                        selectionType = HospitalVisitSelectionType.YES
                    },
                    modifier = Modifier.fillMaxWidth().height(40.dp).padding(4.dp),
                    label = "있음"
                )
            }

            // 외진 사유 입력
            if (selectionType == HospitalVisitSelectionType.YES) {
                item {
                    TigerChipInput(
                        remoteInputKey = "hospital_visit_reason",
                        remoteInputLabel = "외진 사유를 입력하세요",
                        onValueChange = { reason = it },
                        enabled = true,
                        label = {
                            Text(
                                text = reason.ifEmpty { "외진 사유 입력" },
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (hospitalizationReason.isEmpty()) TigerColors.onPrimaryContainer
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
