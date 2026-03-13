package com.platformforge.tiger.presentation.ui.components.meal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.presentation.ui.screen.meals.DailyMeal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun DailyMealView(meal: DailyMeal) {
    val dayName = meal.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.KOREAN)
    val dateStr = meal.date.format(DateTimeFormatter.ofPattern("M월 d일"))
    val isToday = meal.date == LocalDate.now()

    ScalingLazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Date header
        item{
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$dateStr $dayName",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isToday) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                    if (isToday) {
                        Text(
                            text = "오늘",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }


        // Breakfast
        item {
            MealCard(
                mealType = "아침",
                items = meal.breakfast,
                backgroundColor = Color(0xFF6CF5C2),
                textColor = Color.Black
            )
        }

        // Lunch
        item {
            MealCard(
                mealType = "점심",
                items = meal.lunch,
                backgroundColor = TigerColors.secondary,
                textColor = Color.White
            )
        }

        // Dinner
        item {
            MealCard(
                mealType = "저녁",
                items = meal.dinner,
                backgroundColor = Color(0xFF6C9EFF),
                textColor = Color.White
            )
        }
    }
}