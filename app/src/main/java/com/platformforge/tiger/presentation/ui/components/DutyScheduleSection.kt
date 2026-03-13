package com.platformforge.tiger.presentation.ui.components

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyListScope
import androidx.wear.compose.material.Text
import com.platformforge.tiger.data.model.work.DutyMember
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.utils.DateTimeHelper
import com.platformforge.tiger.utils.toDateWithDayString
import java.time.LocalDateTime

/**
 * 근무 일정 섹션 (날짜, 시간, 근무자 카드)
 */
fun ScalingLazyListScope.DutyScheduleSection(
    startTime: LocalDateTime,
    endTime: LocalDateTime,
    members: List<DutyMember>,
    myHunNo: String?,
    isHighlighted: Boolean
) {
    // 날짜
    item {
        Text(
            text = startTime.toDateWithDayString(),
            color = TigerColors.secondary,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }

    // 시간 범위
    item {
        Text(
            text = DateTimeHelper.formatTimeRange(startTime, endTime),
            color = TigerColors.secondary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }

    // 근무자 카드
    if (members.isNotEmpty()) {
        item {
            DutyMembersCard(
                members = members,
                myHunNo = myHunNo,
                isHighlighted = isHighlighted
            )
        }
    }
}
