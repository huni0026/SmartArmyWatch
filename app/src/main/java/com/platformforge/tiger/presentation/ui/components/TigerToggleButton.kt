package com.platformforge.tiger.presentation.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.ToggleButton
import androidx.wear.compose.material.ToggleButtonColors
import androidx.wear.compose.material.ToggleButtonDefaults
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.presentation.theme.TigerColors

@Composable
fun TigerToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ToggleButtonColors = ToggleButtonDefaults.toggleButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = CircleShape,
    role: Role = ToggleButtonDefaults.DefaultRole,
    label: String,
) {
    ToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.padding(vertical = 2.dp)
            .fillMaxWidth(),
        colors = ToggleButtonDefaults.toggleButtonColors(
            uncheckedBackgroundColor = TigerColors.primaryContainer,
            uncheckedContentColor = TigerColors.onPrimaryContainer,
            checkedBackgroundColor = TigerColors.primary,
            checkedContentColor = TigerColors.onPrimary,
        ),
    ) {
        val color = when(checked) {
            true -> TigerColors.onPrimary
            false -> TigerColors.onPrimaryContainer
        }
        Text(text = label
            , color = color
            , fontSize = 14.sp
            , fontWeight = FontWeight.W700
            , textAlign = TextAlign.Center)
    }
}