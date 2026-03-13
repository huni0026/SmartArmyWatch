package com.platformforge.tiger.service

import com.google.gson.annotations.SerializedName
import com.platformforge.tiger.data.model.messenger.*
import com.platformforge.tiger.network.ApiConstants
import retrofit2.Response
import retrofit2.http.*

/**
 * 메신저 API Retrofit 인터페이스
 *
 * 채팅방, 메시지, 사용자 관련 API 엔드포인트 정의
 */
interface MessengerRetrofitService {

    // ===== 대화방 관련 API =====

    /**
     * 대화방 시작
     * POST /api/conversation/start
     */
    @POST(ApiConstants.MessengerEndpoints.START_CONVERSATION)
    suspend fun startConversation(
        @Body request: StartConversationRequest
    ): Response<StartConversationResponse>

    /**
     * 대화 목록 조회
     * 정렬: pinned_at DESC, last_message_at DESC
     */
    @GET(ApiConstants.MessengerEndpoints.CONVERSATIONS)
    suspend fun getConversations(): Response<ConversationsResponse>

    /**
     * 대화방 검색
     * 대화 상대를 선택했을 때 기존 대화방이 있는지 검색
     */
    @GET(ApiConstants.MessengerEndpoints.SEARCH_CONVERSATION)
    suspend fun searchConversation(
        @Query("memberIds") memberIds: String  // JSON 인코딩된 배열
    ): Response<ConversationSearchResponse>

    /**
     * 특정 채팅방 조회
     */
    @GET(ApiConstants.MessengerEndpoints.GET_ROOM)
    suspend fun getRoom(
        @Path("roomId") roomId: String
    ): Response<Room>

    /**
     * 채팅방 삭제
     */
    @DELETE(ApiConstants.MessengerEndpoints.DELETE_ROOM)
    suspend fun deleteRoom(
        @Path("roomId") roomId: String
    ): Response<Void>

    // ===== 메시지 관련 API =====

    /**
     * 대화방 메시지 전송 (REST API)
     * POST /api/conversation/:id/messages
     */
    @POST(ApiConstants.MessengerEndpoints.SEND_CONVERSATION_MESSAGE)
    suspend fun sendConversationMessage(
        @Path("id") conversationId: String,
        @Body request: SendConversationMessageRequest
    ): Response<SendConversationMessageResponse>

    /**
     * 대화 메시지 목록 조회 (Conversation 기반, 커서 페이지네이션)
     * GET /api/conversation/:id/messages
     *
     * 정렬: ULID 정순 (오래된 메시지 → 최신 메시지)
     * hidden_at 이후 메시지만 반환 (서버에서 자동 필터링)
     */
    @GET(ApiConstants.MessengerEndpoints.GET_CONVERSATION_MESSAGES)
    suspend fun getConversationMessages(
        @Path("id") conversationId: String,
        @Query("limit") limit: Int = 50,          // 조회 개수 (기본 50, 최대 100)
        @Query("before") before: String? = null,  // 이 메시지 ID 이전의 메시지 조회 (페이지네이션)
        @Query("after") after: String? = null     // 이 메시지 ID 이후의 메시지 조회 (신규 메시지 동기화용)
    ): Response<ConversationMessagesResponse>

    /**
     * 대화방 나가기
     * DELETE /api/conversation/:id/leave
     */
    @DELETE(ApiConstants.MessengerEndpoints.LEAVE_CONVERSATION)
    suspend fun leaveConversation(
        @Path("id") conversationId: String
    ): Response<LeaveConversationResponse>

    /**
     * 메시지 목록 조회 (Room 기반, 커서 페이지네이션)
     * @deprecated Use getConversationMessages() instead
     */
    @Deprecated("Use getConversationMessages() instead")
    @GET(ApiConstants.MessengerEndpoints.GET_MESSAGES)
    suspend fun getMessages(
        @Path("roomId") roomId: String,
        @Query("before") before: String? = null,  // 이 메시지 이전 조회 (과거 방향)
        @Query("after") after: String? = null,     // 이 메시지 이후 조회 (최신 방향)
        @Query("limit") limit: Int = 50
    ): Response<MessagesResponse>

    /**
     * 메시지 읽음 처리
     */
    @POST(ApiConstants.MessengerEndpoints.READ_MESSAGE)
    suspend fun markMessageAsRead(
        @Path("roomId") roomId: String,
        @Path("messageId") messageId: String
    ): Response<MessageReadResponse>

    /**
     * 미읽은 메시지 수 조회
     */
    @GET(ApiConstants.MessengerEndpoints.UNREAD_COUNT)
    suspend fun getUnreadCount(
        @Path("roomId") roomId: String
    ): Response<UnreadCountResponse>

    // ===== 사용자 관련 API =====

    /**
     * 사용자 목록 조회
     */
    @GET(ApiConstants.MessengerEndpoints.GET_USERS)
    suspend fun getUsers(
        @Query("unit") unit: String? = null,
        @Query("status") status: String? = null
    ): Response<List<MessengerUser>>

    /**
     * 특정 사용자 조회
     */
    @GET(ApiConstants.MessengerEndpoints.GET_USER)
    suspend fun getUser(
        @Path("userId") userId: String
    ): Response<MessengerUser>

    /**
     * 사용자 검색
     */
    @GET(ApiConstants.MessengerEndpoints.SEARCH_USERS)
    suspend fun searchUsers(
        @Query("query") query: String? = null,
        @Query("type") type: String? = null,  // all, trainee, member
        @Query("regiment") regiment: Int? = null,
        @Query("company") company: Int? = null,
        @Query("platoon") platoon: Int? = null,
        @Query("squad") squad: Int? = null,
        @Query("gisu") gisu: String? = null,
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0
    ): Response<UserSearchResponse>

    // ===== 멤버 관리 API =====

    /**
     * 채팅방 멤버 추가
     */
    @POST(ApiConstants.MessengerEndpoints.ADD_MEMBER)
    suspend fun addMember(
        @Path("roomId") roomId: String,
        @Body request: AddMemberRequest
    ): Response<Void>

    /**
     * 채팅방 멤버 제거
     */
    @DELETE(ApiConstants.MessengerEndpoints.REMOVE_MEMBER)
    suspend fun removeMember(
        @Path("roomId") roomId: String,
        @Path("userId") userId: String
    ): Response<Void>
}

/**
 * 멤버 추가 요청 모델
 */
data class AddMemberRequest(
    @field:SerializedName("userId")
    val userId: String
)

/**
 * 메시지 읽음 처리 응답 모델
 */
data class MessageReadResponse(
    @field:SerializedName("success")
    val success: Boolean
)