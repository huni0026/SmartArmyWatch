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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.platformforge.tiger.presentation.ui.components.EdgeButtonText
import com.platformforge.tiger.presentation.theme.TigerColors

data class SurveyQuestion(
    val id: Int,
    val question: String,
    val type: QuestionType,
    val options: List<String> = emptyList()
)

enum class QuestionType {
    SINGLE_CHOICE,
    MULTIPLE_CHOICE,
    SCALE_RATING,
    TEXT_INPUT
}

@Composable
fun SurveyDetailScreen(
    navController: NavHostController,
    surveyId: Int
) {
    val scalingLazyListState = rememberScalingLazyListState()

    // 현재 질문 인덱스
    var currentQuestionIndex by remember { mutableStateOf(0) }

    // 답변 저장용
    val answers = remember { mutableMapOf<Int, Any>() }

    // 샘플 질문 데이터
    val questions = remember {
        listOf(
            SurveyQuestion(
                id = 1,
                question = "훈련 전반적인 만족도는 어떠신가요?",
                type = QuestionType.SCALE_RATING,
                options = listOf("매우 불만족", "불만족", "보통", "만족", "매우 만족")
            ),
            SurveyQuestion(
                id = 2,
                question = "가장 도움이 된 훈련은 무엇인가요?",
                type = QuestionType.SINGLE_CHOICE,
                options = listOf("체력 훈련", "사격 훈련", "정신 교육", "화생방 훈련", "전술 훈련")
            ),
            SurveyQuestion(
                id = 3,
                question = "개선이 필요한 부분을 선택해 주세요",
                type = QuestionType.MULTIPLE_CHOICE,
                options = listOf("훈련 강도", "훈련 시간", "교육 방식", "시설 환경", "휴식 시간")
            ),
            SurveyQuestion(
                id = 4,
                question = "훈련병 교육의 품질은 어떠신가요?",
                type = QuestionType.SCALE_RATING,
                options = listOf("1", "2", "3", "4", "5")
            )
        )
    }

    val currentQuestion = questions[currentQuestionIndex]
    val isLastQuestion = currentQuestionIndex == questions.size - 1

    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = {
            ScrollIndicator(scalingLazyListState)
        },
        edgeButton = {
            EdgeButton(
                onClick = {
                    if (isLastQuestion) {
                        // 설문 완료 - 리스트로 돌아가기
                        navController.popBackStack()
                    } else {
                        // 다음 질문으로
                        currentQuestionIndex++
                    }
                },
                enabled = answers.containsKey(currentQuestion.id)
            ) {
                EdgeButtonText(if (isLastQuestion) "완료" else "다음")
            }
        }
    ) {
        ScalingLazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            state = scalingLazyListState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 진행 상태 표시
            item {
                QuestionProgress(
                    current = currentQuestionIndex + 1,
                    total = questions.size
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }

            // 질문 표시
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            TigerColors.background.copy(alpha = 0.3f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(12.dp)
                ) {
                    Text(
                        text = currentQuestion.question,
                        fontSize = 14.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }

            // 답변 옵션 표시
            when (currentQuestion.type) {
                QuestionType.SINGLE_CHOICE -> {
                    items(currentQuestion.options.size) { index ->
                        val option = currentQuestion.options[index]
                        val isSelected = answers[currentQuestion.id] == option

                        SingleChoiceOption(
                            text = option,
                            isSelected = isSelected,
                            onClick = {
                                answers[currentQuestion.id] = option
                            }
                        )
                    }
                }

                QuestionType.MULTIPLE_CHOICE -> {
                    val selectedOptions = answers.getOrPut(currentQuestion.id) {
                        mutableSetOf<String>()
                    } as MutableSet<String>

                    items(currentQuestion.options.size) { index ->
                        val option = currentQuestion.options[index]
                        val isSelected = option in selectedOptions

                        MultipleChoiceOption(
                            text = option,
                            isSelected = isSelected,
                            onClick = {
                                if (isSelected) {
                                    selectedOptions.remove(option)
                                } else {
                                    selectedOptions.add(option)
                                }
                            }
                        )
                    }
                }

                QuestionType.SCALE_RATING -> {
                    item {
                        ScaleRatingOptions(
                            options = currentQuestion.options,
                            selectedValue = answers[currentQuestion.id] as? String,
                            onSelect = { value ->
                                answers[currentQuestion.id] = value
                            }
                        )
                    }
                }

                QuestionType.TEXT_INPUT -> {
                    item {
                        Text(
                            text = "텍스트 입력은 워치에서 제한됩니다",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun QuestionProgress(current: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "질문 $current / $total",
            fontSize = 12.sp,
            color = TigerColors.secondary
        )
    }
}

@Composable
fun SingleChoiceOption(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (isSelected) TigerColors.background else MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .background(
                        color = if (isSelected) TigerColors.secondary else Color.Transparent,
                        shape = CircleShape
                    )
            ) {
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Color.White, CircleShape)
                            .align(Alignment.Center)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = text,
                fontSize = 14.sp,
                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun MultipleChoiceOption(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (isSelected) TigerColors.background else MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .background(
                        color = if (isSelected) TigerColors.secondary else Color.Gray,
                        shape = RoundedCornerShape(4.dp)
                    )
            ) {
                if (isSelected) {
                    Text(
                        text = "✓",
                        fontSize = 12.sp,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = text,
                fontSize = 14.sp,
                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun ScaleRatingOptions(
    options: List<String>,
    selectedValue: String?,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            options.forEach { option ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            color = if (selectedValue == option) TigerColors.background else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = CircleShape
                        )
                        .clickable { onSelect(option) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (option.length <= 2) option else option.first().toString(),
                        fontSize = 11.sp,
                        color = if (selectedValue == option) Color.White else Color.White.copy(alpha = 0.7f),
                        fontWeight = if (selectedValue == option) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // 옵션이 텍스트인 경우 라벨 표시
        if (options.any { it.length > 2 }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = options.first(),
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )
                Text(
                    text = options.last(),
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }
    }
}