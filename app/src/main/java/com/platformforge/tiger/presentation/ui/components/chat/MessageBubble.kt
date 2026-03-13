package com.platformforge.tiger.presentation.ui.components.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Card
import androidx.wear.compose.material.CardDefaults
import androidx.wear.compose.material.Text
import com.platformforge.tiger.presentation.ui.screen.messenger.ChatMessage
import com.platformforge.tiger.presentation.ui.screen.messenger.MessageStatus

@Composable
fun MessageBubble(message: ChatMessage) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = if (message.isSentByUser)
            Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (message.isSentByUser)
                Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 140.dp)
        ) {
            Card(
                onClick = {},
                backgroundPainter = CardDefaults.cardBackgroundPainter(
                    startBackgroundColor = if (message.isSentByUser)
                        Color(0xFF4CAF50) else Color(0xFF444444),
                    endBackgroundColor = if (message.isSentByUser)
                        Color(0xFF388E3C) else Color(0xFF333333)
                ),
                modifier = Modifier.padding(2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(8.dp)
                ) {
                    // 상대방 메시지인 경우 발신자 이름 표시 (계급 포함)
                    if (!message.isSentByUser && message.senderName != null) {
                        val displayName = if (message.senderRank.isNotEmpty()) {
                            "${message.senderRank} ${message.senderName}"
                        } else {
                            message.senderName
                        }
                        Text(
                            text = displayName,
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    Text(
                        text = message.text,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message.timestamp,
                    fontSize = 9.sp,
                    color = Color.White.copy(alpha = 0.5f)
                )

                if (message.isSentByUser) {
                    Text(
                        text = when (message.status) {
                            MessageStatus.SENDING -> "전송중"
                            MessageStatus.SENT -> "✓"
                            MessageStatus.DELIVERED -> "✓✓"
                            MessageStatus.READ -> "✓✓"
                            MessageStatus.FAILED -> "!"
                        },
                        fontSize = 9.sp,
                        color = when (message.status) {
                            MessageStatus.READ -> Color(0xFF4FC3F7)
                            MessageStatus.FAILED -> Color.Red
                            else -> Color.White.copy(alpha = 0.5f)
                        }
                    )
                }
            }
        }
    }
}
