package com.platformforge.tiger.presentation.ui.components.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Text
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import com.platformforge.tiger.presentation.ui.components.TigerChipInput

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun ChatInputBarPreview() {
    val navController = rememberSwipeDismissableNavController()
    ChatInputBar(onInputClick = {}, onQuickReplyClick = {})
}

@Composable
fun ChatInputBar(
    onInputClick: () -> Unit,
    onQuickReplyClick: () -> Unit
) {
    var newMessage by remember { mutableStateOf("") }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Start as Alignment
    ) {
        TigerChipInput(
            remoteInputKey = "message",
            remoteInputLabel = "메시지를 입력하세요",
            onValueChange = { newMessage = it },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text(
                    text = newMessage.ifEmpty { "메시지" },
                    fontSize = 12.sp,
                )
            },
        )
    }
}