package com.platformforge.tiger.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.SwipeToReveal
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.rememberRevealState
import com.platformforge.tiger.R
import com.platformforge.tiger.presentation.theme.TigerColors

@Composable
fun TigerMessengerButton(
    onClick: () -> Unit,
    title: String,
    lastMessage: String,
    unreadCount: Int,
    lastDate: String,
    onLeaveRoom: () -> Unit,
) {
    val revealState = rememberRevealState()

    SwipeToReveal(
        primaryAction = {
            // X 버튼으로 나가기 액션
            PrimaryActionButton(
                onClick = onLeaveRoom,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "나가기",
                        modifier = Modifier.size(24.dp)
                    )
                },
                text = { Text("나가기") }
            )
        },
        onSwipePrimaryAction = onLeaveRoom,
        revealState = revealState,
        modifier = Modifier.fillMaxWidth()
    ) {
        // 메인 콘텐츠 (기존 버튼 그대로 유지)
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.avatar),
                    contentDescription = "avatar",
                    tint = TigerColors.onPrimary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.width(100.dp)) {
                    Text(text = title)
                    Text(
                        text = lastMessage,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                    Text(text = lastDate, fontSize = 8.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))

                if (unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .background(color = TigerColors.error, shape = CircleShape)
                            .size(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = unreadCount.toString(),
                            fontSize = 10.sp,
                            color = TigerColors.onError
                        )
                    }
                }
            }
        }
    }
}