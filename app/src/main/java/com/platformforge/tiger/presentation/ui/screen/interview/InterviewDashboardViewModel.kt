package com.platformforge.tiger.presentation.ui.screen.interview

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platformforge.tiger.BuildConfig
import com.platformforge.tiger.data.model.interview.InterviewRequest
import com.platformforge.tiger.data.model.interview.InterviewRequestStatus
import com.platformforge.tiger.data.model.interview.InterviewSchedule
import com.platformforge.tiger.manager.AuthManager
import com.platformforge.tiger.network.ApiServiceProvider
import com.platformforge.tiger.utils.DateTimeHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDateTime

// =============================================================================
// UI State Models
// =============================================================================

data class EdgeButtonState(
    val isEnabled: Boolean = false,
    val text: String = "면담 요청",
    val action: EdgeButtonAction = EdgeButtonAction.None
)

sealed class EdgeButtonAction {
    object None : EdgeButtonAction()
    object NavigateToReason : EdgeButtonAction()
}

data class RequestCardState(
    val shouldShow: Boolean = false,
    val scheduleType: String? = null,
    val requestDateTime: LocalDateTime? = null,
    val scheduleDateTime: LocalDateTime? = null,
    val interviewerName: String? = null,
    val interviewLocation: String? = null,
    val noScheduleMessage: String = "요청이 가능합니다.",
    val userErrorMessage: String? = null
)

data class InterviewDashboardUiState(
    val isLoading: Boolean = false,
    val scheduleData: InterviewSchedule? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val debugInfo: String? = null,
    val edgeButtonState: EdgeButtonState = EdgeButtonState(),
    val requestCardState: RequestCardState = RequestCardState(),
    val isConfirmingRequest: Boolean = false
)

// =============================================================================
// ViewModel
// =============================================================================

class InterviewDashboardViewModel : ViewModel() {

    companion object {
        private const val TAG = "InterviewDashboardViewModel"
    }

    // Dependencies
    private val interviewService = ApiServiceProvider.interviewService

    // UI State
    private val _uiState = MutableStateFlow(InterviewDashboardUiState())
    val uiState: StateFlow<InterviewDashboardUiState> = _uiState.asStateFlow()

    // =============================================================================
    // Public Methods
    // =============================================================================

    fun clearErrorMessage() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun clearSuccessMessage() {
        _uiState.value = _uiState.value.copy(successMessage = null)
    }

    fun loadInterviewData() {
        viewModelScope.launch {
            setLoadingState()

            try {
                logDebug("Loading schedule data...")
                updateDebugInfo("스케줄 API 호출 시작...")

                val watchId = AuthManager.authState.value.watchId
                    ?: throw IllegalStateException("Watch ID not available")
                val interviewSchedule = interviewService.getSchedule()

                if (interviewSchedule != null) {
                    updateUIStateWithSchedule(interviewSchedule)
                    Log.d(TAG, "Schedule loaded: $interviewSchedule")
                } else {
                    handleEmptySchedule()
                }

            } catch (e: Exception) {
                handleLoadingError(e)
            } finally {
                setLoadingComplete()
            }
        }
    }


    fun confirmInterviewRequest(requestId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isConfirmingRequest = true)

            try {
                logDebug("Confirming interview request with ID: $requestId")

                // Retrofit API 직접 호출 (정기 면담과 동일한 API 사용)
                val api = ApiServiceProvider.interviewRetrofitService
                val response = api.confirmInterview(requestId.toString())

                if (response.isSuccessful) {
                    logDebug("Interview request confirmed successfully")
                    _uiState.value = _uiState.value.copy(
                        successMessage = "요청 면담 일정이 확인되었습니다",
                        isConfirmingRequest = false
                    )
                    // 성공: 데이터 새로고침하여 trnConfirmDt 업데이트된 값 가져오기
                    loadInterviewData()
                } else {
                    Log.e(TAG, "Confirm API failed with code: ${response.code()}")
                    _uiState.value = _uiState.value.copy(
                        errorMessage = "요청 면담 확인에 실패했습니다",
                        isConfirmingRequest = false
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error confirming interview request", e)
                _uiState.value = _uiState.value.copy(
                    errorMessage = "확인 중 오류가 발생했습니다: ${e.message}",
                    isConfirmingRequest = false
                )
            }
        }
    }


    // =============================================================================
    // Private Helper Methods - Data Loading
    // =============================================================================

    private fun handleEmptySchedule() {
        updateDebugInfo("API 응답: 빈 데이터 또는 스케줄 없음")
        _uiState.value = _uiState.value.copy(
            scheduleData = null,
            edgeButtonState = createDefaultEdgeButtonState(),
            requestCardState = createDefaultRequestCardState()
        )
    }

    // =============================================================================
    // Private Helper Methods - UI State Management
    // ============================================================================="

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
        Log.e(TAG, "Error loading schedule", e)
        _uiState.value = _uiState.value.copy(
            errorMessage = "일정을 불러올 수 없습니다: ${e.message}",
            debugInfo = if (BuildConfig.DEBUG) "오류 발생: ${e.localizedMessage}" else null
        )
    }

    private fun updateUIStateWithSchedule(scheduleData: InterviewSchedule) {
        _uiState.value = _uiState.value.copy(
            scheduleData = scheduleData,
            debugInfo = if (BuildConfig.DEBUG && _uiState.value.errorMessage == null) "스케줄 데이터 수신 성공" else _uiState.value.debugInfo,
            edgeButtonState = computeEdgeButtonState(scheduleData.interviewRequests.firstOrNull()),
            requestCardState = computeRequestCardState(scheduleData, _uiState.value.errorMessage)
        )
    }

    private fun createDefaultEdgeButtonState() = EdgeButtonState(
        isEnabled = true,
        text = "확인",
        action = EdgeButtonAction.NavigateToReason
    )

    private fun createDefaultRequestCardState() = RequestCardState(
        shouldShow = false,
        noScheduleMessage = "요청이 가능합니다."
    )

    // =============================================================================
    // Private Helper Methods - Business Logic
    // ============================================================================="

    private fun computeEdgeButtonState(interviewRequest: InterviewRequest?): EdgeButtonState {
        // 항상 요청 가능 (서버에서 중복 요청 제어)
        return createRequestNavigationButton()
    }

    private fun createRequestNavigationButton() = EdgeButtonState(
        isEnabled = true,
        text = "확인",
        action = EdgeButtonAction.NavigateToReason
    )

    private fun createDisabledButton() = EdgeButtonState(
        isEnabled = false,
        text = "확인",
        action = EdgeButtonAction.None
    )
    
    private fun computeRequestCardState(scheduleData: InterviewSchedule, errorMessage: String?): RequestCardState {
        val requests = scheduleData.interviewRequests
        val request = requests.firstOrNull()

        val shouldShowRequest = shouldDisplayRequest(request)
        val noScheduleMessage = getNoScheduleMessage(request)

        return RequestCardState(
            shouldShow = shouldShowRequest,
            scheduleType = if (shouldShowRequest) "훈련병 요청 면담" else null,
            requestDateTime = if (shouldShowRequest) request?.interviewRequestDate else null,
            scheduleDateTime = if (shouldShowRequest) request?.interviewScheduleDateTime else null,
            interviewerName = if (shouldShowRequest) request?.interviewName else null,
            interviewLocation = if (shouldShowRequest) request?.interviewLocation else null,
            noScheduleMessage = noScheduleMessage,
            userErrorMessage = if (errorMessage != null) "상태 정보를 불러올 수 없습니다" else null
        )
    }

    private fun shouldDisplayRequest(request: InterviewRequest?): Boolean {
        // interviewRequest가 존재하면 항상 표시
        return request != null
    }

    private fun getNoScheduleMessage(request: InterviewRequest?): String {
        return when {
            request == null -> "요청이 가능합니다."
            request.interviewScheduleDateTime == null -> "면담 요청이 신청되었습니다."
            else -> "면담 일정이 확정되었습니다."
        }
    }

    // =============================================================================
    // Private Helper Methods - Debug & Logging
    // ============================================================================="

    private fun updateDebugInfo(message: String) {
        if (BuildConfig.DEBUG) {
            _uiState.value = _uiState.value.copy(debugInfo = message)
        }
    }

    private fun logDebug(message: String) {
        Log.d(TAG, message)
    }
}