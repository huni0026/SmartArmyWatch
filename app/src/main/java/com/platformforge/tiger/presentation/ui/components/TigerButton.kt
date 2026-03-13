package com.platformforge.tiger.presentation.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Text
import com.platformforge.tiger.presentation.theme.TigerColors

/**
 * 선택 가능한 버튼 컴포넌트
 *
 * @param text 버튼에 표시할 텍스트
 * @param selected 선택 상태
 * @param onClick 클릭 핸들러
 * @param modifier Modifier
 * @param enabled 활성화 여부
 */
@Composable
fun TigerButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .padding(4.dp),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) TigerColors.primary else TigerColors.primaryContainer,
            contentColor = if (selected) TigerColors.onPrimary else TigerColors.onPrimaryContainer
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = FontWeight.W700,
                textAlign = TextAlign.Center
            )
        }
    }
}
