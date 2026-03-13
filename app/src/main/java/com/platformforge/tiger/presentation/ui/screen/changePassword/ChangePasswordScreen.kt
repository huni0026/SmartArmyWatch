package com.platformforge.tiger.presentation.ui.screen.changePassword

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import com.platformforge.tiger.R
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.presentation.ui.components.TigerBackground
import com.platformforge.tiger.presentation.ui.components.TigerChipInput
import com.platformforge.tiger.presentation.ui.components.TigerIconButton
import com.platformforge.tiger.presentation.ui.components.Title

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun ChangePasswordScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    ChangePasswordScreen(navController)
}

@Composable
fun ChangePasswordScreen(
    navController: NavHostController,
    viewModel: ChangePasswordViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    // Initialize managers
    LaunchedEffect(Unit) {
        viewModel.initialize(context)
    }

    // Handle one-time events (navigation, toast)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ChangePasswordEvent.NavigateToHome -> {
                    navController.navigate("home") {
                        popUpTo("change_password") { inclusive = true }
                    }
                }
                is ChangePasswordEvent.NavigateToMedicalProfile -> {
                    navController.navigate("medicalprofile_surgery") {
                        popUpTo("change_password") { inclusive = true }
                    }
                }
                is ChangePasswordEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TigerBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Title(icon = R.drawable.auth_icon, text = "비밀번호 변경")

            Spacer(modifier = Modifier.height(2.dp))

            // 새 비밀번호 입력 필드
            TigerChipInput(
                remoteInputKey = "new_password",
                remoteInputLabel = "새 비밀번호를 입력하세요",
                onValueChange = { viewModel.onNewPasswordChanged(it) },
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                uiState.newPassword.isEmpty() -> "새 비밀번호 입력"
                                uiState.isNewPasswordVisible -> uiState.newPassword
                                else -> "*".repeat(uiState.newPassword.length)
                            },
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (uiState.newPassword.isNotEmpty()) {
                            Icon(
                                imageVector = if (uiState.isNewPasswordVisible)
                                    Icons.Default.Visibility
                                else
                                    Icons.Default.VisibilityOff,
                                contentDescription = if (uiState.isNewPasswordVisible)
                                    "비밀번호 숨기기"
                                else
                                    "비밀번호 표시",
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { viewModel.onToggleNewPasswordVisibility() }
                                    .padding(2.dp),
                                tint = TigerColors.onPrimary
                            )
                        }
                    }
                },
            )

            Spacer(modifier = Modifier.height(1.dp))

            // 비밀번호 확인 입력 필드
            TigerChipInput(
                remoteInputKey = "confirm_password",
                remoteInputLabel = "비밀번호를 다시 입력하세요",
                onValueChange = { viewModel.onConfirmPasswordChanged(it) },
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                uiState.confirmPassword.isEmpty() -> "비밀번호 확인"
                                uiState.isConfirmPasswordVisible -> uiState.confirmPassword
                                else -> "*".repeat(uiState.confirmPassword.length)
                            },
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                            color = when {
                                uiState.isPasswordMismatch -> TigerColors.error
                                uiState.isPasswordMatching -> TigerColors.onPrimary
                                else -> TigerColors.onPrimary
                            }
                        )

                        if (uiState.confirmPassword.isNotEmpty()) {
                            Icon(
                                imageVector = if (uiState.isConfirmPasswordVisible)
                                    Icons.Default.Visibility
                                else
                                    Icons.Default.VisibilityOff,
                                contentDescription = if (uiState.isConfirmPasswordVisible)
                                    "비밀번호 숨기기"
                                else
                                    "비밀번호 표시",
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { viewModel.onToggleConfirmPasswordVisibility() }
                                    .padding(2.dp),
                                tint = if (uiState.isPasswordMismatch) TigerColors.error else TigerColors.onPrimary
                            )
                        }
                    }
                },
            )

            // 비밀번호 불일치 에러 메시지
            if (uiState.isPasswordMismatch) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "비밀번호가 일치하지 않습니다",
                    fontSize = 10.sp,
                    color = TigerColors.error
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 비밀번호 변경 버튼
            TigerIconButton(
                onClick = {
                    viewModel.changePassword()
                },
                enabled = uiState.canSubmit
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "비밀번호 변경",
                        modifier = Modifier.size(24.dp),
                        tint = if (uiState.canSubmit)
                            TigerColors.onPrimary
                        else
                            TigerColors.onPrimaryContainer
                    )
                }
            }
        }
    }
}
