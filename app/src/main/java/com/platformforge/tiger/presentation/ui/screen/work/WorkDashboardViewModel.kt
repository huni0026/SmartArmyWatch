package com.platformforge.tiger.presentation.ui.screen.work

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platformforge.tiger.data.model.work.DutySchedule
import com.platformforge.tiger.network.ApiServiceProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 근무 대시보드 UI 상태
 */
data class WorkDashboardUiState(
    val isLoading: Boolean = false,
    val dutySchedule: DutySchedule? = null,
    val errorMessage: String? = null
)

/**
 * 근무 대시보드 ViewModel
 * 근무 일정 데이터를 관리하고 UI 상태를 제공
 */
class WorkDashboardViewModel : ViewModel() {

    companion object {
        private const val TAG = "WorkDashboardViewModel"
    }

    private val workService = ApiServiceProvider.workService

    private val _uiState = MutableStateFlow(WorkDashboardUiState())
    val uiState: StateFlow<WorkDashboardUiState> = _uiState.asStateFlow()

    /**
     * 근무 일정 데이터 로드
     */
    fun loadDutySchedule() {
        viewModelScope.launch {
            try {
                Log.d(TAG, "Loading duty schedule...")
                setLoadingState(true)

                val schedule = workService.getMyDutySchedule()

                if (schedule != null) {
                    Log.d(TAG, "Duty schedule loaded successfully")
                    _uiState.value = WorkDashboardUiState(
                        isLoading = false,
                        dutySchedule = schedule,
                        errorMessage = null
                    )
                } else {
                    Log.e(TAG, "Failed to load duty schedule - null response")
                    _uiState.value = WorkDashboardUiState(
                        isLoading = false,
                        dutySchedule = null,
                        errorMessage = "근무 일정을 불러올 수 없습니다."
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception while loading duty schedule", e)
                _uiState.value = WorkDashboardUiState(
                    isLoading = false,
                    dutySchedule = null,
                    errorMessage = "오류가 발생했습니다: ${e.message}"
                )
            }
        }
    }

    /**
     * 로딩 상태 설정
     */
    private fun setLoadingState(isLoading: Boolean) {
        _uiState.value = _uiState.value.copy(isLoading = isLoading)
    }

    /**
     * 에러 메시지 클리어
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}
