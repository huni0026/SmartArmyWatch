package com.platformforge.tiger.presentation.ui.screen.messenger

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.*

data class QuickReply(
    val id: Int,
    val text: String,
    val category: String
)

@Composable
fun MessengerQuickReplyScreen(
    navController: NavController,
    conversationId: Int
) {
    var selectedCategory by remember { mutableStateOf("일반") }

    val quickReplies = remember {
        listOf(
            QuickReply(1, "네, 알겠습니다", "일반"),
            QuickReply(2, "감사합니다", "일반"),
            QuickReply(3, "죄송합니다", "일반"),
            QuickReply(4, "확인했습니다", "일반"),
            QuickReply(5, "잠시만요", "일반"),
            QuickReply(6, "지금 가겠습니다", "이동"),
            QuickReply(7, "10분 후에 도착합니다", "이동"),
            QuickReply(8, "현재 위치에 있습니다", "이동"),
            QuickReply(9, "이동 중입니다", "이동"),
            QuickReply(10, "예", "응답"),
            QuickReply(11, "아니요", "응답"),
            QuickReply(12, "모르겠습니다", "응답"),
            QuickReply(13, "가능합니다", "응답"),
            QuickReply(14, "불가능합니다", "응답"),
            QuickReply(15, "훈련 중입니다", "상태"),
            QuickReply(16, "휴식 중입니다", "상태"),
            QuickReply(17, "식사 중입니다", "상태"),
            QuickReply(18, "대기 중입니다", "상태")
        )
    }

    val categories = quickReplies.map { it.category }.distinct()
    val filteredReplies = quickReplies.filter { it.category == selectedCategory }

    val listState = rememberScalingLazyListState()

    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1C1C1C))
        ) {
            QuickReplyHeader(
                onBackClick = { navController.navigateUp() }
            )

            CategoryTabs(
                categories = categories,
                selectedCategory = selectedCategory,
                onCategorySelect = { selectedCategory = it }
            )

            ScalingLazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = 40.dp,
                    start = 8.dp,
                    end = 8.dp
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(filteredReplies) { reply ->
                    QuickReplyItem(
                        reply = reply,
                        onClick = {
                            navController.previousBackStackEntry?.savedStateHandle?.set(
                                "new_message",
                                reply.text
                            )
                            navController.navigateUp()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun QuickReplyHeader(onBackClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF2C2C2C))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompactChip(
            onClick = onBackClick,
            label = { Text("←", fontSize = 14.sp) },
            colors = ChipDefaults.chipColors(
                backgroundColor = Color(0xFF444444)
            ),
            modifier = Modifier.size(32.dp)
        )

        Text(
            text = "빠른 답장",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White
        )

        Spacer(modifier = Modifier.size(32.dp))
    }
}

@Composable
fun CategoryTabs(
    categories: List<String>,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF2C2C2C))
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        categories.chunked(3).first().forEach { category ->
            CompactChip(
                onClick = { onCategorySelect(category) },
                label = {
                    Text(
                        text = category,
                        fontSize = 10.sp,
                        color = if (selectedCategory == category) Color.White else Color.Gray
                    )
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = if (selectedCategory == category)
                        Color(0xFF4CAF50) else Color(0xFF444444)
                ),
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

@Composable
fun QuickReplyItem(
    reply: QuickReply,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        backgroundPainter = CardDefaults.cardBackgroundPainter(
            startBackgroundColor = Color(0xFF2C2C2C),
            endBackgroundColor = Color(0xFF1C1C1C)
        )
    ) {
        Text(
            text = reply.text,
            fontSize = 12.sp,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 8.dp)
        )
    }
}