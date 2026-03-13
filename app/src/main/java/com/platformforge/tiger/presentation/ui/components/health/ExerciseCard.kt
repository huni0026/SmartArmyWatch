package com.platformforge.tiger.presentation.ui.components.health

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dry
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.data.model.common.ExerciseType
import com.platformforge.tiger.data.model.fitness.PhysicalItem
import com.platformforge.tiger.presentation.theme.TigerColors

@Composable
fun ExerciseCard(
    exerciseType: ExerciseType,
    backgroundColor: Color,
    course1Data: PhysicalItem? = null,
    course2Data: PhysicalItem? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .background(backgroundColor, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = exerciseType.korean,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TigerColors.onPrimary
            )

            // 오른쪽: 1차, 2차 정보
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1차
                CourseDataColumn(
                    courseNum = 1,
                    data = course1Data,
                    exerciseType = exerciseType
                )

                // 2차
                CourseDataColumn(
                    courseNum = 2,
                    data = course2Data,
                    exerciseType = exerciseType
                )
            }
        }
    }
}

@Composable
fun CourseDataColumn(
    courseNum: Int,
    data: PhysicalItem?,
    exerciseType: ExerciseType
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "${courseNum}차",
            fontSize = 9.sp,
            color = TigerColors.onPrimary
        )

        Spacer(modifier = Modifier.height(2.dp))

        if (data == null) {
            // 측정 안 함
            Text(
                text = "-",
                fontSize = 10.sp,
                color = TigerColors.onPrimary,
                fontWeight = FontWeight.Bold
            )
        } else if (data.isExcluded()) {
            // 불참
            Text(
                text = "불참",
                fontSize = 8.sp,
                color = TigerColors.onError
            )
        } else {
            // 측정값 표시
            val displayValue = when (exerciseType) {
                ExerciseType.RUNNING -> {
                    // 초를 분:초로 변환
                    data.rawValue?.let {
                        val totalSeconds = it.toInt()
                        val minutes = totalSeconds / 60
                        val seconds = totalSeconds % 60
                        String.format("%d:%02d", minutes, seconds)
                    } ?: "-"
                }
                else -> {
                    // 윗몸일으키기, 팔굽혀펴기는 횟수
                    data.rawValue?.toInt()?.toString() ?: "-"
                }
            }

            Text(
                text = displayValue,
                fontSize = 10.sp,
                color = TigerColors.onPrimary,
                fontWeight = FontWeight.Bold
            )

            // 등급 표시
            data.gradeName?.let {
                Text(
                    text = it,
                    fontSize = 8.sp,
                    color = TigerColors.onPrimary
                )
            }
        }
    }
}