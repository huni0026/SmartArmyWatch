package com.platformforge.tiger.manager

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.platformforge.tiger.data.model.messenger.*
import com.platformforge.tiger.network.ApiConstants
import com.platformforge.tiger.network.ApiServiceProvider
import com.platformforge.tiger.network.ChatConstants
import com.platformforge.tiger.service.RefreshTokenRequest
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.*
import java.util.concurrent.TimeUnit

/**
 * WebSocket 관리자 - 메신저 실시간 통신
 */
object MessengerWebSocketManager {
    private val TAG = ChatConstants.LogTag.WEBSOCKET_MANAGER

    // WebSocket 연결 상태
    sealed class ConnectionState {
        object Disconnected : ConnectionState()
        object Connecting : ConnectionState()
        object Connected : ConnectionState()
        data class Error(val message: String) : ConnectionState()
    }

    // WebSocket 이벤트 타입
    sealed class WebSocketEvent {
        data class MessageReceived(val message: Message, val roomInfo: Room? = null) : WebSocketEvent()
        data class Error(val message: String) : WebSocketEvent()
    }

    private var webSocket: WebSocket? = null
    private val client = OkHttpClient.Builder()
        .pingInterval(ChatConstants.Ping.INTERVAL_SECONDS, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // 연결 상태
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    // 이벤트 스트림
    private val _events = MutableStateFlow<WebSocketEvent?>(null)
    val events: StateFlow<WebSocketEvent?> = _events.asStateFlow()

    // 재연결 시도 횟수
    private var reconnectAttempts = 0
    private var reconnectJob: Job? = null

    // 현재 연결 중인 URL (로깅용)
    private var currentUrl: String? = null

    /**
     * WebSocket 연결 시작
     */
    fun connect(token: String? = null) {
        if (_connectionState.value is ConnectionState.Connected ||
            _connectionState.value is ConnectionState.Connecting) {
            Log.d(TAG, "Already connected or connecting")
            return
        }

        _connectionState.value = ConnectionState.Connecting

        val finalUrl = ChatConstants.WebSocket.getFullUrl(token)
        currentUrl = finalUrl  // 현재 연결 URL 저장

        Log.d(TAG, "========================================")
        Log.d(TAG, "WebSocket 연결 시도")
        Log.d(TAG, "Base URL: ${ChatConstants.WebSocket.BASE_URL}")
        Log.d(TAG, "Path: ${ChatConstants.WebSocket.PATH}")
        Log.d(TAG, "Full URL: $finalUrl")
        Log.d(TAG, "Token included: ${token != null}")
        if (token != null) {
            Log.d(TAG, "Token (first 20 chars): ${token.take(20)}...")
        }
        Log.d(TAG, "Reconnect attempt: ${reconnectAttempts}/${ChatConstants.Reconnection.MAX_ATTEMPTS}")
        Log.d(TAG, "========================================")

        val request = Request.Builder()
            .url(finalUrl)
            .build()

        webSocket = client.newWebSocket(request, createWebSocketListener())
    }

    /**
     * WebSocket 연결 종료
     */
    fun disconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectAttempts = 0

        webSocket?.close(ChatConstants.CloseCode.NORMAL, "Client disconnecting")
        webSocket = null
        _connectionState.value = ConnectionState.Disconnected
    }


    private fun createWebSocketListener() = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            Log.d(TAG, "WebSocket connected")
            _connectionState.value = ConnectionState.Connected
            reconnectAttempts = 0
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            Log.d(TAG, "WebSocket message received: $text")
            handleMessage(text)
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            Log.d(TAG, "WebSocket closing: code=$code, reason=$reason")

            // Custom close codes for token expiry
            // 4401 = Custom "Unauthorized" close code
            // 1008 = Policy Violation
            if (code == ChatConstants.CloseCode.TOKEN_EXPIRED ||
                code == ChatConstants.CloseCode.POLICY_VIOLATION ||
                reason.contains("Token expired", ignoreCase = true)) {
                Log.w(TAG, "WebSocket closed due to token expiry, attempting refresh...")
                handleTokenExpired()
                return
            }

            webSocket.close(ChatConstants.CloseCode.NORMAL, null)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            Log.d(TAG, "WebSocket closed: $code / $reason")
            _connectionState.value = ConnectionState.Disconnected

            // 비정상 종료 시 재연결 시도
            if (code != ChatConstants.CloseCode.NORMAL) {
                scheduleReconnect()
            }
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            Log.e(TAG, "========================================")
            Log.e(TAG, "WebSocket 연결 실패")
            Log.e(TAG, "시도한 URL: ${currentUrl ?: "Unknown"}")
            Log.e(TAG, "예외 타입: ${t.javaClass.simpleName}")
            Log.e(TAG, "예외 메시지: ${t.message}")
            Log.e(TAG, "현재 재연결 시도: ${reconnectAttempts}/${ChatConstants.Reconnection.MAX_ATTEMPTS}")

            // HTTP 응답이 있는 경우 상세 로그
            if (response != null) {
                val responseCode = response.code
                val responseMessage = response.message

                Log.e(TAG, "HTTP 응답:")
                Log.e(TAG, "  상태 코드: $responseCode")
                Log.e(TAG, "  메시지: $responseMessage")

                // HTTP 401 Unauthorized = Token expired
                if (responseCode == 401) {
                    Log.w(TAG, "토큰 만료 (401 Unauthorized), 토큰 갱신 시도 중...")
                    Log.e(TAG, "========================================")
                    handleTokenExpired()
                    return
                }
            } else {
                Log.e(TAG, "HTTP 응답: 없음 (네트워크 연결 실패)")
            }
            Log.e(TAG, "========================================")

            // 헬스체크 수행 (백그라운드)
            scope.launch {
                val isServerHealthy = checkServerHealth()

                if (isServerHealthy) {
                    Log.d(TAG, "서버 헬스체크 성공 - WebSocket 연결 문제는 일시적일 수 있음")
                    _connectionState.value = ConnectionState.Error("WebSocket connection failed (server is healthy)")
                } else {
                    Log.e(TAG, "서버 헬스체크 실패 - 서버가 응답하지 않음")
                    _connectionState.value = ConnectionState.Error("Server is not responding")
                    _events.value = WebSocketEvent.Error("서버에 접속할 수 없습니다. 잠시 후 다시 시도해주세요.")
                }

                // 재연결 시도
                scheduleReconnect()
            }
        }
    }

    private fun handleMessage(text: String) {
        try {
            Log.d(TAG, "========================================")
            Log.d(TAG, "WebSocket 메시지 수신")
            Log.d(TAG, "Raw message: $text")

            val json = JsonParser.parseString(text).asJsonObject
            val type = json.get("type")?.asString
            val data = json.get("data")?.asJsonObject

            if (type == null) {
                Log.w(TAG, "메시지에 type 필드가 없습니다")
                Log.d(TAG, "========================================")
                return
            }

            Log.d(TAG, "이벤트 타입: $type")

            when (type) {
                ChatConstants.MessageType.MESSAGE -> {
                    Log.d(TAG, "이벤트 분류: 새 메시지 수신 (msg/new)")

                    // version, timestamp 필드 추출 (있는 경우)
                    val version = json.get("version")?.asInt
                    val timestamp = json.get("timestamp")?.asString

                    val message = gson.fromJson(data, Message::class.java)

                    // 메시지 ID는 id 또는 messageId 중 하나를 사용
                    val actualMessageId = message.id ?: message.messageId ?: "Unknown"

                    Log.d(TAG, "Version: ${version ?: "없음"}")
                    Log.d(TAG, "Timestamp: ${timestamp ?: "없음"}")
                    Log.d(TAG, "메시지 ID: $actualMessageId")
                    Log.d(TAG, "Conversation ID: ${message.roomId}")
                    Log.d(TAG, "발신자: ${message.senderName ?: "Unknown"} (${message.senderId})")
                    Log.d(TAG, "메시지 타입: ${message.messageType ?: message.type}")
                    Log.d(TAG, "내용: ${message.content.take(50)}${if (message.content.length > 50) "..." else ""}")
                    Log.d(TAG, "생성 시간: ${message.createdAt}")
                    Log.d(TAG, "========================================")

                    // room_info는 서버가 보내지 않으므로 null로 전달
                    handleMessageReceived(message, null)
                }
                ChatConstants.MessageType.ERROR -> {
                    Log.e(TAG, "이벤트 분류: 에러 수신")
                    // error 객체가 있는지 확인 (중첩 구조: {"type": "error", "data": {"error": {"code": "...", "message": "..."}}})
                    val errorObj = data?.get("error")?.asJsonObject
                    val errorCode = errorObj?.get("code")?.asString
                    val errorMessage = errorObj?.get("message")?.asString
                        ?: data?.get("message")?.asString
                        ?: "Unknown error"

                    Log.e(TAG, "에러 코드: $errorCode")
                    Log.e(TAG, "에러 메시지: $errorMessage")
                    Log.e(TAG, "========================================")

                    // TOKEN_EXPIRED 에러 처리
                    if (errorCode == ChatConstants.ErrorCode.TOKEN_EXPIRED) {
                        handleTokenExpired()
                    } else {
                        _events.value = WebSocketEvent.Error(errorMessage)
                    }
                }
                else -> {
                    Log.w(TAG, "이벤트 분류: 알 수 없는 타입")
                    Log.w(TAG, "Unknown message type: $type")
                    Log.d(TAG, "========================================")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "========================================")
            Log.e(TAG, "메시지 처리 중 예외 발생")
            Log.e(TAG, "예외 타입: ${e.javaClass.simpleName}")
            Log.e(TAG, "예외 메시지: ${e.message}")
            Log.e(TAG, "원본 메시지: $text")
            Log.e(TAG, "========================================")
            _events.value = WebSocketEvent.Error(e.message ?: "Failed to parse message")
        }
    }

    private fun handleMessageReceived(message: Message, roomInfo: Room?) {
        // 이벤트 발생
        _events.value = WebSocketEvent.MessageReceived(message, roomInfo)
    }

    private fun scheduleReconnect() {
        if (reconnectAttempts >= ChatConstants.Reconnection.MAX_ATTEMPTS) {
            Log.e(TAG, "========================================")
            Log.e(TAG, "재연결 최대 시도 횟수 도달")
            Log.e(TAG, "시도 횟수: ${reconnectAttempts}/${ChatConstants.Reconnection.MAX_ATTEMPTS}")
            Log.e(TAG, "실패한 URL: ${currentUrl ?: "Unknown"}")
            Log.e(TAG, "========================================")
            _connectionState.value = ConnectionState.Error("Failed to reconnect after ${ChatConstants.Reconnection.MAX_ATTEMPTS} attempts")
            return
        }

        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            val delayMs = (ChatConstants.Reconnection.INITIAL_DELAY_MS * Math.pow(ChatConstants.Reconnection.BACKOFF_BASE, reconnectAttempts.toDouble())).toLong()

            Log.d(TAG, "========================================")
            Log.d(TAG, "WebSocket 재연결 예약")
            Log.d(TAG, "대기 시간: ${delayMs}ms")
            Log.d(TAG, "재연결 시도: ${reconnectAttempts + 1}/${ChatConstants.Reconnection.MAX_ATTEMPTS}")
            Log.d(TAG, "목표 URL: ${currentUrl ?: "Unknown"}")
            Log.d(TAG, "========================================")

            delay(delayMs)

            reconnectAttempts++
            connect(AuthManager.getAccessToken())
        }
    }

    /**
     * 서버 헬스체크 수행
     * @return 서버 정상 여부
     */
    private suspend fun checkServerHealth(): Boolean {
        return try {
            Log.d(TAG, "Checking server health...")
            val response = ApiServiceProvider.healthService.checkHealth()

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val isHealthy = body.status.equals("ok", ignoreCase = true)

                Log.d(TAG, "Server health check result: status=${body.status}, message=${body.message}")

                if (isHealthy) {
                    Log.d(TAG, "Server is healthy")
                } else {
                    Log.w(TAG, "Server is not healthy: ${body.message}")
                }

                isHealthy
            } else {
                Log.e(TAG, "Server health check failed: ${response.code()} ${response.message()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Server health check exception", e)
            false
        }
    }

    /**
     * RefreshToken으로 AccessToken 갱신
     * @return 갱신 성공 여부
     */
    private suspend fun refreshAccessToken(): Boolean {
        val refreshToken = AuthManager.getRefreshToken()
        if (refreshToken == null) {
            Log.w(TAG, "No refresh token available")
            return false
        }

        return try {
            Log.d(TAG, "Attempting to refresh access token...")
            val response = ApiServiceProvider.authService.refreshToken(
                RefreshTokenRequest(refreshToken)
            )

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                AuthManager.saveTokens(
                    accessToken = body.accessToken,
                    refreshToken = refreshToken,  // RefreshToken은 재사용
                    expiresIn = body.expiresIn
                )
                Log.d(TAG, "Access token refreshed successfully")
                true
            } else {
                Log.e(TAG, "Token refresh failed: ${response.code()} ${response.message()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to refresh token", e)
            false
        }
    }

    /**
     * 토큰 만료 에러 처리
     * RefreshToken으로 갱신 후 재연결
     */
    private fun handleTokenExpired() {
        Log.w(TAG, "Token expired, attempting to refresh...")

        scope.launch {
            // 기존 WebSocket 연결 종료
            webSocket?.close(ChatConstants.CloseCode.NORMAL, "Token expired")
            webSocket = null
            _connectionState.value = ConnectionState.Disconnected

            // 토큰 갱신 시도
            val refreshSuccess = refreshAccessToken()

            if (refreshSuccess) {
                Log.d(TAG, "Token refreshed successfully, reconnecting...")
                delay(500) // 잠시 대기 후 재연결

                // 새 AccessToken으로 재연결
                val newToken = AuthManager.getAccessToken()
                if (newToken != null) {
                    connect(newToken)
                } else {
                    Log.e(TAG, "Failed to get new access token after refresh")
                    _events.value = WebSocketEvent.Error("Failed to refresh token")
                }
            } else {
                Log.e(TAG, "Token refresh failed, clearing auth and emitting error")
                AuthManager.clearAuth()
                _events.value = WebSocketEvent.Error("Session expired. Please login again.")
            }
        }
    }

    fun clearEvents() {
        _events.value = null
    }
}