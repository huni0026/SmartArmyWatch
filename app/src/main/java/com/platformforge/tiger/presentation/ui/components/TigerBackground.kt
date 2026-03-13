package com.platformforge.tiger.presentation.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.wear.compose.material.Icon
import com.platformforge.tiger.R

@Composable
fun TigerBackground() {
    Icon(
        painter = painterResource(id = R.drawable.background),
        contentDescription = null,
        tint = Color.Unspecified,
        modifier = Modifier.fillMaxSize().clip(CircleShape)
    )
}