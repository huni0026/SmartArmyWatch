package com.platformforge.tiger.presentation.ui.screen.meals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AnimatedPage
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.HorizontalPageIndicator
import androidx.wear.compose.material3.HorizontalPagerScaffold
import androidx.wear.compose.material3.PagerScaffoldDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import com.platformforge.tiger.R
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.ui.components.Title
import com.platformforge.tiger.presentation.ui.components.meal.DailyMealView
import java.time.DayOfWeek
import java.time.LocalDate

data class DailyMeal(
    val date: LocalDate,
    val breakfast: List<String>,
    val lunch: List<String>,
    val dinner: List<String>
)

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun MealsDashboardScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    MealsDashboardScreen(navController)
}

@Composable
fun MealsDashboardScreen(navController: NavHostController) {
    val scalingLazyListState = rememberScalingLazyListState()
    val today = LocalDate.now()
    val startOfWeek = today.with(DayOfWeek.MONDAY)

    // 이번 주 급식 데이터 (Mock)
    val weeklyMeals = remember {
        (0..6).map { dayOffset ->
            val date = startOfWeek.plusDays(dayOffset.toLong())
            DailyMeal(
                date = date,
                breakfast = when (dayOffset) {
                    0 -> listOf("현미밥", "된장찌개", "계란후라이", "김치", "우유")
                    1 -> listOf("잡곡밥", "미역국", "소시지볶음", "깍두기", "요구르트")
                    2 -> listOf("백미밥", "북어국", "햄구이", "배추김치", "주스")
                    3 -> listOf("흑미밥", "콩나물국", "계란말이", "총각김치", "우유")
                    4 -> listOf("보리밥", "육개장", "두부조림", "김치", "과일")
                    5 -> listOf("현미밥", "감자국", "제육볶음", "깍두기", "요구르트")
                    else -> listOf("잡곡밥", "된장찌개", "생선구이", "김치", "우유")
                },
                lunch = when (dayOffset) {
                    0 -> listOf("김치볶음밥", "계란국", "탕수육", "단무지", "샐러드")
                    1 -> listOf("비빔밥", "된장국", "잡채", "김치", "과일")
                    2 -> listOf("카레라이스", "미소국", "돈까스", "피클", "요구르트")
                    3 -> listOf("오므라이스", "유부국", "치킨너겟", "김치", "샐러드")
                    4 -> listOf("짜장밥", "계란탕", "탕수육", "단무지", "과일")
                    5 -> listOf("김밥", "우동", "떡볶이", "김치", "주스")
                    else -> listOf("볶음밥", "콩나물국", "만두", "깍두기", "과일")
                },
                dinner = when (dayOffset) {
                    0 -> listOf("백미밥", "김치찌개", "불고기", "시금치나물", "김")
                    1 -> listOf("흑미밥", "갈비탕", "계란찜", "콩나물무침", "김치")
                    2 -> listOf("현미밥", "순두부찌개", "고등어구이", "미역줄기볶음", "깍두기")
                    3 -> listOf("보리밥", "설렁탕", "제육볶음", "숙주나물", "김치")
                    4 -> listOf("잡곡밥", "부대찌개", "닭갈비", "오이무침", "총각김치")
                    5 -> listOf("백미밥", "된장찌개", "갈비찜", "시금치무침", "김치")
                    else -> listOf("현미밥", "미역국", "삼겹살구이", "상추쌈", "김치")
                }
            )
        }
    }

    // 현재 요일 인덱스 찾기
    val todayIndex = today.dayOfWeek.value - 1 // Monday = 0, Sunday = 6
    val pageCount = weeklyMeals.size // 7 days
    val pagerState = rememberPagerState(
        initialPage = todayIndex
    ) { pageCount }

    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
        edgeButton = {
            EdgeButton(
                onClick = { navController.popBackStack() },
            ) {
                EdgeButtonText("뒤로")
            }
        }
    ) {
        HorizontalPagerScaffold(
            pagerState = pagerState,
            pageIndicator = {
                HorizontalPageIndicator(pagerState = pagerState)
            },
        ) {
            HorizontalPager(
                state = pagerState,
                flingBehavior = PagerScaffoldDefaults.snapWithSpringFlingBehavior(state = pagerState),
            ) { page ->
                AnimatedPage(pageIndex = page, pagerState = pagerState) {
                    val meal = weeklyMeals[page]
                    DailyMealView(meal)
                }
            }
        }
    }
}