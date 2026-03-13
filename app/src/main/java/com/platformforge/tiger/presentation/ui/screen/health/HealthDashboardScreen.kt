package com.platformforge.tiger.presentation.ui.screen.health

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import com.platformforge.tiger.R
import com.platformforge.tiger.data.model.common.ExerciseType
import com.platformforge.tiger.data.model.fitness.PhysicalItem
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.presentation.ui.components.Title
import com.platformforge.tiger.presentation.ui.components.health.ExerciseCard

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun HealthDashboardScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    HealthDashboardScreen(navController)
}

@Composable
fun HealthDashboardScreen(
    navController: NavHostController,
    viewModel: HealthDashboardViewModel = viewModel()
) {
    val scalingLazyListState = rememberScalingLazyListState()
    val fitnessStatus by viewModel.fitnessStatus.collectAsState()

    // physicalId로 운동 종목 구분
    // 1: 뜀걸음, 2: 윗몸일으키기, 3: 팔굽혀펴기
    fun getPhysicalItemForExercise(physicalId: Int, courseNum: Int): PhysicalItem? {
        return fitnessStatus?.courses
            ?.find { it.courseNum == courseNum }
            ?.physicalItems
            ?.find { it.physicalId == physicalId }
    }

    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
    ) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp),
            state = scalingLazyListState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Title(icon = R.drawable.healthicon, text = "활동량")
            }

            // 뜀걸음 (physicalId = 1)
            item {
                ExerciseCard(
                    exerciseType = ExerciseType.RUNNING,
                    backgroundColor = TigerColors.primary,
                    course1Data = getPhysicalItemForExercise(1, 1),
                    course2Data = getPhysicalItemForExercise(1, 2),
                    onClick = { /*navController.navigate(ExerciseType.RUNNING.route) //보류*/ }
                )
            }

            // 윗몸일으키기 (physicalId = 2)
            item {
                ExerciseCard(
                    exerciseType = ExerciseType.SITUP,
                    backgroundColor = TigerColors.primary,
                    course1Data = getPhysicalItemForExercise(2, 1),
                    course2Data = getPhysicalItemForExercise(2, 2),
                    onClick = { /* navController.navigate(ExerciseType.SITUP.route) //보류 */ }
                )
            }

            // 팔굽혀펴기 (physicalId = 3)
            item {
                ExerciseCard(
                    exerciseType = ExerciseType.PUSHUP,
                    backgroundColor = TigerColors.primary,
                    course1Data = getPhysicalItemForExercise(3, 1),
                    course2Data = getPhysicalItemForExercise(3, 2),
                    onClick = { /* navController.navigate(ExerciseType.PUSHUP.route) // 보류 */ }
                )
            }
        }
    }
}