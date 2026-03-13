package com.platformforge.tiger.service

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.platformforge.tiger.data.model.messenger.Conversation
import com.platformforge.tiger.data.model.messenger.Room
import com.platformforge.tiger.manager.MessengerWebSocketManager
import com.platformforge.tiger.network.ApiServiceProvider
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.Instant
import java.time.format.DateTimeFormatter

/**
 * 메신저 대화/방 목록 동기화 서비스
 *
 * 새 API (Conversation)와 레거시 API (Room) 모두 지원
 */
object MessengerSyncService {
    private const val TAG = "MessengerSync"
    private const val SYNC_INTERVAL = 30000L // 30초

    // DataStore for sync metadata
    private val Context.syncDataStore by preferencesDataStore(name = "messenger_sync")
    private val LAST_SYNC_TIME_KEY = stringPreferencesKey("last_sync_time")

    private var syncJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // 동기화 상태
    sealed class SyncState {
        object Idle : SyncState()
        object Syncing : SyncState()
        data class Success(val roomsCount: Int) : SyncState()
        data class Error(val message: String) : SyncState()
    }

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    // 새 API - 대화 목록
    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    // 레거시 API - 방 목록 (하위 호환성 유지)
    private val _rooms = MutableStateFlow<List<Room>>(emptyList())
    val rooms: StateFlow<List<Room>> = _rooms.asStateFlow()

    /**
     * 동기화 시작
     */
    fun startSync(context: Context) {
        Log.d(TAG, "Starting sync service")

        // 초기 동기화
        syncNow(context)

        // 주기적 동기화 시작
        startPeriodicSync(context)
    }

    /**
     * 동기화 중지
     */
    fun stopSync() {
        Log.d(TAG, "Stopping sync service")
        syncJob?.cancel()
        syncJob = null
    }

    /**
     * 즉시 동기화
     */
    fun syncNow(context: Context) {
        scope.launch {
            performSync(context)
        }
    }

    /**
     * 주기적 동기화
     */
    private fun startPeriodicSync(context: Context) {
        syncJob?.cancel()
        syncJob = scope.launch {
            while (isActive) {
                delay(SYNC_INTERVAL)
                performSync(context)
            }
        }
    }

    /**
     * 실제 동기화 수행 (스마트 재시도 포함)
     */
    private suspend fun performSync(context: Context) {
        if (_syncState.value is SyncState.Syncing) {
            Log.d(TAG, "Already syncing, skipping...")
            return
        }

        _syncState.value = SyncState.Syncing

        // 스마트 재시도가 포함된 API 호출
        val result = ApiServiceProvider.messengerService.getConversationsWithRetry()

        result.fold(
            onSuccess = { conversations ->
                Log.d(TAG, "Sync successful. Conversations count: ${conversations.size}")

                // 대화 목록 업데이트
                _conversations.value = conversations

                // UI 호환성을 위한 Room 변환
                convertToRoomsForUI(conversations)

                // 동기화 시간 저장
                saveLastSyncTime(context)

                _syncState.value = SyncState.Success(conversations.size)
            },
            onFailure = { error ->
                Log.e(TAG, "Sync failed: ${error.message}", error)
                _syncState.value = SyncState.Error(error.message ?: "Unknown error")
            }
        )
    }

    /**
     * UI 호환성을 위해 Conversation -> Room 변환
     */
    private fun convertToRoomsForUI(conversations: List<Conversation>) {
        val rooms = conversations.map { conversation ->
            Room(
                roomId = conversation.conversationId,
                name = conversation.customName ?: "대화",
                description = null,
                memberCount = 0,
                lastMessage = conversation.lastMessage?.let { content ->
                    com.platformforge.tiger.data.model.messenger.SimplifiedMessage(
                        content = content,
                        createdAt = conversation.lastMessageAt ?: ""
                    )
                },
                unreadCount = conversation.unreadCount,
                createdAt = conversation.lastMessageAt ?: ""
            )
        }

        _rooms.value = rooms

        Log.d(TAG, "Converted ${conversations.size} conversations to rooms for UI")
    }

    /**
     * 방 목록에 방 추가 (WebSocket 이벤트로부터)
     */
    fun addRoom(room: Room) {
        val currentRooms = _rooms.value.toMutableList()
        if (!currentRooms.any { it.roomId == room.roomId }) {
            currentRooms.add(room)
            _rooms.value = currentRooms
        }
    }

    /**
     * 방 정보 업데이트
     */
    fun updateRoom(room: Room) {
        val currentRooms = _rooms.value.toMutableList()
        val index = currentRooms.indexOfFirst { it.roomId == room.roomId }
        if (index >= 0) {
            currentRooms[index] = room
            _rooms.value = currentRooms
        } else {
            addRoom(room)
        }
    }

    /**
     * 특정 방 가져오기
     */
    fun getRoom(roomId: String): Room? {
        return _rooms.value.find { it.roomId == roomId }
    }

    /**
     * 방 삭제
     */
    fun removeRoom(roomId: String) {
        val currentRooms = _rooms.value.toMutableList()
        currentRooms.removeAll { it.roomId == roomId }
        _rooms.value = currentRooms
    }

    /**
     * 마지막 동기화 시간 가져오기
     */
    private suspend fun getLastSyncTime(context: Context): String? {
        return context.syncDataStore.data
            .map { preferences ->
                preferences[LAST_SYNC_TIME_KEY]
            }
            .firstOrNull()
    }

    /**
     * 마지막 동기화 시간 저장
     */
    private suspend fun saveLastSyncTime(context: Context) {
        val now = Instant.now().toString()
        context.syncDataStore.edit { preferences ->
            preferences[LAST_SYNC_TIME_KEY] = now
        }
    }

    /**
     * 동기화 상태 초기화
     */
    suspend fun clearSyncData(context: Context) {
        context.syncDataStore.edit { preferences ->
            preferences.remove(LAST_SYNC_TIME_KEY)
        }
        _rooms.value = emptyList()
        _syncState.value = SyncState.Idle
    }
}