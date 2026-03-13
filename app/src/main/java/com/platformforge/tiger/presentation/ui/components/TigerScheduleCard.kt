package com.platformforge.tiger.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text

@Composable
fun TigerScheduleCard(
    title: String,
    message: List<String>,
    isLoading: Boolean = false,
    errorMessage: String? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Color(0xFFCCD5CE),
                RoundedCornerShape(6.dp)
            )
            .padding(24.dp)
        , contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.W600,
                color = Color.Black,
                modifier = Modifier.padding(bottom = 8.dp),
                textAlign = TextAlign.Center
            )

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                    }
                }

                message.isNotEmpty() -> {
                    message.forEach { message ->
                        Text(
                            text = message,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.W500,
                            color = Color.Black
                        )
                    }
                }

                errorMessage != null -> {
                    Text(
                        text = errorMessage,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.W500,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}