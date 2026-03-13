package com.platformforge.tiger.presentation.ui.screen.medicalprofile

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import com.platformforge.tiger.network.RetrofitClient
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.TigerCheckboxButton
import com.platformforge.tiger.presentation.ui.components.Title
import com.platformforge.tiger.service.MedicalProfileApiService
import kotlinx.coroutines.launch


@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun MedicalProfileConsentScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    MedicalProfileConsentScreen(navController)
}

@Composable
fun MedicalProfileConsentScreen(navController: NavController) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scalingLazyListState = rememberScalingLazyListState()

    var consentHealthInfo by remember { mutableStateOf(false) }
    var consentDataStorage by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    val allRequiredConsentsChecked = consentHealthInfo && consentDataStorage

    // API 호출 함수
    suspend fun saveConsent(): Boolean {
        return try {
            val apiService = RetrofitClient.createService(MedicalProfileApiService::class.java)
            Log.d("MedicalProfile", "Saving consent...")

            val response = apiService.saveConsent()

            if (response.isSuccessful) {
                Log.d("MedicalProfile", "Consent saved successfully")
                true
            } else {
                Log.e("MedicalProfile", "Failed to save consent: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            Log.e("MedicalProfile", "Error saving consent", e)
            false
        }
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
                        isLoading = true
                        coroutineScope.launch {
                            val success = saveConsent()
                            isLoading = false

                            if (success) {
                                navController.navigate("home") {
                                    popUpTo(0)
                                }
                            } else {
                                Toast.makeText(context, "저장에 실패했습니다. 다시 시도해주세요.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = allRequiredConsentsChecked,
                ) {
                    EdgeButtonText("완료")
                }
            }
        ) {
        ScalingLazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp),
            state = scalingLazyListState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Title(icon = R.drawable.clinicicon, text = "개인정보 동의")
            }

            item {
                Text(
                    text = "의료 프로필 정보 수집 및 이용을 위해 동의가 필요합니다.",
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
            }

            item {
                TigerCheckboxButton(
                    checked = consentHealthInfo,
                    onCheckedChange = { consentHealthInfo = it },
                    label = "개인 건강 정보 수집 및 이용에 동의합니다",
                    enabled = true
                )
            }

            item {
                TigerCheckboxButton(
                    checked = consentDataStorage,
                    onCheckedChange = { consentDataStorage = it },
                    label = "의료 프로필 저장 및 활용에 동의합니다",
                    enabled = true
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }

            item {
                Text(
                    text = if (allRequiredConsentsChecked) "모든 필수 항목에 동의하셨습니다." else "필수 항목에 모두 동의해주세요.",
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
        }
    }
}
