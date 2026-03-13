package com.platformforge.tiger.presentation.ui.components

import android.R
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.CheckboxButton
import androidx.wear.compose.material3.CheckboxButtonColors
import androidx.wear.compose.material3.CheckboxButtonDefaults
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text

@Composable
fun TigerCheckboxButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CheckboxButtonDefaults.checkboxButtonShape,
    colors: CheckboxButtonColors = CheckboxButtonDefaults.checkboxButtonColors(),
    contentPadding: PaddingValues = CheckboxButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    transformation: SurfaceTransformation? = null,
    icon: @Composable (BoxScope.() -> Unit)? = null,
    secondaryLabel: @Composable (RowScope.() -> Unit)? = null,
    label: String,
) {
    CheckboxButton (
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = CheckboxButtonDefaults.checkboxButtonColors(
            uncheckedContainerColor = Color(0xFF95A89A),
            uncheckedContentColor = Color(0xFF597462),
            checkedContainerColor = Color.White,
            checkedContentColor = Color(0xFF1C402A),
            checkedBoxColor = Color(0xFF95A89A),
        ),
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        transformation = transformation,
        icon = icon,
        secondaryLabel = secondaryLabel,
    ) {
        val color = when(checked) {
            true -> Color(0xFF1C402A)
            false -> Color(0xFF597462)
        }
        Text(
            text = label,
            color = color,
            fontSize = 12.sp,
            softWrap = true,
            lineHeight = 14.sp
        )
    }
}