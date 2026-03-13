package com.platformforge.tiger.presentation.ui.screen.work

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import com.platformforge.tiger.R
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.Title
import com.platformforge.tiger.presentation.theme.TigerColors

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun WorkScheduleScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    WorkScheduleScreen(navController)
}

@Composable
fun WorkScheduleScreen(navController: NavHostController) {
    val scalingLazyListState = rememberScalingLazyListState()

    // Mock work schedule data
    var monthlyWorkSchedule by remember {
        mutableStateOf(
            listOf(
                WorkScheduleItem(
                    date = "2025-01-29",
                    dayOfWeek = "수",
                    workType = "일반 근무",
                    workTime = "08:00 - 18:00",
                    workLocation = "본부 초소",
                    isCompleted = true
                ),
                WorkScheduleItem(
                    date = "2025-01-30",
                    dayOfWeek = "목",
                    workType = "일반 근무",
                    workTime = "08:00 - 18:00",
                    workLocation = "본부 초소",
                    isToday = true
                ),
                WorkScheduleItem(
                    date = "2025-02-02",
                    dayOfWeek = "일",
                    workType = "야간 근무",
                    workTime = "20:00 - 04:00",
                    workLocation = "정문 초소"
                ),
                WorkScheduleItem(
                    date = "2025-02-05",
                    dayOfWeek = "수",
                    workType = "일반 근무",
                    workTime = "08:00 - 18:00",
                    workLocation = "후문 초소"
                ),
                WorkScheduleItem(
                    date = "2025-02-08",
                    dayOfWeek = "토",
                    workType = "주말 근무",
                    workTime = "08:00 - 20:00",
                    workLocation = "본부 초소"
                ),
                WorkScheduleItem(
                    date = "2025-02-12",
                    dayOfWeek = "수",
                    workType = "일반 근무",
                    workTime = "08:00 - 18:00",
                    workLocation = "정문 초소"
                )
            )
        )
    }

    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
        edgeButton = {
            EdgeButton(
                onClick = { navController.popBackStack() }
            ) {
                EdgeButtonText("뒤로")
            }
        }
    ) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp),
            state = scalingLazyListState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Title(icon = R.drawable.workicon, text = "월간 근무표")
            }

            item {
                Text(
                    text = "2025년 1-2월",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
            }

            items(monthlyWorkSchedule.size) { index ->
                val schedule = monthlyWorkSchedule[index]
//                WorkScheduleCard(schedule)
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }


            item {
                Text(
                    text = "월간 통계",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "총 근무:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${monthlyWorkSchedule.size}회",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "완료:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${monthlyWorkSchedule.count { it.isCompleted }}회",
                        fontSize = 11.sp,
                        color = TigerColors.background
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "예정:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${monthlyWorkSchedule.count { !it.isCompleted && !it.isToday }}회",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            item {}
        }
    }
}

//@Composable
//fun WorkScheduleCard(schedule: WorkScheduleItem) {
//    val backgroundColor = when {
//        schedule.isToday -> TigerColors.background
//        schedule.isCompleted -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.6f)
//        else -> MaterialTheme.colorScheme.surfaceContainerLow
//    }
//
//    val textColor = when {
//        schedule.isToday -> Color.White
//        schedule.isCompleted -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
//        else -> MaterialTheme.colorScheme.onSurface
//    }
//
//    Box(
//        modifier = Modifier
//            .fillMaxWidth()
//            .background(backgroundColor, RoundedCornerShape(8.dp))
//            .padding(10.dp)
//    ) {
//        item {
//            Row(
//                modifier = Modifier.fillMaxWidth(),
//                horizontalArrangement = Arrangement.SpaceBetween,
//                verticalAlignment = Alignment.CenterVertically
//            ) {
//                Text(
//                    text = "${schedule.date.substring(5)} (${schedule.dayOfWeek})",
//                    fontSize = 12.sp,
//                    fontWeight = FontWeight.Bold,
//                    color = textColor
//                )
//                if (schedule.isToday) {
//                    Text(
//                        text = "오늘",
//                        fontSize = 10.sp,
//                        color = Color.White,
//                        modifier = Modifier
//                            .background(
//                                Color.White.copy(alpha = 0.3f),
//                                RoundedCornerShape(4.dp)
//                            )
//                            .padding(horizontal = 6.dp, vertical = 2.dp)
//                    )
//                }
//            }
//        }
//        item {
//            Text(
//                text = schedule.workType,
//                fontSize = 11.sp,
//                color = textColor,
//                modifier = Modifier.padding(top = 2.dp)
//            )
//        }
//        item {
//            Text(
//                text = "${schedule.workTime} | ${schedule.workLocation}",
//                fontSize = 10.sp,
//                color = textColor.copy(alpha = 0.8f)
//            )
//        }
//    }
//}

data class WorkScheduleItem(
    val date: String,
    val dayOfWeek: String,
    val workType: String,
    val workTime: String,
    val workLocation: String,
    val isCompleted: Boolean = false,
    val isToday: Boolean = false
)