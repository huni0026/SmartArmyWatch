package com.platformforge.tiger.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text

/**
 * 상태 배지 컴포넌트
 * 다양한 상태(신청, 승인, 거절 등)를 시각적으로 표시하는 배지
 */
@Composable
fun StatusBadge(
    statusName: String,
    modifier: Modifier = Modifier
) {
    val (backgroundColor, textColor) = getStatusColors(statusName)

    Box(
        modifier = modifier
            .background(
                color = backgroundColor,
                shape = RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = statusName,
            fontSize = 10.sp,
            fontWeight = FontWeight.W600,
            color = textColor
        )
    }
}

/**
 * 커스텀 색상으로 상태 배지 표시
 */
@Composable
fun StatusBadge(
    statusName: String,
    backgroundColor: Color,
    textColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = backgroundColor,
                shape = RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = statusName,
            fontSize = 10.sp,
            fontWeight = FontWeight.W600,
            color = textColor
        )
    }
}

/**
 * 상태명에 따른 색상 반환
 */
private fun getStatusColors(statusName: String): Pair<Color, Color> {
    return when (statusName) {
        "신청" -> Pair(Color(0xFF00A63E), Color.White)  // 녹색
        "승인" -> Pair(Color(0xFFF29103), Color.White)  // 노란색
        "완료" -> Pair(Color(0xFF3B82F6), Color.White)  // 파란색
        "대기", "평가전" -> Pair(Color(0xFF6B7280), Color.White)  // 회색
        "합격" -> Pair(Color(0xFF22C55E), Color.White)  // 초록색
        "불합격" -> Pair(Color(0xFFEF4444), Color.White)  // 빨간색
        else -> Pair(Color(0xFFEF4444), Color.White)    // 빨간색 (거절, 취소 등)
    }
}
