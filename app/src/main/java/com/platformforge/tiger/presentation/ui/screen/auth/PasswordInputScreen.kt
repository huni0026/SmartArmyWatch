package com.platformforge.tiger.presentation.ui.screen.auth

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
import com.platformforge.tiger.presentation.ui.components.TigerBackground
import com.platformforge.tiger.presentation.ui.components.TigerChipInput
import com.platformforge.tiger.presentation.ui.components.TigerIconButton
import com.platformforge.tiger.presentation.ui.components.Title
import androidx.compose.ui.text.font.FontWeight
import com.platformforge.tiger.presentation.theme.TigerColors

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun PasswordInputScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    PasswordInputScreen(navController, "1", "01", "234")
}

@Composable
fun PasswordInputScreen(
    navController: NavHostController,
    regiment: String,
    company: String,
    number: String,
    viewModel: PasswordInputViewModel = viewModel()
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
                is PasswordInputEvent.NavigateToHome -> {
                    navController.navigate("home") {
                        popUpTo("auth") { inclusive = true }
                    }
                }
                is PasswordInputEvent.NavigateToMedicalProfile -> {
                    navController.navigate("medicalprofile_surgery") {
                        popUpTo("auth") { inclusive = true }
                    }
                }
                is PasswordInputEvent.NavigateToChangePassword -> {
                    navController.navigate("change_password") {
                        popUpTo("auth") { inclusive = true }
                    }
                }
                is PasswordInputEvent.ShowToast -> {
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
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Title(icon = R.drawable.auth_icon, text = "로그인")

            Spacer(modifier = Modifier.height(8.dp))

            // Display User ID (read-only)
            Text(
                text = "연대: $regiment",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TigerColors.onSecondary
            )
            Text(
                text = "교번: $company-$number",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TigerColors.onSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Password Input Chip with visibility toggle
            TigerChipInput(
                remoteInputKey = "password",
                remoteInputLabel = "비밀번호를 입력하세요",
                onValueChange = { viewModel.onPasswordChanged(it) },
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
                                uiState.password.isEmpty() -> "비밀번호 입력"
                                uiState.isPasswordVisible -> uiState.password
                                else -> "••••••••"
                            },
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (uiState.password.isNotEmpty()) {
                            Icon(
                                imageVector = if (uiState.isPasswordVisible)
                                    Icons.Default.Visibility
                                else
                                    Icons.Default.VisibilityOff,
                                contentDescription = if (uiState.isPasswordVisible)
                                    "비밀번호 숨기기"
                                else
                                    "비밀번호 표시",
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { viewModel.onTogglePasswordVisibility() }
                                    .padding(2.dp),
                                tint = TigerColors.onPrimary
                            )
                        }
                    }
                },
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Login Button
            TigerIconButton(
                onClick = {
                    viewModel.login(context, regiment, company, number)
                },
                enabled = uiState.password.isNotEmpty() && !uiState.isLoading
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "로그인",
                        modifier = Modifier.size(24.dp),
                        tint = if (uiState.password.isNotEmpty())
                            TigerColors.onPrimary
                        else
                            TigerColors.onPrimaryContainer
                    )
                }
            }
        }
    }
}
