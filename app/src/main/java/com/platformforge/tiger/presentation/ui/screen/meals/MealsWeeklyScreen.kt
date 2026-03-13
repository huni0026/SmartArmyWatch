package com.platformforge.tiger.presentation.ui.screen.meals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.platformforge.tiger.R
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.Title
import com.platformforge.tiger.presentation.theme.TigerColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun MealsWeeklyScreen(navController: NavHostController) {
    val scalingLazyListState = rememberScalingLazyListState()
    val today = LocalDate.now()
    val startOfWeek = today.with(DayOfWeek.MONDAY)
    val weekRange = "${startOfWeek.format(DateTimeFormatter.ofPattern("M월 d일"))} - ${startOfWeek.plusDays(6).format(DateTimeFormatter.ofPattern("M월 d일"))}"

    // 이번 주 특별 메뉴 (Mock)
    val specialMenus = remember {
        mapOf(
            DayOfWeek.WEDNESDAY to "특식: 치킨데이",
            DayOfWeek.FRIDAY to "특식: 피자데이"
        )
    }

    // 알레르기 정보가 있는 메뉴 (Mock)
    val allergyWarnings = remember {
        listOf(
            "땅콩 포함 메뉴: 화요일 점심",
            "유제품 포함: 매일 아침",
            "갑각류 포함: 목요일 저녁"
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
                Title(icon = R.drawable.mealsicon, text = "주간 식단표")
            }

            // 주간 범위
            item {
                Text(
                    text = weekRange,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
            }

            // 요일별 간단 요약
            items(7) { dayOffset ->
                val date = startOfWeek.plusDays(dayOffset.toLong())
                val dayOfWeek = date.dayOfWeek
                val dayName = dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.KOREAN)
                val isToday = date == today
                val specialMenu = specialMenus[dayOfWeek]

                WeeklyMealSummaryCard(
                    date = date.format(DateTimeFormatter.ofPattern("M/d")),
                    dayName = dayName,
                    isToday = isToday,
                    specialMenu = specialMenu,
                    mainMenu = when (dayOffset) {
                        0 -> "김치볶음밥, 탕수육"
                        1 -> "비빔밥, 잡채"
                        2 -> "카레라이스, 돈까스"
                        3 -> "오므라이스, 치킨너겟"
                        4 -> "짜장밥, 탕수육"
                        5 -> "김밥, 우동, 떡볶이"
                        else -> "볶음밥, 만두"
                    }
                )
            }

            // 영양 정보
            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            TigerColors.background,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "주간 평균 영양소",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "칼로리:",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Text(
                                text = "2,100 kcal",
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "단백질:",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Text(
                                text = "85g",
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "탄수화물:",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Text(
                                text = "320g",
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // 알레르기 정보
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Color(0xFFFF6B6B),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "알레르기 주의",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        allergyWarnings.forEach { warning ->
                            Text(
                                text = "• $warning",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.padding(vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            item {}
        }
    }
}

@Composable
fun WeeklyMealSummaryCard(
    date: String,
    dayName: String,
    isToday: Boolean,
    specialMenu: String?,
    mainMenu: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                when {
                    isToday -> TigerColors.secondary
                    specialMenu != null -> Color(0xFF6CF5C2)
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
                RoundedCornerShape(8.dp)
            )
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$date ($dayName)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isToday -> Color.White
                            specialMenu != null -> Color.Black
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (isToday) {
                        Text(
                            text = " 오늘",
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
                if (specialMenu != null) {
                    Text(
                        text = specialMenu,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isToday) Color.White else Color.Red
                    )
                }
                Text(
                    text = mainMenu,
                    fontSize = 11.sp,
                    color = when {
                        isToday -> Color.White.copy(alpha = 0.9f)
                        specialMenu != null -> Color.Black.copy(alpha = 0.8f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}