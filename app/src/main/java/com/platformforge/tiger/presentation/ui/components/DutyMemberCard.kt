package com.platformforge.tiger.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Text
import com.platformforge.tiger.data.model.work.DutyMember
import com.platformforge.tiger.presentation.theme.TigerColors

/**
 * 여러 근무자를 하나의 카드에 표시
 */
@Composable
fun DutyMembersCard(
    members: List<DutyMember>,
    myHunNo: String?,
    isHighlighted: Boolean = false
) {
    val backgroundColor = if (isHighlighted) TigerColors.primary else TigerColors.primaryContainer
    val myColor = TigerColors.onTertiary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            members.forEach { member ->
                val isMyDuty = member.hunNo == myHunNo
                val textColor = if (isMyDuty) myColor
                    else if (isHighlighted) TigerColors.onPrimary
                    else TigerColors.onPrimaryContainer

                Text(
                    text = member.getDisplayName(),
                    color = textColor,
                    fontSize = 13.sp
                )
            }
        }
    }
}
