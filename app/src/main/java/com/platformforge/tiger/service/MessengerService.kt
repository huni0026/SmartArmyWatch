package com.platformforge.tiger.service

import android.util.Log
import com.platformforge.tiger.data.model.messenger.*
import com.platformforge.tiger.network.ApiConstants
import com.platformforge.tiger.network.MessengerRetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 메신저 서비스 구현
 *
 * Retrofit 인터페이스를 래핑하여 비즈니스 로직과 에러 처리를 담당
 */
class MessengerService {

    companion object {
        private const val TAG = "MessengerService"
    }

    private val api: MessengerRetrofitService by lazy {
        MessengerRetrofitClient.createService(MessengerRetrofitService::class.java)
    }

    // ===== 대화 관련 =====

    /**
     * 대화방 검색
     * 대화 상대를 선택했을 때 기존 대화방이 있는지 검색
     *
     * @param memberIds 멤버 ID 리스트
     * @return conversationId (대화방이 없으면 null)
     */
    suspend fun searchConversation(memberIds: List<String>): String? = withContext(Dispatchers.IO) {
        try {
            // memberIds를 JSON 문자열 배열로 인코딩
            val memberIdsJson = com.google.gson.Gson().toJson(memberIds)

            Log.d(TAG, "========================================")
            Log.d(TAG, "Searching conversation")
            Log.d(TAG, "  - memberIds: $memberIds")
            Log.d(TAG, "  - encoded: $memberIdsJson")

            val response = api.searchConversation(memberIdsJson)

            Log.d(TAG, "Response: HTTP ${response.code()} - ${response.message()}")

            if (response.isSuccessful) {
                val conversationId = response.body()?.conversationId
                Log.d(TAG, "Success: conversationId=$conversationId")
                Log.d(TAG, "========================================")
                conversationId
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "Failed: HTTP ${response.code()} - ${response.message()}")
                if (errorBody != null) {
                    Log.e(TAG, "Error Body: $errorBody")
                }
                Log.d(TAG, "========================================")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error searching conversation", e)
            Log.d(TAG, "========================================")
            null
        }
    }

    /**
     * 대화 목록 조회 (스마트 재시도 포함)
     * 정렬: pinned_at DESC, last_message_at DESC (서버에서 처리됨)
     *
     * @param maxRetries 최대 재시도 횟수 (기본 1회)
     * @return Result<List<Conversation>> - 성공 시 대화 목록, 실패 시 에러
     */
    suspend fun getConversationsWithRetry(
        maxRetries: Int = 1
    ): Result<List<Conversation>> = withContext(Dispatchers.IO) {
        var attempt = 0
        var lastError: Throwable? = null
        var lastHttpCode: Int? = null

        while (attempt <= maxRetries) {
            try {
                Log.d(TAG, "========================================")
                Log.d(TAG, "Getting conversations - Attempt ${attempt + 1}/${maxRetries + 1}")

                // 재시도가 아닌 경우에만 상세 로그
                if (attempt == 0) {
                    val baseUrl = ApiConstants.BaseUrl.MESSENGER_API
                    val endpoint = ApiConstants.MessengerEndpoints.CONVERSATIONS
                    Log.d(TAG, "Request URL: $baseUrl$endpoint")

                    if (com.platformforge.tiger.manager.AuthManager.isInitialized()) {
                        val authState = com.platformforge.tiger.manager.AuthManager.authState.value
                        Log.d(TAG, "AuthManager: isLoggedIn=${authState.isLoggedIn}")
                    }
                }

                val response = api.getConversations()

                Log.d(TAG, "Response: HTTP ${response.code()} - ${response.message()}")

                if (response.isSuccessful) {
                    val conversations = response.body()?.conversations ?: emptyList()
                    Log.d(TAG, "Success: Retrieved ${conversations.size} conversations")
                    Log.d(TAG, "========================================")
                    return@withContext Result.success(conversations)
                } else {
                    // 에러 응답 처리
                    val errorBody = response.errorBody()?.string()
                    val httpCode = response.code()
                    lastHttpCode = httpCode

                    Log.e(TAG, "Failed: HTTP $httpCode - ${response.message()}")
                    if (errorBody != null) {
                        Log.e(TAG, "Error Body: $errorBody")
                    }

                    // AUTH_FAILED 에러는 재시도하지 않음
                    if (com.platformforge.tiger.network.RetryPolicy.isAuthFailedError(errorBody)) {
                        Log.w(TAG, "AUTH_FAILED detected - stopping retry")
                        Log.d(TAG, "========================================")
                        return@withContext Result.failure(
                            Exception("AUTH_FAILED: Authentication failed")
                        )
                    }

                    // 재시도 정책 확인
                    val exception = Exception("HTTP $httpCode: ${response.message()}")
                    lastError = exception

                    if (attempt < maxRetries) {
                        val retryAction = com.platformforge.tiger.network.RetryPolicy.shouldRetry(
                            exception, httpCode
                        )

                        when (retryAction) {
                            is com.platformforge.tiger.network.RetryPolicy.RetryAction.ImmediateRetry -> {
                                Log.d(TAG, "Immediate retry...")
                                attempt++
                                continue
                            }
                            is com.platformforge.tiger.network.RetryPolicy.RetryAction.DelayedRetry -> {
                                Log.d(TAG, "Delayed retry after ${retryAction.delayMillis}ms...")
                                kotlinx.coroutines.delay(retryAction.delayMillis)
                                attempt++
                                continue
                            }
                            is com.platformforge.tiger.network.RetryPolicy.RetryAction.NoRetry -> {
                                Log.d(TAG, "No retry policy - stopping")
                                break
                            }
                        }
                    } else {
                        break
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception: ${e.javaClass.simpleName} - ${e.message}")
                lastError = e

                if (attempt < maxRetries) {
                    val retryAction = com.platformforge.tiger.network.RetryPolicy.shouldRetry(e, lastHttpCode)

                    when (retryAction) {
                        is com.platformforge.tiger.network.RetryPolicy.RetryAction.ImmediateRetry -> {
                            Log.d(TAG, "Network error - immediate retry...")
                            attempt++
                            continue
                        }
                        is com.platformforge.tiger.network.RetryPolicy.RetryAction.DelayedRetry -> {
                            Log.d(TAG, "Delayed retry after ${retryAction.delayMillis}ms...")
                            kotlinx.coroutines.delay(retryAction.delayMillis)
                            attempt++
                            continue
                        }
                        is com.platformforge.tiger.network.RetryPolicy.RetryAction.NoRetry -> {
                            Log.d(TAG, "No retry for this error - stopping")
                            break
                        }
                    }
                } else {
                    break
                }
            }
        }

        // 모든 재시도 실패
        Log.e(TAG, "All retry attempts failed")
        Log.d(TAG, "========================================")
        Result.failure(lastError ?: Exception("Unknown error"))
    }

    // ===== 대화방 관련 =====

    /**
     * 대화방 시작
     * POST /api/conversation/start
     */
    suspend fun startConversation(
        memberIds: List<String>
    ): StartConversationResponse? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "========================================")
            Log.d(TAG, "Starting conversation with members: $memberIds")

            val request = StartConversationRequest(memberIds = memberIds)
            val response = api.startConversation(request)

            Log.d(TAG, "Response: HTTP ${response.code()} - ${response.message()}")

            if (response.isSuccessful) {
                val conversationId = response.body()?.conversationId
                Log.d(TAG, "Conversation started successfully: $conversationId")
                Log.d(TAG, "========================================")
                response.body()
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "Failed to start conversation: ${response.code()} - ${response.message()}")
                if (errorBody != null) {
                    Log.e(TAG, "Error Body: $errorBody")
                }
                Log.d(TAG, "========================================")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting conversation", e)
            Log.d(TAG, "========================================")
            null
        }
    }

    /**
     * 대화방 메시지 전송 (REST API)
     * POST /api/conversation/:id/messages
     */
    suspend fun sendConversationMessage(
        conversationId: String,
        content: String,
        messageType: String = "TEXT",
        clientMsgId: String
    ): SendConversationMessageResponse? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "========================================")
            Log.d(TAG, "Sending message to conversation: $conversationId")
            Log.d(TAG, "  - content: $content")
            Log.d(TAG, "  - messageType: $messageType")
            Log.d(TAG, "  - clientMsgId: $clientMsgId")

            val request = SendConversationMessageRequest(
                content = content,
                messageType = messageType,
                clientMsgId = clientMsgId
            )

            val response = api.sendConversationMessage(conversationId, request)

            Log.d(TAG, "Response: HTTP ${response.code()} - ${response.message()}")

            if (response.isSuccessful) {
                val body = response.body()
                Log.d(TAG, "Message sent successfully:")
                Log.d(TAG, "  - messageId: ${body?.messageId}")
                Log.d(TAG, "  - conversationId: ${body?.conversationId}")
                Log.d(TAG, "  - isDuplicate: ${body?.isDuplicate}")
                Log.d(TAG, "========================================")
                body
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "Failed to send message: ${response.code()} - ${response.message()}")
                if (errorBody != null) {
                    Log.e(TAG, "Error Body: $errorBody")
                }
                Log.d(TAG, "========================================")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error sending message", e)
            Log.d(TAG, "========================================")
            null
        }
    }

    /**
     * 특정 채팅방 조회
     */
    suspend fun getRoom(roomId: String): Room? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Getting room: $roomId")

            val response = api.getRoom(roomId)

            if (response.isSuccessful) {
                Log.d(TAG, "Room retrieved successfully: $roomId")
                response.body()
            } else {
                Log.e(TAG, "Failed to get room: ${response.code()} - ${response.message()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting room", e)
            null
        }
    }

    /**
     * 채팅방 삭제
     */
    suspend fun deleteRoom(roomId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Deleting room: $roomId")

            val response = api.deleteRoom(roomId)

            if (response.isSuccessful) {
                Log.d(TAG, "Room deleted successfully: $roomId")
                true
            } else {
                Log.e(TAG, "Failed to delete room: ${response.code()} - ${response.message()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting room", e)
            false
        }
    }

    // ===== 메시지 관련 =====

    /**
     * 대화 메시지 목록 조회 (Conversation 기반, 커서 페이지네이션)
     * GET /api/conversation/:id/messages
     *
     * @param conversationId 대화 ID (ULID)
     * @param before 이 메시지 ID 이전의 메시지 조회 (페이지네이션 커서)
     * @param after 이 메시지 ID 이후의 메시지 조회 (신규 메시지 동기화용)
     * @param limit 조회할 메시지 수 (기본 50, 최대 100)
     * @return ConversationMessagesResponse - ULID 정순 정렬 (오래된 → 최신)
     */
    suspend fun getConversationMessages(
        conversationId: String,
        before: String? = null,
        after: String? = null,
        limit: Int = 50
    ): ConversationMessagesResponse = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "========================================")
            Log.d(TAG, "GET /api/conversation/{id}/messages - REQUEST")
            Log.d(TAG, "  - conversationId: $conversationId")
            Log.d(TAG, "  - before: $before")
            Log.d(TAG, "  - after: $after")
            Log.d(TAG, "  - limit: $limit")

            val response = api.getConversationMessages(conversationId, limit, before, after)

            Log.d(TAG, "GET /api/conversation/{id}/messages - RESPONSE")
            Log.d(TAG, "  - HTTP Code: ${response.code()}")
            Log.d(TAG, "  - isSuccessful: ${response.isSuccessful}")

            if (response.isSuccessful) {
                val result = response.body() ?: ConversationMessagesResponse(emptyList(), false, null)
                Log.d(TAG, "  - Messages count: ${result.messages.size}")
                Log.d(TAG, "  - hasMore: ${result.hasMore}")
                Log.d(TAG, "  - nextCursor: ${result.nextCursor}")

                // 각 메시지 상세 로그
                result.messages.forEachIndexed { index, msg ->
                    Log.d(TAG, "  Message[$index]:")
                    Log.d(TAG, "    - messageId: ${msg.messageId}")
                    Log.d(TAG, "    - senderId: ${msg.senderId}")
                    Log.d(TAG, "    - senderName: ${msg.senderName}")
                    Log.d(TAG, "    - senderRank: ${msg.senderRank}")
                    Log.d(TAG, "    - messageType: ${msg.messageType}")
                    Log.d(TAG, "    - content: ${msg.content}")
                    Log.d(TAG, "    - createdAt: ${msg.createdAt}")
                    Log.d(TAG, "    - isDeleted: ${msg.isDeleted}")
                }
                Log.d(TAG, "========================================")
                result
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "  - Error Body: $errorBody")
                Log.d(TAG, "========================================")
                ConversationMessagesResponse(emptyList(), false, null)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting conversation messages", e)
            Log.d(TAG, "========================================")
            ConversationMessagesResponse(emptyList(), false, null)
        }
    }

    /**
     * 메시지 목록 조회 (Room 기반, 커서 기반 페이지네이션)
     * @deprecated Use getConversationMessages() instead
     * @param roomId 방 ID
     * @param before 이 메시지 이전 조회 (과거 방향 스크롤)
     * @param after 이 메시지 이후 조회 (최신 방향)
     * @param limit 조회할 메시지 수 (기본 50, 최대 100)
     */
    @Deprecated("Use getConversationMessages() instead", ReplaceWith("getConversationMessages(conversationId, before, limit)"))
    suspend fun getMessages(
        roomId: String,
        before: String? = null,
        after: String? = null,
        limit: Int = 50
    ): MessagesResponse = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "========================================")
            Log.d(TAG, "GET /api/rooms/{roomId}/messages - REQUEST")
            Log.d(TAG, "  - roomId: $roomId")
            Log.d(TAG, "  - before: $before")
            Log.d(TAG, "  - after: $after")
            Log.d(TAG, "  - limit: $limit")

            val response = api.getMessages(roomId, before, after, limit)

            Log.d(TAG, "GET /api/rooms/{roomId}/messages - RESPONSE")
            Log.d(TAG, "  - HTTP Code: ${response.code()}")
            Log.d(TAG, "  - isSuccessful: ${response.isSuccessful}")

            if (response.isSuccessful) {
                val result = response.body() ?: MessagesResponse(emptyList(), false)
                Log.d(TAG, "  - Messages count: ${result.messages.size}")
                Log.d(TAG, "  - hasMore: ${result.hasMore}")

                // 각 메시지 상세 로그
                result.messages.forEachIndexed { index, msg ->
                    Log.d(TAG, "  Message[$index]:")
                    Log.d(TAG, "    - id: ${msg.id}")
                    Log.d(TAG, "    - messageId: ${msg.messageId}")
                    Log.d(TAG, "    - senderId: ${msg.senderId}")
                    Log.d(TAG, "    - senderName: ${msg.senderName}")
                    Log.d(TAG, "    - content: ${msg.content}")
                    Log.d(TAG, "    - createdAt: ${msg.createdAt}")
                }
                Log.d(TAG, "========================================")
                result
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "  - Error Body: $errorBody")
                Log.d(TAG, "========================================")
                MessagesResponse(emptyList(), false)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting messages", e)
            Log.d(TAG, "========================================")
            MessagesResponse(emptyList(), false)
        }
    }

    /**
     * 메시지 읽음 처리
     * @param roomId 방 ID
     * @param messageId 메시지 ID
     * @return 성공 여부
     */
    suspend fun markMessageAsRead(roomId: String, messageId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Marking message as read - roomId: $roomId, messageId: $messageId")

            val response = api.markMessageAsRead(roomId, messageId)

            if (response.isSuccessful) {
                val success = response.body()?.success ?: false
                Log.d(TAG, "Message marked as read: $success")
                success
            } else {
                Log.e(TAG, "Failed to mark message as read: ${response.code()} - ${response.message()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error marking message as read", e)
            false
        }
    }

    /**
     * 미읽은 메시지 수 조회
     */
    suspend fun getUnreadCount(roomId: String): Int = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Getting unread count for room: $roomId")

            val response = api.getUnreadCount(roomId)

            if (response.isSuccessful) {
                val unreadCount = response.body()?.unreadCount ?: 0
                Log.d(TAG, "Unread count for room $roomId: $unreadCount")
                unreadCount
            } else {
                Log.e(TAG, "Failed to get unread count: ${response.code()} - ${response.message()}")
                0
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting unread count", e)
            0
        }
    }

    // ===== 사용자 관련 =====

    /**
     * 사용자 목록 조회
     */
    suspend fun getUsers(unit: String? = null, status: String? = null): List<MessengerUser> =
        withContext(Dispatchers.IO) {
            try {
                Log.d(TAG, "Getting users - unit: $unit, status: $status")

                val response = api.getUsers(unit, status)

                if (response.isSuccessful) {
                    val users = response.body() ?: emptyList()
                    Log.d(TAG, "Retrieved ${users.size} users")
                    users
                } else {
                    Log.e(TAG, "Failed to get users: ${response.code()} - ${response.message()}")
                    emptyList()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error getting users", e)
                emptyList()
            }
        }

    /**
     * 특정 사용자 조회
     */
    suspend fun getUser(userId: String): MessengerUser? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Getting user: $userId")

            val response = api.getUser(userId)

            if (response.isSuccessful) {
                Log.d(TAG, "User retrieved successfully: $userId")
                response.body()
            } else {
                Log.e(TAG, "Failed to get user: ${response.code()} - ${response.message()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting user", e)
            null
        }
    }

    /**
     * 사용자 검색
     * 연대 정보가 있으면 자동으로 필터링
     */
    suspend fun searchUsers(
        query: String? = null,
        type: String? = null,
        gisu: String? = null,
        limit: Int = 20,
        offset: Int = 0
    ): List<UserSearchResult> = withContext(Dispatchers.IO) {
        try {
            // AuthManager에서 현재 사용자의 연대/중대/소대 정보 가져오기
            val authState = com.platformforge.tiger.manager.AuthManager.authState.value
            val regiment = authState.eduRgmn.takeIf { it > 0 }
            val company = authState.eduCmpn.takeIf { it > 0 }
            val platoon = authState.eduPltn.takeIf { it > 0 }

            Log.d(TAG, "Searching users - query: $query, type: $type, gisu: $gisu")
            Log.d(TAG, "Using unit filters - regiment: $regiment, company: $company, platoon: $platoon")

            val response = api.searchUsers(
                query = query,
                type = type,
                regiment = regiment,
                company = company,
                platoon = platoon,
                squad = null,  // 분대 정보는 현재 사용하지 않음
                gisu = gisu,
                limit = limit,
                offset = offset
            )

            if (response.isSuccessful) {
                val users = response.body()?.users ?: emptyList()
                Log.d(TAG, "Retrieved ${users.size} users from search")
                users
            } else {
                Log.e(TAG, "Failed to search users: ${response.code()} - ${response.message()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error searching users", e)
            emptyList()
        }
    }

    // ===== 멤버 관리 =====

    /**
     * 채팅방 멤버 추가
     */
    suspend fun addMember(roomId: String, userId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Adding member $userId to room $roomId")

            val request = AddMemberRequest(userId)
            val response = api.addMember(roomId, request)

            if (response.isSuccessful) {
                Log.d(TAG, "Member added successfully")
                true
            } else {
                Log.e(TAG, "Failed to add member: ${response.code()} - ${response.message()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error adding member", e)
            false
        }
    }

    /**
     * 채팅방 멤버 제거
     */
    suspend fun removeMember(roomId: String, userId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Removing member $userId from room $roomId")

            val response = api.removeMember(roomId, userId)

            if (response.isSuccessful) {
                Log.d(TAG, "Member removed successfully")
                true
            } else {
                Log.e(TAG, "Failed to remove member: ${response.code()} - ${response.message()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error removing member", e)
            false
        }
    }

    // ===== 대화방 나가기 =====

    /**
     * 대화방 나가기
     * DELETE /api/conversation/:id/leave
     *
     * @param conversationId 나갈 대화방 ID
     * @return 성공 여부
     */
    suspend fun leaveConversation(conversationId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "========================================")
            Log.d(TAG, "Leaving conversation: $conversationId")

            val response = api.leaveConversation(conversationId)

            Log.d(TAG, "Response: HTTP ${response.code()} - ${response.message()}")

            if (response.isSuccessful) {
                val success = response.body()?.success ?: false
                Log.d(TAG, "Leave conversation result: $success")
                Log.d(TAG, "========================================")
                success
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "Failed to leave conversation: ${response.code()} - ${response.message()}")
                if (errorBody != null) {
                    Log.e(TAG, "Error Body: $errorBody")
                }
                Log.d(TAG, "========================================")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error leaving conversation", e)
            Log.d(TAG, "========================================")
            false
        }
    }
}