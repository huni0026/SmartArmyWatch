package com.platformforge.tiger.presentation.ui.screen.survey

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.R
import com.platformforge.tiger.presentation.ui.components.Title
import com.platformforge.tiger.presentation.theme.TigerColors

data class SurveyItem(
    val id: Int,
    val title: String,
    val description: String,
    val deadline: String,
    val isCompleted: Boolean = false,
    val isUrgent: Boolean = false
)

@Composable
fun SurveyListScreen(navController: NavHostController) {
    val scalingLazyListState = rememberScalingLazyListState()

    // 샘플 데이터
    val surveys = listOf(
        SurveyItem(
            id = 1,
            title = "신병 훈련 만족도",
            description = "훈련 과정 개선을 위한 설문",
            deadline = "12/31까지",
            isUrgent = true
        ),
        SurveyItem(
            id = 2,
            title = "생활관 환경 조사",
            description = "생활관 시설 개선 의견",
            deadline = "12/28까지",
            isCompleted = false
        ),
        SurveyItem(
            id = 3,
            title = "급식 만족도 조사",
            description = "급식 품질 향상을 위한 설문",
            deadline = "01/05까지",
            isCompleted = true
        ),
        SurveyItem(
            id = 4,
            title = "체육 활동 선호도",
            description = "체육 프로그램 개선 조사",
            deadline = "01/10까지",
            isCompleted = false
        )
    )

    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        }
    ) {
        ScalingLazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            state = scalingLazyListState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Title(icon = R.drawable.surveyicon_vector, text = "진행 중인 설문")
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }

            items(surveys.size) { index ->
                val survey = surveys[index]
                SurveyListItem(
                    survey = survey,
                    onClick = {
                        if (!survey.isCompleted) {
                            navController.navigate("survey_detail/${survey.id}")
                        }
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun SurveyListItem(
    survey: SurveyItem,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = when {
                    survey.isCompleted -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f)
                    survey.isUrgent -> TigerColors.background.copy(alpha = 0.9f)
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = !survey.isCompleted) { onClick() }
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status indicator
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        color = when {
                            survey.isCompleted -> Color.Gray
                            survey.isUrgent -> Color.Red
                            else -> TigerColors.secondary
                        },
                        shape = CircleShape
                    )
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = survey.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (survey.isCompleted) Color.Gray else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = survey.description,
                    fontSize = 12.sp,
                    color = if (survey.isCompleted) Color.Gray.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (survey.isCompleted) "완료됨" else survey.deadline,
                        fontSize = 11.sp,
                        color = when {
                            survey.isCompleted -> Color.Gray.copy(alpha = 0.5f)
                            survey.isUrgent -> Color.Yellow
                            else -> Color.White.copy(alpha = 0.6f)
                        }
                    )

                    if (survey.isUrgent && !survey.isCompleted) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "긴급",
                            fontSize = 10.sp,
                            color = Color.Yellow,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(
                                    Color.Red.copy(alpha = 0.3f),
                                    RoundedCornerShape(4.dp)
                                )
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}