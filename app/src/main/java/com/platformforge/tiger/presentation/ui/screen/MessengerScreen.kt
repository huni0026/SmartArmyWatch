package com.platformforge.tiger.presentation.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.*
import androidx.wear.compose.material3.MaterialTheme
import kotlinx.coroutines.launch

data class Message(
    val id: Int,
    val text: String,
    val isSentByUser: Boolean,
    val timestamp: String
)

@Composable
fun MessengerScreen() {
    var messages by remember { mutableStateOf(
        listOf(
            Message(1, "안녕하세요!", false, "14:30"),
            Message(2, "네 안녕하세요", true, "14:31"),
            Message(3, "오늘 날씨가 좋네요", false, "14:32"),
            Message(4, "맞습니다!", true, "14:33")
        )
    )}
    var inputText by remember { mutableStateOf("") }
    var showInput by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(8.dp)
    ) {
        if (!showInput) {
            // 메시지 목록 화면
            Column {
                // 헤더
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { },
                        modifier = Modifier.size(32.dp),
                        colors = ButtonDefaults.buttonColors(backgroundColor = MaterialTheme.colorScheme.background)
                    ) {
                        Text("←", fontSize = 16.sp)
                    }

                    Text(
                        text = "메신저",
                        fontSize = 14.sp,
                        color = Color.White
                    )

                    Button(
                        onClick = { showInput = true },
                        modifier = Modifier.size(32.dp),
                        colors = ButtonDefaults.buttonColors(backgroundColor = MaterialTheme.colorScheme.background)
                    ) {
                        Text("+", fontSize = 16.sp)
                    }
                }

                // 메시지 목록
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    reverseLayout = true
                ) {
                    items(messages.reversed()) { message ->
                        MessageBubble(message = message)
                    }
                }
            }
        } else {
            // 메시지 입력 화면
            MessageInputScreen(
                inputText = inputText,
                onTextChange = { inputText = it },
                onSendMessage = { text ->
                    if (text.isNotBlank()) {
                        val newMessage = Message(
                            id = messages.size + 1,
                            text = text,
                            isSentByUser = true,
                            timestamp = "지금"
                        )
                        messages = messages + newMessage
                        inputText = ""
                        showInput = false

                        // 자동으로 맨 아래로 스크롤
                        coroutineScope.launch {
                            listState.animateScrollToItem(0)
                        }
                    }
                },
                onCancel = {
                    inputText = ""
                    showInput = false
                }
            )
        }
    }
}

@Composable
fun MessageBubble(message: Message) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isSentByUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .background(
                    color = if (message.isSentByUser) Color(0xFF4CAF50) else Color(0xFF666666),
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(8.dp)
        ) {
            Column {
                Text(
                    text = message.text,
                    fontSize = 12.sp,
                    color = Color.White
                )
                Text(
                    text = message.timestamp,
                    fontSize = 8.sp,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
fun MessageInputScreen(
    inputText: String,
    onTextChange: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 헤더
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onCancel,
                modifier = Modifier.size(32.dp),
                colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF1C402A))
            ) {
                Text("←", fontSize = 16.sp)
            }

            Text(
                text = "메시지 작성",
                fontSize = 14.sp,
                color = Color.White
            )

            Spacer(modifier = Modifier.size(32.dp))
        }

        // 텍스트 입력 영역
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(
                    Color(0xFF444444),
                    RoundedCornerShape(8.dp)
                )
                .padding(8.dp)
        ) {
            BasicTextField(
                value = inputText,
                onValueChange = onTextChange,
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 12.sp
                ),
                modifier = Modifier.fillMaxSize()
            )

            if (inputText.isEmpty()) {
                Text(
                    text = "메시지를 입력하세요...",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }

        // 전송 버튼
        Button(
            onClick = { onSendMessage(inputText) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF4CAF50)),
            enabled = inputText.isNotBlank()
        ) {
            Text(
                text = "전송",
                fontSize = 12.sp,
                color = Color.White
            )
        }
    }
}