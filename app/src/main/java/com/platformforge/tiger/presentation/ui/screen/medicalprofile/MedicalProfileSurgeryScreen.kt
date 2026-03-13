package com.platformforge.tiger.presentation.ui.screen.medicalprofile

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
import com.platformforge.tiger.presentation.ui.components.TigerToggleButton
import com.platformforge.tiger.presentation.ui.components.TigerChipInput
import com.platformforge.tiger.presentation.ui.components.Title
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * 수술/입원 여부 선택 타입
 */
enum class SurgerySelectionType {
    NONE,            // 없음
    HOSPITALIZATION, // 입원 있음
    SURGERY,         // 수술 있음
    BOTH             // 입원 + 수술 둘 다
}

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun MedicalProfileSurgeryScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    MedicalProfileSurgeryScreen(navController)
}

@Composable
fun MedicalProfileSurgeryScreen(navController: NavController) {
    val context = LocalContext.current
    val scalingLazyListState = rememberScalingLazyListState()

    // 없음 선택 여부
    var isNoneSelected by remember { mutableStateOf(false) }
    // 입원 선택 여부 및 사유
    var isHospitalizationSelected by remember { mutableStateOf(false) }
    var hospitalizationReason by remember { mutableStateOf("") }
    // 수술 선택 여부 및 사유
    var isSurgerySelected by remember { mutableStateOf(false) }
    var surgeryReason by remember { mutableStateOf("") }

    // 유효성 검사
    val isValid = when {
        isNoneSelected -> true
        isHospitalizationSelected && isSurgerySelected ->
            hospitalizationReason.length >= 2 && surgeryReason.length >= 2
        isHospitalizationSelected -> hospitalizationReason.length >= 2
        isSurgerySelected -> surgeryReason.length >= 2
        else -> false
    }

    // 버튼 활성화 여부
    val isNextEnabled = (isNoneSelected || isHospitalizationSelected || isSurgerySelected) && isValid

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
                            !isNoneSelected && !isHospitalizationSelected && !isSurgerySelected ->
                                "항목을 선택해주세요"
                            isHospitalizationSelected && hospitalizationReason.length < 2 ->
                                "입원 사유를 2글자 이상 입력해주세요"
                            isSurgerySelected && surgeryReason.length < 2 ->
                                "수술 사유를 2글자 이상 입력해주세요"
                            else -> return@EdgeButton
                        }
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        return@EdgeButton
                    }

                    // 다음 화면으로 데이터 전달
                    val encodedType = when {
                        isNoneSelected -> "NONE"
                        isHospitalizationSelected && isSurgerySelected -> "BOTH"
                        isHospitalizationSelected -> "HOSPITALIZATION"
                        isSurgerySelected -> "SURGERY"
                        else -> "NONE"
                    }
                    val encodedHospitalizationReason = URLEncoder.encode(hospitalizationReason.ifEmpty { "_" }, StandardCharsets.UTF_8.toString())
                    val encodedSurgeryReason = URLEncoder.encode(surgeryReason.ifEmpty { "_" }, StandardCharsets.UTF_8.toString())
                    navController.navigate("medicalprofile_hospitalvisit/$encodedType/$encodedHospitalizationReason/$encodedSurgeryReason")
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
                Title(icon = R.drawable.clinicicon, text = "입원/수술 여부")
            }

            item {
                Text(text = "입원 또는 수술을 한 적이 있는지 알려주세요.")
            }

            // 없음 버튼
            item {
                TigerToggleButton(
                    label = "없음",
                    checked = isNoneSelected,
                    onCheckedChange = {
                        isNoneSelected = !isNoneSelected
                        if (isNoneSelected) {
                            isHospitalizationSelected = false
                            isSurgerySelected = false
                            hospitalizationReason = ""
                            surgeryReason = ""
                        }
                    },
                )
            }

            // 입원 있음 버튼
            item {
                TigerToggleButton(
                    label = "입원 있음",
                    checked = isHospitalizationSelected,
                    onCheckedChange = {
                        isHospitalizationSelected = !isHospitalizationSelected
                        if (isHospitalizationSelected) {
                            isNoneSelected = false
                        } else {
                            hospitalizationReason = ""
                        }
                    },
                    modifier = Modifier.padding(vertical = 2.dp)
                        .fillMaxWidth(),
                )
            }

            // 입원 사유 입력
            if (isHospitalizationSelected) {
                item {
                    TigerChipInput(
                        remoteInputKey = "hospitalization_reason",
                        remoteInputLabel = "입원 사유를 입력하세요",
                        onValueChange = { hospitalizationReason = it },
                        enabled = true,
                        label = {
                            Text(
                                text = hospitalizationReason.ifEmpty { "입원 사유 입력" },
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

            // 수술 있음 버튼
            item {
                TigerToggleButton(
                    label = "수술 있음",
                    checked = isSurgerySelected,
                    onCheckedChange = {
                        isSurgerySelected = !isSurgerySelected
                        if (isSurgerySelected) {
                            isNoneSelected = false
                        } else {
                            surgeryReason = ""
                        }
                    },
                    modifier = Modifier.padding(vertical = 2.dp)
                        .fillMaxWidth(),
                )
            }

            // 수술 사유 입력
            if (isSurgerySelected) {
                item {
                    TigerChipInput(
                        remoteInputKey = "surgery_reason",
                        remoteInputLabel = "수술 사유를 입력하세요",
                        onValueChange = { surgeryReason = it },
                        enabled = true,
                        label = {
                            Text(
                                text = surgeryReason.ifEmpty { "수술 사유 입력" },
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (surgeryReason.isEmpty()) TigerColors.onPrimaryContainer
                                        else TigerColors.onPrimary,
                                textAlign = TextAlign.Center
                            )
                        },
                        modifier = Modifier.padding(vertical = 2.dp)
                            .fillMaxWidth(),
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
