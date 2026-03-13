package com.platformforge.tiger.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.presentation.theme.TigerColors
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 진료 신청 카드 컴포넌트
 * 상태 배지와 신청/승인 시간을 명확하게 표시
 */
@Composable
fun MedicalApplicationCard(
    medicalKindName: String,
    statusName: String,
    consultationNotes: String,
    applicationDt: LocalDateTime?,
    approvalDt: LocalDateTime? = null,
    approver: String? = null,
    approvalNotes: String? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                TigerColors.primary,
                RoundedCornerShape(8.dp)
            )
            .padding(12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.Start
        ) {
            // 타이틀과 상태 배지
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = medicalKindName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.W600,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                // 상태 배지
                // StatusBadge(statusName = statusName)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 증상 내용
            Text(
                text = consultationNotes,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // 신청 시간
            applicationDt?.let { dt ->
                Text(
                    text = "신청: ${formatDateTime(dt)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.W500,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 승인 시간 (있는 경우)
            approvalDt?.let { dt ->
                Text(
                    text = "승인: ${formatDateTime(dt)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.W500,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

/**
 * LocalDateTime을 한글 형식으로 포맷
 */
private fun formatDateTime(dateTime: LocalDateTime): String {
    val formatter = DateTimeFormatter.ofPattern("M월 d일 (E) HH:mm", Locale.KOREAN)
    return dateTime.format(formatter)
}
