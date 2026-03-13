package com.platformforge.tiger.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Text


@Composable
fun TigerBigButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    text: String
) {

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .width(80.dp)
            .height(100.dp)
            .background(
                color = Color.Transparent,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(2.dp)
            ).size(ButtonDefaults.LargeButtonSize),
        colors = ButtonDefaults.buttonColors(
            disabledBackgroundColor = Color(0xFF95A89A),
            disabledContentColor = Color(0xFF597462),
            backgroundColor = Color.White,
            contentColor = Color(0xFF1C402A)
        ),
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.W700,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
    }
}