package com.platformforge.tiger.presentation.ui.screen.auth

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.wear.compose.material.Text
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import com.platformforge.tiger.manager.AuthManager
import com.platformforge.tiger.network.RetrofitClient

import com.platformforge.tiger.encryption.EncryptionManager
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.presentation.ui.components.TigerBackground
import com.platformforge.tiger.service.ProfileApiService

private const val TAG = "StartupCheckScreen"

@Composable
fun StartupCheckScreen(navController: NavHostController) {
    var statusText by remember { mutableStateOf("확인 중...") }

    LaunchedEffect(Unit) {
        val authState = AuthManager.authState.value

        // 로그인 상태 확인
        if (!authState.isLoggedIn || authState.accessToken.isNullOrEmpty()) {
            Log.d(TAG, "Not logged in, navigating to auth")
            navController.navigate("auth") {
                popUpTo("startup_check") { inclusive = true }
            }
            return@LaunchedEffect
        }

        // KCMVP 세션 초기화 대기 (암호화 통신 준비)
        Log.d(TAG, "Waiting for KCMVP session...")
        statusText = "보안 연결 중..."
        val kcmvpReady = EncryptionManager.awaitInitialized(timeoutMs = 3000L)
        if (kcmvpReady) {
            Log.d(TAG, "KCMVP session ready")
        } else {
            Log.w(TAG, "KCMVP session not ready, proceeding without encryption")
        }

        // 로그인 상태 - profile API 호출
        Log.d(TAG, "Logged in, checking profile status...")
        statusText = "프로필 확인 중..."

        try {
            val profileService = RetrofitClient.createService(ProfileApiService::class.java)
            val response = profileService.getProfile()

            if (response.isSuccessful) {
                val profile = response.body()
                val infoStatus = profile?.infoStatus ?: ""
                Log.d(TAG, "Profile infoStatus: $infoStatus")

                if (infoStatus == "COMPLETED") {
                    Log.d(TAG, "Profile completed, navigating to home")
                    navController.navigate("home") {
                        popUpTo("startup_check") { inclusive = true }
                    }
                } else {
                    Log.d(TAG, "Profile not completed ($infoStatus), navigating to medical profile")
                    navController.navigate("medicalprofile_surgery") {
                        popUpTo("startup_check") { inclusive = true }
                    }
                }
            } else {
                Log.e(TAG, "Profile API failed: ${response.code()}")
                // API 실패 시 의료 프로필로 이동 (안전하게)
                navController.navigate("medicalprofile_surgery") {
                    popUpTo("startup_check") { inclusive = true }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Profile API exception: ${e.message}", e)
            // 예외 발생 시 의료 프로필로 이동 (안전하게)
            navController.navigate("medicalprofile_surgery") {
                popUpTo("startup_check") { inclusive = true }
            }
        }
    }

    // 로딩 UI
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TigerBackground()

        CircularProgressIndicator(
            modifier = Modifier.size(40.dp),
            strokeWidth = 4.dp,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = statusText,
            fontSize = 14.sp,
            color = TigerColors.onSecondary
        )
    }
}
