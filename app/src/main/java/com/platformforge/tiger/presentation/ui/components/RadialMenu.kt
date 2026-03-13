package com.platformforge.tiger.presentation.ui.components

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.Text
import com.platformforge.tiger.dto.RadialMenuItem
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RadialMenu(
    items: List<RadialMenuItem>,
    buttonSizeDp: Dp = 44.dp,
    edgePaddingDp: Dp = 6.dp,
    startAngleDeg: Float = -90f
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val buttonSizePx = with(density) { buttonSizeDp.toPx() }
    val edgePaddingPx = with(density) { edgePaddingDp.toPx() }
    val step = 360f / items.size

    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            items.forEach { item ->
                Box(
                    modifier = Modifier
                        .size(buttonSizeDp)
                        .background(
                            color = Color(0xFF4F3D00),
                            shape = CircleShape
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = {
                                    Log.d("RadialMenu", "onLongPress 감지됨 - ${item.label}")
                                    item.onLongPress()
                                },
                                onTap = {
                                    Log.d("RadialMenu", "onTap 감지됨 - ${item.label}")
                                    item.onClick()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        when {
                            item.icon != null -> Icon(
                                item.icon,
                                contentDescription = item.label,
                                modifier = Modifier.size(24.dp),
                                tint = Color.White
                            )
                            item.drawableRes != null -> Icon(
                                painter = painterResource(id = item.drawableRes),
                                contentDescription = item.label,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = item.label,
                            fontSize = 8.sp,
                            textAlign = TextAlign.Center,
                            color = Color.White
                        )
                    }
                }
            }
        }
    ) { measurables, constraints ->
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val centerX = width / 2f
        val centerY = height / 2f
        val radius = (min(width, height) / 2f) - (buttonSizePx / 2f) - edgePaddingPx

        val buttonConstraints = constraints.copy(
            minWidth = buttonSizePx.toInt(), maxWidth = buttonSizePx.toInt(),
            minHeight = buttonSizePx.toInt(), maxHeight = buttonSizePx.toInt()
        )
        val placeables = measurables.map { it.measure(buttonConstraints) }

        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEachIndexed { index, p ->
                val angleRad = Math.toRadians((startAngleDeg + step * index).toDouble())
                val x = (centerX + radius * cos(angleRad)).toFloat()
                val y = (centerY + radius * sin(angleRad)).toFloat()
                val left = (x - p.width / 2f).roundToInt()
                val top = (y - p.height / 2f).roundToInt()
                p.place(left, top)
            }
        }
    }
}