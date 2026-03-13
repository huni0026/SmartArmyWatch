package com.platformforge.tiger.presentation.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.google.android.horologist.compose.tools.ThemeColors

@Composable
fun EdgeButtonText(title: String, onClick: (() -> Unit)? = null) {
    Text(text = title
        , fontSize = 18.sp
        , fontWeight = FontWeight.W900
        , color = MaterialTheme.colors.onPrimary)
}