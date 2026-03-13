package com.platformforge.tiger.presentation.ui.screen.auth

import android.text.InputType
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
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
fun RegimentAndSoldierIdInputScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    RegimentAndSoldierIdInputScreen(navController)
}

@Composable
fun RegimentAndSoldierIdInputScreen(navController: NavHostController) {
    var regiment by remember { mutableStateOf("23") }
    var soldierIdPart1 by remember { mutableStateOf("01") }
    var soldierIdPart2 by remember { mutableStateOf("001") }

    val isFormValid = regiment.isNotEmpty() &&
                     soldierIdPart1.isNotEmpty() &&
                     soldierIdPart2.isNotEmpty()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TigerBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Title(icon = R.drawable.auth_icon, text = "로그인")

            var regiment1 by remember { mutableStateOf("23") }
            var regiment2 by remember { mutableStateOf("01") }
            var regiment3 by remember { mutableStateOf("001") }

            Spacer(modifier = Modifier.height(8.dp))

            // Regiment Number Input
            TigerChipInput(
                remoteInputKey = "regiment",
                remoteInputLabel = "사업장을 입력하세요",
                onValueChange = { value ->
                    regiment = value.filter { it.isDigit() }.take(2)
                },

                enabled = true,
                modifier = Modifier.fillMaxWidth(),
                inputType = InputType.TYPE_CLASS_NUMBER,

                label = {
                    Text(
                        text = regiment.ifEmpty { "사업장 입력" },
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
            )

            Spacer(modifier = Modifier.height(5.dp))

            // Soldier ID Input (XX-XXX format)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TigerChipInput(
                    remoteInputKey = "soldier_id_part1",
                    remoteInputLabel = "부서 앞자리 (2자리)",
                    onValueChange = { value ->
                        soldierIdPart1 = value.filter { it.isDigit() }.take(2)
                    },

                    enabled = true,
                    modifier = Modifier.weight(0.4f),
                    inputType = InputType.TYPE_CLASS_NUMBER,
                    label = {
                        Text(
                            text = soldierIdPart1.ifEmpty { "부서" },
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                )

                Spacer(modifier = Modifier.width(5.dp))

                TigerChipInput(
                    remoteInputKey = "soldier_id_part2",
                    remoteInputLabel = "사번 뒷자리 (3자리)",
                    onValueChange = { value ->
                        soldierIdPart2 = value.filter { it.isDigit() }.take(3)
                    },

                    enabled = true,
                    modifier = Modifier.weight(0.6f),
                    inputType = InputType.TYPE_CLASS_NUMBER,
                    label = {
                        Text(
                            text = soldierIdPart2.ifEmpty { "사번" },
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                )
            }

            Spacer(modifier = Modifier.height(5.dp))


            // Next Button
            TigerIconButton(
                onClick = {
                    if (isFormValid) {
                        val paddedRegiment = regiment.padStart(2, '0')
                        val paddedCompany = soldierIdPart1.padStart(2, '0')
                        val paddedNumber = soldierIdPart2.padStart(3, '0')
                        navController.navigate("auth_password/$paddedRegiment/$paddedCompany/$paddedNumber")
                    }
                },
                enabled = isFormValid
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "다음",
                    modifier = Modifier.size(24.dp),
                    tint = if (isFormValid)
                        TigerColors.onPrimary
                    else
                        TigerColors.onPrimaryContainer
                )
            }
        }
    }
}
