package com.platformforge.tiger.presentation.ui.screen.interview

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platformforge.tiger.BuildConfig
import com.platformforge.tiger.data.model.interview.InterviewReasonItem
import com.platformforge.tiger.data.model.interview.InterviewRequestPayload
import com.platformforge.tiger.network.ApiServiceProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

// =============================================================================
// UI State Models
// =============================================================================

data class InterviewReasonEdgeButtonState(
    val isEnabled: Boolean = false,
    val text: String = "요청"
)

data class InterviewReasonUiState(
    val isLoading: Boolean = false,
    val reasonOptions: List<InterviewReasonItem> = emptyList(),
    val selectedReasonIndex: Int? = null,
    val isSending: Boolean = false,
    val errorMessage: String? = null,
    val debugInfo: String? = null,
    val edgeButtonState: InterviewReasonEdgeButtonState = InterviewReasonEdgeButtonState()
)

sealed class RequestResult {
    data class Success(val response: com.platformforge.tiger.data.model.interview.InterviewRequestResponse) : RequestResult()
    data class Error(val message: String) : RequestResult()
    object ValidationError : RequestResult()
}

// =============================================================================
// ViewModel
// =============================================================================

class InterviewReasonViewModel : ViewModel() {

    companion object {
        private const val TAG = "InterviewReasonViewModel"
    }

    // Dependencies
    private val interviewService = ApiServiceProvider.interviewService

    // UI State
    private val _uiState = MutableStateFlow(InterviewReasonUiState())
    val uiState: StateFlow<InterviewReasonUiState> = _uiState.asStateFlow()

    // =============================================================================
    // Public Methods
    // =============================================================================

    fun clearErrorMessage() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun loadReasonOptions() {
        viewModelScope.launch {
            setLoadingState()

            try {
                logDebug("Loading interview reason options...")
                updateDebugInfo("면담 사유 API 호출 시작...")

                val response = interviewService.getInterviewReasons()

                if (response.isEmpty()) {
                    handleEmptyReasons()
                } else {
                    handleReasonsLoaded(response)
                }

            } catch (e: Exception) {
                handleLoadingError(e)
            } finally {
                setLoadingComplete()
            }
        }
    }

    fun selectReason(index: Int) {
        val state = _uiState.value
        if (index in state.reasonOptions.indices) {
            logDebug("Reason selected at index: $index")
            _uiState.value = state.copy(
                selectedReasonIndex = index,
                edgeButtonState = computeEdgeButtonState(
                    isLoading = false,
                    isSending = false,
                    hasSelection = true
                )
            )
        }
    }

    suspend fun sendInterviewRequest() = flow {
        val state = _uiState.value

        // 선택 검증
        val selectedReason = state.selectedReasonIndex?.let { index ->
            state.reasonOptions.getOrNull(index)
        }

        if (selectedReason == null) {
            logDebug("Validation error: No reason selected")
            emit(RequestResult.ValidationError)
            return@flow
        }

        // 전송 상태 시작
        setSendingState()

        try {
            logDebug("Sending interview request with itvwKind: ${selectedReason.id}")
            updateDebugInfo("면담 요청 전송 중...")

            val payload = InterviewRequestPayload(
                itvwKind = selectedReason.id
            )

            val response = interviewService.sendInterviewRequest(payload)

            if (response != null) {
                logDebug("Interview request sent successfully: $response")
                updateDebugInfo("면담 요청 전송 성공")
                emit(RequestResult.Success(response))
            } else {
                logDebug("Interview request failed")
                emit(RequestResult.Error("면담 요청 전송에 실패했습니다"))
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error sending interview request", e)
            emit(RequestResult.Error("오류가 발생했습니다: ${e.message}"))
        } finally {
            setSendingComplete()
        }
    }

    // =============================================================================
    // Private Helper Methods - Data Loading
    // =============================================================================

    private fun handleEmptyReasons() {
        updateDebugInfo("API 응답: 빈 데이터")
        _uiState.value = _uiState.value.copy(
            errorMessage = "서버에서 데이터를 가져올 수 없습니다",
            reasonOptions = emptyList()
        )
    }

    private fun handleReasonsLoaded(reasons: List<InterviewReasonItem>) {
        logDebug("Loaded ${reasons.size} interview reasons")
        updateDebugInfo("면담 사유 ${reasons.size}개 로드 완료")
        _uiState.value = _uiState.value.copy(
            reasonOptions = reasons,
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

    private fun setSendingState() {
        _uiState.value = _uiState.value.copy(
            isSending = true,
            edgeButtonState = computeEdgeButtonState(
                isLoading = false,
                isSending = true,
                hasSelection = _uiState.value.selectedReasonIndex != null
            )
        )
    }

    private fun setSendingComplete() {
        _uiState.value = _uiState.value.copy(
            isSending = false,
            edgeButtonState = computeEdgeButtonState(
                isLoading = false,
                isSending = false,
                hasSelection = _uiState.value.selectedReasonIndex != null
            )
        )
    }

    private fun handleLoadingError(e: Exception) {
        Log.e(TAG, "Error loading reasons", e)
        _uiState.value = _uiState.value.copy(
            errorMessage = "네트워크 오류: ${e.message}",
            debugInfo = if (BuildConfig.DEBUG) "오류 발생: ${e.localizedMessage}" else null
        )
    }

    // =============================================================================
    // Private Helper Methods - Business Logic
    // =============================================================================

    private fun computeEdgeButtonState(
        isLoading: Boolean,
        isSending: Boolean,
        hasSelection: Boolean
    ): InterviewReasonEdgeButtonState {
        return InterviewReasonEdgeButtonState(
            isEnabled = !isLoading && !isSending && hasSelection,
            text = if (isSending) "전송 중..." else "요청"
        )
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
