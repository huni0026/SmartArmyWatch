package com.platformforge.tiger.presentation.ui.screen.messenger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import androidx.wear.compose.material3.Icon
import com.platformforge.tiger.data.model.messenger.UserSearchResult
import com.platformforge.tiger.network.ApiServiceProvider
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.presentation.ui.components.TigerIconButton
import com.platformforge.tiger.presentation.ui.components.chat.ChatUserItem
import kotlinx.coroutines.launch

@Composable
fun MessengerSelectScreen(navController: NavController) {
    var searchResults by remember { mutableStateOf<List<UserSearchResult>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var selectedUsers by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isCreatingRoom by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // 초기 사용자 목록 로드 (검색어가 없을 때)
    LaunchedEffect(Unit) {
        isLoading = true
        // 초기에는 모든 사용자 검색 (빈 query로)
        searchResults = ApiServiceProvider.messengerService.searchUsers(
            query = null,
            type = "all",
            limit = 50
        )
        isLoading = false
    }

    val listState = rememberScalingLazyListState()

    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) }
    ) {
        ScalingLazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 24.dp,
                bottom = 40.dp,
                start = 8.dp,
                end = 8.dp
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "대화상대 선택",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )

                    TigerIconButton(
                        onClick = {
                            if (selectedUsers.isNotEmpty() && !isCreatingRoom) {
                                isCreatingRoom = true
                                coroutineScope.launch {
                                    try {
                                        val memberIds = selectedUsers.toList()

                                        // 1. 기존 대화방이 있는지 검색
                                        val existingConversationId = ApiServiceProvider.messengerService.searchConversation(memberIds)

                                        // 2. 대화방으로 이동 (기존 대화방 또는 임시 대화방)
                                        val targetConversationId = existingConversationId ?: "temp"
                                        val memberIdsParam = memberIds.joinToString(",")

                                        navController.navigate("messenger_chat/$targetConversationId?memberIds=$memberIdsParam") {
                                            popUpTo("messenger_select") { inclusive = true }
                                        }
                                    } catch (e: Exception) {
                                        // 에러 처리
                                        e.printStackTrace()
                                    } finally {
                                        isCreatingRoom = false
                                    }
                                }
                            }
                        },
                        enabled = selectedUsers.isNotEmpty() && !isCreatingRoom
                    ) {
                        if (isCreatingRoom) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "대화 시작",
                                modifier = Modifier.size(24.dp),
                                tint = TigerColors.onPrimary
                            )
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            } else {
                if (searchResults.isEmpty() && !isLoading) {
                    item {
                        Text(
                            text = "사용자 목록을 불러오는 중...",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.5f),
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(searchResults) { user ->
                        ChatUserItem(
                            user = user,
                            isSelected = selectedUsers.contains(user.userId),
                            onClick = {
                                if (selectedUsers.contains(user.userId)) {
                                    selectedUsers = selectedUsers - user.userId
                                } else {
                                    selectedUsers = selectedUsers + user.userId
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
