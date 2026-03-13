package com.platformforge.tiger.presentation.ui.screen.religion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import com.platformforge.tiger.R
import com.platformforge.tiger.presentation.ui.components.TigerBigButton
import com.platformforge.tiger.presentation.ui.components.Title

@Composable
fun ReligionDashboardScreen(
    navController: NavHostController
) {
    val scalingLazyListState = rememberScalingLazyListState()

    ScreenScaffold (
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
        modifier = Modifier.padding(4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(all = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Title(icon = R.drawable.religionicon, text = "종교")

            Row (
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ){
                TigerBigButton(
                    onClick = {navController.navigate("religion_select")
                    },
                    text = "종교 활동\n신청",
                )

                TigerBigButton(
                    onClick = {navController.navigate("religion_schedule")
                    },
                    text = "종교 활동\n일정 조회",
                )
            }
        }
    }
}