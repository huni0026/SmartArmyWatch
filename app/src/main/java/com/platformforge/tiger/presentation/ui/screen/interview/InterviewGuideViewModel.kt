package com.platformforge.tiger.presentation.ui.screen.interview

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platformforge.tiger.BuildConfig
import com.platformforge.tiger.data.model.common.InitialMessage
import com.platformforge.tiger.network.ApiServiceProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// =============================================================================
// UI State Models
// =============================================================================

data class InterviewGuideUiState(
    val isLoading: Boolean = false,
    val content: List<String> = emptyList(),
    val errorMessage: String? = null,
    val debugInfo: String? = null
)

// =============================================================================
// ViewModel
// =============================================================================

class InterviewGuideViewModel : ViewModel() {

    companion object {
        private const val TAG = "InterviewGuideViewModel"
    }

    // Dependencies
    private val interviewService = ApiServiceProvider.interviewService

    // UI State
    private val _uiState = MutableStateFlow(InterviewGuideUiState())
    val uiState: StateFlow<InterviewGuideUiState> = _uiState.asStateFlow()

    // =============================================================================
    // Public Methods
    // =============================================================================

    fun clearErrorMessage() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun loadInitialMessages() {
        viewModelScope.launch {
            setLoadingState()

            try {
                logDebug("Loading initial messages...")
                updateDebugInfo("안내 메시지 API 호출 시작...")

                val messages = interviewService.getInitialMessages()

                if (messages.isEmpty()) {
                    handleEmptyMessages()
                } else {
                    handleMessagesLoaded(messages)
                }

            } catch (e: Exception) {
                handleLoadingError(e)
            } finally {
                setLoadingComplete()
            }
        }
    }

    // =============================================================================
    // Private Helper Methods - Data Loading
    // =============================================================================

    private fun handleEmptyMessages() {
        updateDebugInfo("API 응답: 빈 데이터")
        _uiState.value = _uiState.value.copy(
            errorMessage = "서버에서 데이터를 가져올 수 없습니다",
            content = emptyList()
        )
    }

    private fun handleMessagesLoaded(messages: List<InitialMessage>) {
        logDebug("Loaded ${messages.size} initial messages")
        updateDebugInfo("안내 메시지 ${messages.size}개 로드 완료")

        val formattedContent = messages.map { formatMessage(it) }

        _uiState.value = _uiState.value.copy(
            content = formattedContent,
            errorMessage = null
        )
    }

    // =============================================================================
    // Private Helper Methods - UI State Management
    // =============================================================================

    private fun setLoadingState() {
        _uiState.value = _uiState.value.copy(
            isLoading = true,
            errorMessage = null
        )
    }

    private fun setLoadingComplete() {
        _uiState.value = _uiState.value.copy(isLoading = false)
    }

    private fun handleLoadingError(e: Exception) {
        Log.e(TAG, "Error loading initial messages", e)
        _uiState.value = _uiState.value.copy(
            errorMessage = "네트워크 오류: ${e.message}",
            debugInfo = if (BuildConfig.DEBUG) "오류 발생: ${e.localizedMessage}" else null
        )
    }

    // =============================================================================
    // Private Helper Methods - Business Logic
    // =============================================================================

    private fun formatMessage(message: InitialMessage): String {
        return "${message.configValue.title}\r\n${message.configValue.message}"
    }

    // =============================================================================
    // Private Helper Methods - Debug & Logging
    // =============================================================================

    private fun updateDebugInfo(message: String) {
        if (BuildConfig.DEBUG) {
            _uiState.value = _uiState.value.copy(debugInfo = message)
        }
    }

    private fun logDebug(message: String) {
        Log.d(TAG, message)
    }
}
