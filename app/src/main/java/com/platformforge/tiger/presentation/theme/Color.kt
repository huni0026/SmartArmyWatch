package com.platformforge.tiger.presentation.theme

import androidx.compose.ui.graphics.Color

object TigerColors {
    val uncheckedBackground = Color(0xFF123456)
    val checkedBackground = Color(0xFF223344)

    val primary = Color(0xFFFAFBFA)     // 주로 강조가 필요한 UI(예: 버튼, 선택 상태, 주요 액션)에 배경색/포인트로 사용됩니다.
    val onPrimary = Color(0xFF282828)   // 색 위에 올라가는 내용물 색(텍스트, 아이콘, 선 등).
    val primaryContainer = Color(0xFFDADADA)    // primary의 “톤을 낮춘 컨테이너용 배경” 역할.
    val onPrimaryContainer = Color(0xFF989898)

    val secondary = Color.Black
    val onSecondary = Color.White
    val secondaryContainer = Color(0xFF388E3C)
    val onSecondaryContainer = Color.White

    val tertiary = Color(0xFFE18600)
    val onTertiary = Color(0xFFE18600)
    val tertiaryContainer = Color(0xFF1B5E20)
    val onTertiaryContainer = Color.White

    val error = Color(0xFFFF5252)
    val onError = Color.White
    val errorContainer = Color(0xFFD32F2F)
    val onErrorContainer = Color.White

    val background = Color(0xFF2A5034)
    val onBackground = Color.White

    val surface = Color(0xFFCCD5CE)
    val onSurface = Color.Black
    val surfaceVariant = Color(0xFF24463C)
    val onSurfaceVariant = Color.Black
    val surfaceContainerHigh = Color(0xFFCCD5CE)
    val surfaceContainerLow = Color(0xFFCCD5CE)
    val surfaceContainer = Color(0xFF24463C)

    val outline = Color(0xFF6B7A6E)
    val outlineVariant = Color(0xFF4A5D4E)
}