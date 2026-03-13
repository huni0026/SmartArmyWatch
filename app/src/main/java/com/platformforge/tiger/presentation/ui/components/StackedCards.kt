package com.platformforge.tiger.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.presentation.theme.TigerColors
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 겹쳐진 카드를 표시하는 컴포넌트
 * - 최대 3개 카드 미리보기
 * - 클릭 시 상세 화면으로 이동
 */
@Composable
fun StackedCards(
    title: String,
    itemCount: Int,
    previewItem: StackedCardItem?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        // 제목
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // 카드 스택
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            when {
                itemCount == 0 -> {
                    // 빈 상태
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TigerColors.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            // huni
                            text = "내용이 없습니다",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
                itemCount == 1 -> {
                    // 1개만 있을 때
                    previewItem?.let { item ->
                        CardContent(
                            item = item,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                        )
                    }
                }
                else -> {
                    // 2개 이상 - 겹친 효과
                    // 뒤에서 두 번째 카드 (더 흐리게)
                    if (itemCount >= 3) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .offset(y = (-12).dp)
                                .alpha(0.3f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF95A89A))
                        )
                    }

                    // 바로 뒤 카드
                    if (itemCount >= 2) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .offset(y = (-6).dp)
                                .alpha(0.6f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF95A89A))
                        )
                    }

                    // 맨 앞 카드 (내용 표시)
                    previewItem?.let { item ->
                        CardContent(
                            item = item,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                        )
                    }
                }
            }

            // 개수 표시 (2개 이상일 때)
            if (itemCount > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-8).dp, y = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TigerColors.onPrimary)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "+${itemCount - 1}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun CardContent(
    item: StackedCardItem,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TigerColors.primary)
            .padding(12.dp)
    ) {
        Column {
            // 면담 종류
            Text(
                text = item.kindName,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TigerColors.onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // 일시
            item.dateTime?.let { dateTime ->
                Text(
                    text = formatDateTime(dateTime),
                    fontSize = 11.sp,
                    color = TigerColors.onPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // 면담자
            item.interviewerName?.let { name ->
                Text(
                    text = name,
                    fontSize = 11.sp,
                    color = TigerColors.onPrimary,
                    modifier = Modifier.padding(top = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

        }
    }
}

private fun formatDateTime(dateTime: LocalDateTime): String {
    val formatter = DateTimeFormatter.ofPattern("MM/dd HH:mm")
    return dateTime.format(formatter)
}

data class StackedCardItem(
    val id: Int,
    val kindName: String,
    val dateTime: LocalDateTime?,
    val interviewerName: String?,
    val isConfirmed: Boolean = false
)
