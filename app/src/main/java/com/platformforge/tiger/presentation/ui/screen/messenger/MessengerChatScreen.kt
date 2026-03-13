package com.platformforge.tiger.presentation.ui.screen.messenger

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowCircleUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.Text
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import com.platformforge.tiger.manager.AuthManager
import com.platformforge.tiger.manager.MessengerWebSocketManager
import com.platformforge.tiger.network.ApiServiceProvider
import com.platformforge.tiger.presentation.theme.TigerColors
import com.platformforge.tiger.presentation.ui.components.TigerChipInput
import com.platformforge.tiger.presentation.ui.components.chat.ChatHeader
import com.platformforge.tiger.presentation.ui.components.chat.ChatInputBar
import com.platformforge.tiger.presentation.ui.components.chat.MessageBubble
import com.platformforge.tiger.service.MessengerSyncService
import com.platformforge.tiger.util.IdGenerator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.text.ifEmpty

data class ChatMessage(
    val id: Int,
    val text: String,
    val isSentByUser: Boolean,
    val timestamp: String,
    val status: MessageStatus = MessageStatus.SENT,
    val clientMsgId: String? = null, // 클라이언트 메시지 ID (사용 안함)
    val serverMsgId: String? = null,  // 서버 메시지 ID
    val senderName: String? = null,  // 발신자 이름 (상대방 메시지에만 사용)
    val senderRank: String = "",  // 발신자 계급 (간부만 해당)
    val createdAt: Long = System.currentTimeMillis()  // 서버 생성 시간 밀리초 (정렬용)
)

enum class MessageStatus {
    SENDING, SENT, DELIVERED, READ, FAILED
}

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun MessengerChatScreenPreview() {
    val navController = rememberSwipeDismissableNavController()
    MessengerChatScreen(navController, "room-123")
}

@Composable
fun MessengerChatScreen(
    navController: NavController,
    roomId: String,
    memberIds: String? = null  // 쉼표로 구분된 memberIds 문자열
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val TAG = "MessengerChatScreen"

    // 임시 대화방 여부 및 실제 conversationId 관리
    val isTempRoom = roomId == "temp" || roomId.isBlank()
    var actualConversationId by remember { mutableStateOf(if (isTempRoom) null else roomId) }
    val memberIdsList = remember {
        memberIds?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
    }

    var newMessage by remember { mutableStateOf("") }
    var roomName by remember { mutableStateOf("채팅방") }

    // WebSocket 연결 상태 및 이벤트 관찰
    val connectionState by MessengerWebSocketManager.connectionState.collectAsStateWithLifecycle()
    val webSocketEvent by MessengerWebSocketManager.events.collectAsStateWithLifecycle()

    var messages by remember {
        mutableStateOf(
            listOf<ChatMessage>()
        )
    }

    // 메시지 로딩 상태 관리
    var isLoadingMessages by remember { mutableStateOf(false) }
    var hasMoreMessages by remember { mutableStateOf(true) }
    var nextCursor by remember { mutableStateOf<String?>(null) }  // nextCursor로 변경 (conversation API 스펙)


    // 초기 로드 완료 여부 추적
    var isInitialLoad by remember { mutableStateOf(true) }

    // 서버 Message를 ChatMessage로 변환하는 헬퍼 함수
    fun convertToChatMessage(serverMsg: com.platformforge.tiger.data.model.messenger.Message): ChatMessage {
        val currentUserId = AuthManager.authState.value.watchId ?: ""
        val isSentByCurrentUser = serverMsg.senderId == currentUserId

        val timestamp = try {
            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
            isoFormat.timeZone = TimeZone.getTimeZone("UTC")
            val date = isoFormat.parse(serverMsg.createdAt)
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(date ?: Date())
        } catch (e: Exception) {
            serverMsg.createdAt
        }

        val createdAtMillis = try {
            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
            isoFormat.timeZone = TimeZone.getTimeZone("UTC")
            isoFormat.parse(serverMsg.createdAt)?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }

        return ChatMessage(
            id = messages.size + 1,
            text = serverMsg.content,
            isSentByUser = isSentByCurrentUser,
            timestamp = timestamp,
            status = MessageStatus.READ,
            serverMsgId = serverMsg.messageId ?: serverMsg.id,
            senderName = if (!isSentByCurrentUser) serverMsg.senderName else null,
            senderRank = if (!isSentByCurrentUser) serverMsg.senderRank ?: "" else "",
            createdAt = createdAtMillis
        )
    }

    // 메시지 전송 함수 (REST API 사용)
    fun sendMessage(content: String) {
        if (content.isBlank()) return

        val clientMsgId = IdGenerator.generateClientMsgId()

        // 비동기로 메시지 전송
        coroutineScope.launch {
            try {
                // 1. 임시 대화방이면 먼저 대화방 생성
                if (actualConversationId == null && memberIdsList.isNotEmpty()) {
                    Log.d(TAG, "Creating new conversation for members: $memberIdsList")
                    val startResponse = ApiServiceProvider.messengerService.startConversation(memberIdsList)

                    if (startResponse != null) {
                        actualConversationId = startResponse.conversationId
                        Log.d(TAG, "Conversation created: ${startResponse.conversationId}")
                    } else {
                        Toast.makeText(context, "대화방 생성 실패", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                }

                // 2. 메시지 전송
                val conversationId = actualConversationId
                if (conversationId != null) {
                    Log.d(TAG, "========================================")
                    Log.d(TAG, "메시지 전송 요청")
                    Log.d(TAG, "Conversation ID: $conversationId")
                    Log.d(TAG, "Client Message ID: $clientMsgId")
                    Log.d(TAG, "내용: ${content.take(50)}${if (content.length > 50) "..." else ""}")

                    val response = ApiServiceProvider.messengerService.sendConversationMessage(
                        conversationId = conversationId,
                        content = content,
                        messageType = "TEXT",
                        clientMsgId = clientMsgId
                    )

                    if (response != null) {
                        Log.d(TAG, "메시지 전송 성공")
                        Log.d(TAG, "Server Message ID: ${response.messageId}")
                        Log.d(TAG, "중복 메시지 여부: ${response.isDuplicate}")
                        Log.d(TAG, "WebSocket으로 msg/new 이벤트 수신 대기 중...")
                        Log.d(TAG, "========================================")
                        // WebSocket을 통해 msg/new 이벤트가 올 것이므로 UI는 자동 업데이트됨
                    } else {
                        Log.e(TAG, "메시지 전송 실패: 응답이 null")
                        Log.d(TAG, "========================================")
                        Toast.makeText(context, "메시지 전송 실패", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Log.e(TAG, "메시지 전송 실패: Conversation ID가 없음")
                    Toast.makeText(context, "대화방 ID가 없습니다", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error sending message", e)
                Toast.makeText(context, "메시지 전송 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        // 입력 필드 초기화
        newMessage = ""
    }

    // 메시지 읽음 처리 헬퍼 함수
    fun markMessageAsReadAsync(messageId: String?) {
        if (messageId.isNullOrEmpty()) return

        coroutineScope.launch {
            try {
                val success = ApiServiceProvider.messengerService.markMessageAsRead(roomId, messageId)
                if (success) {
                    Log.d(TAG, "Message marked as read: $messageId")
                } else {
                    Log.w(TAG, "Failed to mark message as read: $messageId")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error marking message as read: $messageId", e)
            }
        }
    }

    // 과거 메시지 로드 함수 (무한 스크롤)
    fun loadMoreMessages() {
        if (isLoadingMessages || !hasMoreMessages || actualConversationId == null) return

        coroutineScope.launch {
            isLoadingMessages = true
            try {
                Log.d(TAG, "Loading more messages: before=$nextCursor")

                val response = ApiServiceProvider.messengerService.getConversationMessages(
                    conversationId = actualConversationId!!,
                    before = nextCursor,
                    limit = 30
                )

                val olderMessages = response.messages.map { serverMsg ->
                    convertToChatMessage(serverMsg)
                }

                // 기존 메시지에 과거 메시지 추가 후 createdAt 정렬
                messages = (messages + olderMessages).sortedBy { it.createdAt }

                hasMoreMessages = response.hasMore
                nextCursor = response.nextCursor

                Log.d(TAG, "Loaded ${olderMessages.size} more messages, hasMore: ${response.hasMore}, nextCursor: ${response.nextCursor}")

                // 상대방 메시지들 읽음 처리
                val currentUserId = AuthManager.authState.value.watchId ?: ""
                response.messages.forEach { serverMsg ->
                    if (serverMsg.senderId != currentUserId) {
                        val msgId = serverMsg.messageId ?: serverMsg.id
                        markMessageAsReadAsync(msgId)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load more messages", e)
                Toast.makeText(context, "과거 메시지 로드 실패", Toast.LENGTH_SHORT).show()
            } finally {
                isLoadingMessages = false
            }
        }
    }

    // 최신 메시지로 스크롤할지 여부를 추적하는 상태
    var shouldScrollToLatest by remember { mutableStateOf(false) }

    // ScalingLazyListState를 먼저 정의 (스크롤 제어용)
    val scalingLazyListState = rememberScalingLazyListState()

    // 포그라운드 복귀 시 새 메시지 동기화 함수
    fun syncNewMessages() {
        if (actualConversationId == null) {
            Log.d(TAG, "Cannot sync new messages: no conversation ID")
            return
        }

        // 현재 가장 최신 메시지 ID 추출
        val latestMessageId = messages.maxByOrNull { it.createdAt }?.serverMsgId
        if (latestMessageId == null) {
            Log.d(TAG, "Cannot sync new messages: no existing messages")
            return
        }

        coroutineScope.launch {
            try {
                Log.d(TAG, "========================================")
                Log.d(TAG, "Syncing new messages after: $latestMessageId")

                val response = ApiServiceProvider.messengerService.getConversationMessages(
                    conversationId = actualConversationId!!,
                    after = latestMessageId,  // 이 메시지 이후의 신규 메시지만
                    limit = 50
                )

                if (response.messages.isNotEmpty()) {
                    // 중복 체크 (혹시 모를 중복 방지)
                    val newMessages = response.messages.filter { serverMsg ->
                        val msgId = serverMsg.messageId ?: serverMsg.id
                        !messages.any { it.serverMsgId == msgId }
                    }

                    if (newMessages.isNotEmpty()) {
                        Log.d(TAG, "Found ${newMessages.size} new messages")

                        // 새 메시지 변환
                        val convertedMessages = newMessages.map { serverMsg ->
                            val chatMsg = convertToChatMessage(serverMsg)
                            // 디버깅: createdAt과 내용 로깅
                            Log.d(TAG, "  New message: createdAt=${chatMsg.createdAt}, content=${chatMsg.text.take(20)}...")
                            chatMsg
                        }

                        // 새 메시지들만 createdAt으로 정렬
                        val sortedNewMessages = convertedMessages.sortedBy { it.createdAt }

                        // 기존 메시지 뒤에 추가 (전체 재정렬 불필요, after로 가져온 메시지는 이미 최신)
                        messages = messages + sortedNewMessages

                        Log.d(TAG, "Synced ${newMessages.size} new messages")
                        Log.d(TAG, "Total messages after sync: ${messages.size}")

                        // 상대방 메시지 읽음 처리
                        val currentUserId = AuthManager.authState.value.watchId ?: ""
                        newMessages.forEach { serverMsg ->
                            if (serverMsg.senderId != currentUserId) {
                                markMessageAsReadAsync(serverMsg.messageId ?: serverMsg.id)
                            }
                        }

                        // 스크롤 트리거
                        shouldScrollToLatest = true
                    } else {
                        Log.d(TAG, "No new messages (all duplicates)")
                    }
                } else {
                    Log.d(TAG, "No new messages")
                }
                Log.d(TAG, "========================================")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to sync new messages", e)
                Log.d(TAG, "========================================")
            }
        }
    }

    // 초기 설정: 방 정보 및 메시지 로드 (한 번만 실행)
    LaunchedEffect(roomId) {
        Log.d(TAG, "Entering room: $roomId (isTempRoom: $isTempRoom)")

        // 임시 대화방이면 초기 로드 스킵
        if (isTempRoom) {
            Log.d(TAG, "Temporary room - skipping initial setup")
            isLoadingMessages = false
            return@LaunchedEffect
        }

        // 방 정보 가져오기 (이름 표시용)
        launch {
            val room = MessengerSyncService.getRoom(roomId)
            if (room != null) {
                roomName = room.name
            } else {
                // API에서 방 정보 가져오기
                val roomInfo = ApiServiceProvider.messengerService.getRoom(roomId)
                if (roomInfo != null) {
                    roomName = roomInfo.name
                }
            }
        }

        // 초기 메시지 로드
        isLoadingMessages = true
        try {
            Log.d(TAG, "Loading initial messages for conversation: $roomId")

            val response = ApiServiceProvider.messengerService.getConversationMessages(
                conversationId = roomId,
                limit = 30  // 초기 30개
            )

            // 서버 메시지를 ChatMessage로 변환
            val initialMessages = response.messages.map { serverMsg ->
                convertToChatMessage(serverMsg)
            }

            // createdAt 기반 정렬 (오래된 메시지 → 최신 메시지)
            messages = initialMessages.sortedBy { it.createdAt }

            hasMoreMessages = response.hasMore
            nextCursor = response.nextCursor

            Log.d(TAG, "Loaded ${initialMessages.size} initial messages, hasMore: ${response.hasMore}, nextCursor: ${response.nextCursor}")

            // 상대방 메시지들 읽음 처리
            val currentUserId = AuthManager.authState.value.watchId ?: ""
            response.messages.forEach { serverMsg ->
                if (serverMsg.senderId != currentUserId) {
                    val msgId = serverMsg.messageId ?: serverMsg.id
                    markMessageAsReadAsync(msgId)
                }
            }

            // 메시지 로드 직후 즉시 스크롤 시도 (대체 메커니즘)
            if (messages.isNotEmpty()) {
                Log.d(TAG, "Attempting immediate scroll after message load")
                kotlinx.coroutines.delay(300)  // 레이아웃 구성을 위한 짧은 대기
                try {
                    // 충분히 큰 인덱스로 스크롤하여 끝으로 이동
                    val targetIndex = messages.size + 5  // 메시지 수 + 여유분
                    scalingLazyListState.animateScrollToItem(targetIndex)
                    Log.d(TAG, "Immediate scroll initiated to index: $targetIndex")
                } catch (e: Exception) {
                    Log.w(TAG, "Immediate scroll failed, will retry in LaunchedEffect: ${e.message}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load initial messages", e)
            Toast.makeText(context, "메시지 로드 실패", Toast.LENGTH_SHORT).show()
        } finally {
            isLoadingMessages = false
        }
    }

    // 앱 포그라운드/백그라운드 전환 감지
    val lifecycleObserver = remember {
        object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                // 앱이 포그라운드로 복귀
                Log.d(TAG, "App moved to foreground - syncing new messages")
                if (!isInitialLoad && messages.isNotEmpty()) {
                    syncNewMessages()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        ProcessLifecycleOwner.get().lifecycle.addObserver(lifecycleObserver)
        onDispose {
            ProcessLifecycleOwner.get().lifecycle.removeObserver(lifecycleObserver)
        }
    }

    // WebSocket 연결 상태 변경 시 재연결 처리
    LaunchedEffect(connectionState) {
        Log.d(TAG, "ConnectionState changed: $connectionState")

        when (connectionState) {
            is MessengerWebSocketManager.ConnectionState.Disconnected -> {
                // 연결이 끊어져 있으면 재연결 시도
                Log.d(TAG, "WebSocket disconnected, attempting reconnection...")
                val token = AuthManager.getAccessToken()
                if (token != null) {
                    MessengerWebSocketManager.connect(token)
                } else {
                    Toast.makeText(context, "인증 정보가 없습니다", Toast.LENGTH_SHORT).show()
                }
            }
            is MessengerWebSocketManager.ConnectionState.Connecting -> {
                Log.d(TAG, "WebSocket connecting, waiting...")
            }
            is MessengerWebSocketManager.ConnectionState.Error -> {
                val errorMsg = (connectionState as MessengerWebSocketManager.ConnectionState.Error).message
                Log.e(TAG, "WebSocket error: $errorMsg")
                Toast.makeText(context, "연결 오류: $errorMsg", Toast.LENGTH_SHORT).show()
            }
            else -> {}
        }
    }


    // WebSocket 이벤트 처리
    LaunchedEffect(webSocketEvent) {
        when (val event = webSocketEvent) {
            is MessengerWebSocketManager.WebSocketEvent.MessageReceived -> {
                // 현재 방의 메시지인 경우만 추가
                if (event.message.roomId == roomId) {
                    val currentUserId = AuthManager.authState.value.watchId ?: ""
                    val isSentByCurrentUser = event.message.senderId == currentUserId

                    // serverMsgId 중복 체크 (이미 존재하면 무시)
                    val messageIdentifier = event.message.id ?: event.message.messageId
                    val alreadyExists = messages.any { it.serverMsgId == messageIdentifier }

                    if (alreadyExists) {
                        Log.d(TAG, "Message already exists, skipping: messageId=$messageIdentifier")
                    } else {
                        // 타임스탬프 포맷 변환 (ISO 8601 -> HH:mm)
                        val timestamp = try {
                            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
                            isoFormat.timeZone = TimeZone.getTimeZone("UTC")
                            val date = isoFormat.parse(event.message.createdAt)
                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(date ?: Date())
                        } catch (e: Exception) {
                            event.message.createdAt
                        }

                        val createdAtMillis = try {
                            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
                            isoFormat.timeZone = TimeZone.getTimeZone("UTC")
                            isoFormat.parse(event.message.createdAt)?.time ?: System.currentTimeMillis()
                        } catch (e: Exception) {
                            System.currentTimeMillis()
                        }

                        // 내 메시지든 상대방 메시지든 모두 추가
                        val newMsg = ChatMessage(
                            id = messages.size + 1,
                            text = event.message.content,
                            isSentByUser = isSentByCurrentUser,
                            timestamp = timestamp,
                            status = MessageStatus.READ,
                            serverMsgId = event.message.id ?: event.message.messageId,
                            senderName = if (!isSentByCurrentUser) event.message.senderName else null,
                            senderRank = if (!isSentByCurrentUser) event.message.senderRank ?: "" else "",
                            createdAt = createdAtMillis
                        )

                        // createdAt 기반 정렬 후 추가
                        messages = (messages + newMsg).sortedBy { it.createdAt }

                        if (isSentByCurrentUser) {
                            Log.d(TAG, "My message received: messageId=${event.message.id}, createdAt=$createdAtMillis")
                        } else {
                            Log.d(TAG, "Other user message received: senderId=${event.message.senderId}, senderName=${event.message.senderName}, createdAt=$createdAtMillis")
                            // 상대방 메시지 읽음 처리
                            markMessageAsReadAsync(event.message.id ?: event.message.messageId)
                        }
                    }
                }
            }
            is MessengerWebSocketManager.WebSocketEvent.Error -> {
                // WebSocket 에러 처리
                Log.e(TAG, "WebSocket error: ${event.message}")
                Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()

                // 세션 만료 시 로그인 화면으로 이동
                if (event.message.contains("Session expired", ignoreCase = true) ||
                    event.message.contains("Please login again", ignoreCase = true)) {
                    navController.navigate("auth") {
                        popUpTo("home") { inclusive = true }
                    }
                }
            }
            else -> {}
        }
        MessengerWebSocketManager.clearEvents()
    }

    ScreenScaffold(
        scrollState = scalingLazyListState,
        scrollIndicator = { ScrollIndicator(scalingLazyListState) }
    ) {
        ScalingLazyColumn(
            state = scalingLazyListState,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1C1C1C))
        ) {
            item {
                ChatHeader(
                    userName = roomName,
                )
            }

            items(messages) { message ->
                MessageBubble(message = message)
            }

            // 로딩 인디케이터 (과거 메시지 로드 중)
            if (isLoadingMessages) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        androidx.wear.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            }

            item {
                TigerChipInput(
                    remoteInputKey = "message",
                    remoteInputLabel = "메시지를 입력하세요",
                    onValueChange = { newMessage = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = newMessage.ifEmpty { "메시지" },
                                fontSize = 12.sp,
                            )

                            if (newMessage.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Default.ArrowCircleUp,
                                    contentDescription = "보내기",
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            sendMessage(newMessage)
                                        }
                                        .padding(2.dp),
                                    tint = TigerColors.error
                                )
                            }
                        }
                    }
                )
            }
        }
    }

    // 스크롤이 끝에 도달하면 과거 메시지 로드
    LaunchedEffect(scalingLazyListState) {
        snapshotFlow { scalingLazyListState.layoutInfo }
            .collect { layoutInfo ->
                val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull()
                if (lastVisibleItem != null && lastVisibleItem.index >= messages.size - 5) {
                    // 끝에서 5개 남았을 때 미리 로드
                    loadMoreMessages()
                }
            }
    }

    // 초기 로드 완료 시 입력창까지 스크롤
    LaunchedEffect(messages.size, isLoadingMessages) {
        if (messages.isNotEmpty() && isInitialLoad && !isLoadingMessages) {
            Log.d(TAG, "Starting initial scroll: messages=${messages.size}, isInitialLoad=$isInitialLoad")

            // 레이아웃이 완전히 구성될 때까지 대기 (최대 2초)
            var attempts = 0
            val maxAttempts = 20

            while (attempts < maxAttempts) {
                val totalItems = scalingLazyListState.layoutInfo.totalItemsCount
                Log.d(TAG, "Scroll attempt ${attempts + 1}: totalItems=$totalItems, messages=${messages.size}")

                // 레이아웃이 준비됨 (헤더 + 메시지들 + 입력창)
                if (totalItems >= messages.size + 2) {  // 최소 헤더(1) + 메시지들 + 입력창(1)
                    val lastItemIndex = totalItems - 1
                    try {
                        scalingLazyListState.scrollToItem(lastItemIndex)
                        Log.d(TAG, "Initial scroll SUCCESS: scrolled to index $lastItemIndex (totalItems=$totalItems)")
                        isInitialLoad = false
                        break
                    } catch (e: Exception) {
                        Log.e(TAG, "Scroll failed: ${e.message}", e)
                    }
                }

                attempts++
                if (attempts < maxAttempts) {
                    kotlinx.coroutines.delay(100)  // 100ms씩 대기
                }
            }

            // 타임아웃 시에도 반드시 isInitialLoad를 false로 설정
            if (isInitialLoad) {
                Log.w(TAG, "Initial scroll TIMEOUT after $attempts attempts, forcing scroll")
                try {
                    // 강제로 큰 인덱스로 스크롤 시도 (끝으로 이동)
                    scalingLazyListState.animateScrollToItem(messages.size + 10)
                } catch (e: Exception) {
                    Log.e(TAG, "Force scroll also failed: ${e.message}")
                }
                isInitialLoad = false
            }
        }
    }

    // 새 메시지 수신 시 입력창까지 스크롤 (실시간 메시지만)
    LaunchedEffect(messages.lastOrNull()?.serverMsgId) {
        if (!isInitialLoad && messages.isNotEmpty()) {
            Log.d(TAG, "New message detected, attempting scroll")
            // 레이아웃이 준비될 때까지 짧게 대기
            kotlinx.coroutines.delay(50)

            val totalItems = scalingLazyListState.layoutInfo.totalItemsCount
            if (totalItems > 0) {
                val lastItemIndex = totalItems - 1
                try {
                    scalingLazyListState.animateScrollToItem(lastItemIndex)
                    Log.d(TAG, "New message scroll SUCCESS: scrolled to index $lastItemIndex")
                } catch (e: Exception) {
                    Log.e(TAG, "New message scroll failed: ${e.message}")
                }
            } else {
                Log.w(TAG, "New message scroll skipped: totalItems=$totalItems")
            }
        }
    }

    // 포그라운드 복귀 후 신규 메시지 동기화 완료 시 입력창까지 스크롤
    LaunchedEffect(shouldScrollToLatest) {
        if (shouldScrollToLatest && messages.isNotEmpty()) {
            Log.d(TAG, "Synced messages detected, attempting scroll")
            // 레이아웃이 준비될 때까지 짧게 대기
            kotlinx.coroutines.delay(100)

            val totalItems = scalingLazyListState.layoutInfo.totalItemsCount
            if (totalItems > 0) {
                val lastItemIndex = totalItems - 1
                try {
                    scalingLazyListState.animateScrollToItem(lastItemIndex)
                    Log.d(TAG, "Synced messages scroll SUCCESS: scrolled to index $lastItemIndex")
                } catch (e: Exception) {
                    Log.e(TAG, "Synced messages scroll failed: ${e.message}")
                }
            }
            shouldScrollToLatest = false
        }
    }
}
