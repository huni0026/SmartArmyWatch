package com.platformforge.tiger.presentation.ui.components.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Card
import androidx.wear.compose.material.CardDefaults
import androidx.wear.compose.material.Text
import com.platformforge.tiger.data.model.messenger.UserSearchResult


@Composable
fun ChatUserItem(
    user: UserSearchResult,
    isSelected: Boolean = false,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        backgroundPainter = if (isSelected) {
            CardDefaults.cardBackgroundPainter(
                startBackgroundColor = Color(0xFFE0E0E0),
                endBackgroundColor = Color(0xFFF5F5F5)
            )
        } else {
            CardDefaults.cardBackgroundPainter(
                startBackgroundColor = Color(0xFF2C2C2C),
                endBackgroundColor = Color(0xFF1C1C1C)
            )
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                user.userType == "member" -> Color(0xFF2196F3) // 간부는 파란색
                                user.rank == "병장" -> Color(0xFF4CAF50)
                                user.rank == "상병" -> Color(0xFFFF9800)
                                user.rank == "일병" -> Color(0xFFFFC107)
                                user.rank == "이병" -> Color(0xFF9E9E9E)
                                else -> Color(0xFF757575) // 훈병
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user.name.firstOrNull()?.toString() ?: "?",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                if (user.userType == "member") {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(Color(0xFFFFD700))
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = user.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isSelected) { Color.Black } else { Color.White }
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // 계급 또는 직책 표시
                    when (user.userType) {
                        "member" -> {
                            user.position?.let {
                                Text(
                                    text = it,
                                    fontSize = 11.sp,
                                    color = if (isSelected) { Color.Black } else { Color.White }
                                )
                            }
                        }
                        else -> {
                            user.rank?.let {
                                Text(
                                    text = it,
                                    fontSize = 11.sp,
                                    color = if (isSelected) { Color.Black } else { Color.White }
                                )
                            }
                        }
                    }

                    // 부대 정보 표시
                    val unitInfo = buildString {
                        user.organization.regiment?.let { append("${it}연대") }
                        user.organization.company?.let {
                            if (isNotEmpty()) append(" ")
                            append("${it}중대")
                        }
                        user.organization.platoon?.let {
                            if (isNotEmpty()) append(" ")
                            append("${it}소대")
                        }
                    }

                    if (unitInfo.isNotEmpty()) {
                        Text(
                            text = unitInfo,
                            fontSize = 11.sp,
                            color = if (isSelected) { Color.Black } else { Color.White }
                        )
                    }

                    // 추가 정보 (훈련병인 경우 기수)
                    user.additionalInfo?.gisu?.let {
                        Text(
                            text = "• ${it}기",
                            fontSize = 11.sp,
                            color = if (isSelected) { Color.Black } else { Color.White }
                        )
                    }
                }
            }
        }
    }
}