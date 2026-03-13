package com.platformforge.tiger.presentation.ui.components

import android.app.RemoteInput
import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipBorder
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.input.RemoteInputIntentHelper
import androidx.wear.input.wearableExtender
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.presentation.theme.TigerWatchTheme

@Composable
fun TigerChipInput(
    label: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    secondaryLabel: (@Composable RowScope.() -> Unit)? = null,
    icon: (@Composable BoxScope.() -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    contentPadding: PaddingValues = ChipDefaults.ContentPadding,
    shape: Shape = androidx.wear.compose.material.MaterialTheme.shapes.large,
    border: ChipBorder = ChipDefaults.chipBorder(),
    // RemoteInput 파라미터
    remoteInputKey: String? = null,
    remoteInputLabel: String? = null,
    onValueChange: ((String) -> Unit)? = null,
    keyboardFirst: Boolean = true,
    skipVoice: Boolean = true,
    emojisAllowed: Boolean = false,
    imeAction: Int = EditorInfo.IME_ACTION_NEXT,
    inputType: Int = InputType.TYPE_CLASS_TEXT,

) {
    // RemoteInput 모드인 경우 launcher 설정
    val remoteInputLauncher = if (remoteInputKey != null) {
        rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            // result.data가 null인지 먼저 체크 (사용자가 취소한 경우)
            if (result.data != null) {
                val results = RemoteInput.getResultsFromIntent(result.data)
                val inputValue = results?.getCharSequence(remoteInputKey)?.toString()
                if (!inputValue.isNullOrEmpty()) {
                    onValueChange?.invoke(inputValue)
                }
            }
            // 취소된 경우 아무 동작 없음
        }
    } else {
        null
    }

    // 실제 onClick 동작 결정
    val finalOnClick: () -> Unit = when {
        // RemoteInput 모드
        remoteInputKey != null && remoteInputLabel != null -> {
            {
                val intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
                val remoteInputs = listOf(
                    RemoteInput.Builder(remoteInputKey)
                        .setLabel(remoteInputLabel)
                        .wearableExtender {
                            setEmojisAllowed(emojisAllowed)
                            setInputActionType(imeAction)
                        }
                        .build()
                )
                RemoteInputIntentHelper.putRemoteInputsExtra(intent, remoteInputs)

                // 키보드 우선 설정
                if (keyboardFirst) {
                    intent.putExtra("android.support.wearable.input.extra.KEY_BOARD_FIRST", true)
                }
                // 음성 입력 비활성화
                if (skipVoice) {
                    intent.putExtra("android.support.wearable.input.extra.SKIP_VOICE", true)
                }
                // 입력 타입 설정 (숫자 키보드 등)
                intent.putExtra("android.support.wearable.input.extra.INPUT_TYPE", inputType)

                remoteInputLauncher?.launch(intent)
            }
        }
        // 기존 onClick 모드 (하위 호환성)
        onClick != null -> onClick
        // 기본값
        else -> { {} }
    }

    Chip(
        onClick = finalOnClick,
        label = label,
        modifier = modifier.padding(vertical = 2.dp)
            .fillMaxWidth(),
        secondaryLabel = secondaryLabel,
        icon = icon,
        colors = ChipDefaults.chipColors(
            backgroundColor = TigerColors.primary,
            contentColor = TigerColors.onPrimary,
        ),
        enabled = enabled,
        interactionSource = interactionSource,
        contentPadding = contentPadding,
        shape = shape,
        border = border,
    )
}