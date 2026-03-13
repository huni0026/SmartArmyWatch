package com.platformforge.tiger.presentation.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.TimeTextDefaults

@Composable
fun TimeTextWithDate() {
    TimeText(
        timeSource = TimeTextDefaults.timeSource("yyyy-MM-dd h:mm a"),
        timeTextStyle = TextStyle(fontSize = 10.sp),
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}