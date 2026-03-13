package com.platformforge.tiger.dto

import androidx.compose.ui.graphics.vector.ImageVector

data class RadialMenuItem(
    val label: String,
    val icon: ImageVector? = null,
    val drawableRes: Int? = null,
    val onClick: () -> Unit = {},
    val onLongPress: () -> Unit = {}
)