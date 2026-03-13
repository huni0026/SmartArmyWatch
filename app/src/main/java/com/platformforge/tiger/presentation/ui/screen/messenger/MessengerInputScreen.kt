package com.platformforge.tiger.presentation.ui.screen.messenger

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.wear.compose.material.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.wear.input.RemoteInputIntentHelper
import androidx.wear.input.wearableExtender
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import androidx.compose.ui.platform.LocalContext

@Composable
fun MessengerInputScreen(
    navController: NavController,
    conversationId: Int
) {
    var inputText by remember { mutableStateOf("") }
    var inputMode by remember { mutableStateOf(InputMode.VOICE) }
    val context = LocalContext.current

    val voiceInputLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val results = RemoteInput.getResultsFromIntent(result.data)
        val text = results?.getCharSequence("voice_input")?.toString()
        if (!text.isNullOrEmpty()) {
            inputText = text
        }
    }

    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1C1C1C))
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            InputHeader(
                onBackClick = { navController.navigateUp() }
            )

            when (inputMode) {
                InputMode.VOICE -> {
                    VoiceInputSection(
                        inputText = inputText,
                        onVoiceClick = {
                            val intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
                            val remoteInput = RemoteInput.Builder("voice_input")
                                .setLabel("메시지를 말하세요")
                                .wearableExtender {
                                    setEmojisAllowed(true)
                                }
                                .build()
                            RemoteInputIntentHelper.putRemoteInputsExtra(intent, listOf(remoteInput))
                            voiceInputLauncher.launch(intent)
                        },
                        onSwitchToText = { inputMode = InputMode.TEXT },
                        onSwitchToEmoji = { inputMode = InputMode.EMOJI }
                    )
                }
                InputMode.TEXT -> {
                    TextInputSection(
                        inputText = inputText,
                        onTextChange = { inputText = it },
                        onSwitchToVoice = { inputMode = InputMode.VOICE },
                        onSwitchToEmoji = { inputMode = InputMode.EMOJI }
                    )
                }
                InputMode.EMOJI -> {
                    EmojiInputSection(
                        onEmojiSelect = { emoji ->
                            inputText += emoji
                            inputMode = InputMode.TEXT
                        },
                        onSwitchToVoice = { inputMode = InputMode.VOICE },
                        onSwitchToText = { inputMode = InputMode.TEXT }
                    )
                }
            }

            SendButton(
                enabled = inputText.isNotBlank(),
                onSend = {
                    navController.previousBackStackEntry?.savedStateHandle?.set(
                        "new_message",
                        inputText
                    )
                    navController.navigateUp()
                }
            )
        }
    }
}

enum class InputMode {
    VOICE, TEXT, EMOJI
}

@Composable
fun InputHeader(onBackClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompactChip(
            onClick = onBackClick,
            label = { Text("←", fontSize = 14.sp) },
            colors = ChipDefaults.chipColors(
                backgroundColor = Color(0xFF444444)
            ),
            modifier = Modifier.size(32.dp)
        )

        Text(
            text = "메시지 입력",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White
        )

        Spacer(modifier = Modifier.size(32.dp))
    }
}

@Composable
fun VoiceInputSection(
    inputText: String,
    onVoiceClick: () -> Unit,
    onSwitchToText: () -> Unit,
    onSwitchToEmoji: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (inputText.isNotEmpty()) {
            Card(
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                backgroundPainter = CardDefaults.cardBackgroundPainter(
                    startBackgroundColor = Color(0xFF2C2C2C),
                    endBackgroundColor = Color(0xFF1C1C1C)
                )
            ) {
                Text(
                    text = inputText,
                    fontSize = 12.sp,
                    color = Color.White,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        CompactChip(
            onClick = onVoiceClick,
            modifier = Modifier.size(64.dp),
            label = { Text("🎤", fontSize = 24.sp) },
            colors = ChipDefaults.chipColors(
                backgroundColor = Color(0xFF4CAF50)
            )
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactChip(
                onClick = onSwitchToText,
                label = { Text("텍스트", fontSize = 10.sp) },
                colors = ChipDefaults.chipColors(
                    backgroundColor = Color(0xFF444444)
                )
            )
            CompactChip(
                onClick = onSwitchToEmoji,
                label = { Text("이모티콘", fontSize = 10.sp) },
                colors = ChipDefaults.chipColors(
                    backgroundColor = Color(0xFF444444)
                )
            )
        }
    }
}

@Composable
fun TextInputSection(
    inputText: String,
    onTextChange: (String) -> Unit,
    onSwitchToVoice: () -> Unit,
    onSwitchToEmoji: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Card(
            onClick = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp),
            backgroundPainter = CardDefaults.cardBackgroundPainter(
                startBackgroundColor = Color(0xFF2C2C2C),
                endBackgroundColor = Color(0xFF1C1C1C)
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                BasicTextField(
                    value = inputText,
                    onValueChange = onTextChange,
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 12.sp
                    ),
                    cursorBrush = SolidColor(Color.White),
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
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CompactChip(
                onClick = onSwitchToVoice,
                label = { Text("음성", fontSize = 10.sp) },
                colors = ChipDefaults.chipColors(
                    backgroundColor = Color(0xFF444444)
                )
            )
            CompactChip(
                onClick = onSwitchToEmoji,
                label = { Text("이모티콘", fontSize = 10.sp) },
                colors = ChipDefaults.chipColors(
                    backgroundColor = Color(0xFF444444)
                )
            )
        }
    }
}

@Composable
fun EmojiInputSection(
    onEmojiSelect: (String) -> Unit,
    onSwitchToVoice: () -> Unit,
    onSwitchToText: () -> Unit
) {
    val emojis = listOf("😊", "👍", "❤️", "😂", "🙏", "👏", "😭", "😍", "🤔", "💪", "🎉", "👌")

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            emojis.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { emoji ->
                        CompactChip(
                            onClick = { onEmojiSelect(emoji) },
                            label = { Text(emoji, fontSize = 16.sp) },
                            colors = ChipDefaults.chipColors(
                                backgroundColor = Color(0xFF2C2C2C)
                            ),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CompactChip(
                onClick = onSwitchToVoice,
                label = { Text("음성", fontSize = 10.sp) },
                colors = ChipDefaults.chipColors(
                    backgroundColor = Color(0xFF444444)
                )
            )
            CompactChip(
                onClick = onSwitchToText,
                label = { Text("텍스트", fontSize = 10.sp) },
                colors = ChipDefaults.chipColors(
                    backgroundColor = Color(0xFF444444)
                )
            )
        }
    }
}

@Composable
fun SendButton(
    enabled: Boolean,
    onSend: () -> Unit
) {
    CompactChip(
        onClick = onSend,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        label = {
            Text(
                text = "전송",
                fontSize = 12.sp,
                color = if (enabled) Color.White else Color.Gray
            )
        },
        colors = ChipDefaults.chipColors(
            backgroundColor = if (enabled) Color(0xFF4CAF50) else Color(0xFF444444),
            disabledBackgroundColor = Color(0xFF444444)
        )
    )
}