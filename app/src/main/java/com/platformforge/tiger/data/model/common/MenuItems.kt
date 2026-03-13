package com.platformforge.tiger.data.model.common

import android.content.Context
import android.widget.Toast
import androidx.navigation.NavHostController
import com.platformforge.tiger.R
import com.platformforge.tiger.R.drawable.healthicon
import com.platformforge.tiger.R.drawable.messageicon
import com.platformforge.tiger.dto.RadialMenuItem

enum class MenuAction {
    HEALTH, WORK, MESSENGER, SURVEY, MEALS, INTERVIEW, CLINIC, RELIGION, MONITORING
}

fun getMenuItems(navController: NavHostController, context: Context): List<RadialMenuItem> {
    val sosNavigation = { navController.navigate("sos") }
    val showServicePreparing = { Toast.makeText(context, "서비스 준비 중입니다.", Toast.LENGTH_SHORT).show() }
    val actionMap = mapOf(
        MenuAction.HEALTH to { navController.navigate("health_dashboard") },
        MenuAction.WORK to { navController.navigate("work_dashboard") },
        MenuAction.MESSENGER to { navController.navigate("messenger_dashboard") },
        MenuAction.SURVEY to showServicePreparing,
        MenuAction.MEALS to showServicePreparing,
        MenuAction.INTERVIEW to { navController.navigate("interview_dashboard") },
        MenuAction.CLINIC to { navController.navigate("clinic_dashboard") },
        MenuAction.RELIGION to showServicePreparing,
        MenuAction.MONITORING to { navController.navigate("monitoring_dashboard") }
    )

    return listOf(
        RadialMenuItem(
            label = "활동",
            drawableRes = healthicon,
            onClick = (actionMap[MenuAction.HEALTH] ?: {}) as () -> Unit,
            onLongPress = sosNavigation
        ),
        RadialMenuItem(
            label = "근무",
            drawableRes = R.drawable.workicon,
            onClick = (actionMap[MenuAction.WORK] ?: {}) as () -> Unit,
            onLongPress = sosNavigation
        ),
        RadialMenuItem(
            label = "비콘",
            drawableRes = messageicon,
            onClick = (actionMap[MenuAction.MESSENGER] ?: {}) as () -> Unit,
            onLongPress = sosNavigation
        ),
        RadialMenuItem(
            label = "설문",
            drawableRes = R.drawable.surveyicon_vector,
            onClick = (actionMap[MenuAction.SURVEY] ?: {}) as () -> Unit,
            onLongPress = sosNavigation
        ),
        RadialMenuItem(
            label = "식수",
            drawableRes = R.drawable.mealsicon,
            onClick = (actionMap[MenuAction.MEALS] ?: {}) as () -> Unit,
            onLongPress = sosNavigation
        ),
        RadialMenuItem(
            label = "상황",
            drawableRes = R.drawable.interviewicon,
            onClick = (actionMap[MenuAction.INTERVIEW] ?: {}) as () -> Unit,
            onLongPress = sosNavigation
        ),
        RadialMenuItem(
            label = "공지",
            drawableRes = R.drawable.clinicicon,
            onClick = (actionMap[MenuAction.CLINIC] ?: {}) as () -> Unit,
            onLongPress = sosNavigation
        ),
        RadialMenuItem(
            label = "일정",
            drawableRes = R.drawable.religionicon,
            onClick = (actionMap[MenuAction.RELIGION] ?: {}) as () -> Unit,
            onLongPress = sosNavigation
        ),
    )
}