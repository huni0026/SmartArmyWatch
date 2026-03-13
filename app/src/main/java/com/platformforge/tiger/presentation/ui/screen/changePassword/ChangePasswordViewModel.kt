package com.platformforge.tiger.presentation.ui.screen.changePassword

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platformforge.tiger.manager.AuthManager
import com.platformforge.tiger.network.RetrofitClient
import com.platformforge.tiger.service.AuthApiService
import com.platformforge.tiger.service.ChangePasswordRequest
import com.platformforge.tiger.service.ProfileApiService
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

// =============================================================================
// UI State
// =============================================================================

data class ChangePasswordUiState(
    val newPassword: String = "",
    val confirmPassword: String = "",
    val isNewPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val isPasswordMatching: Boolean
        get() = newPassword.isNotEmpty() && confirmPassword.isNotEmpty() && newPassword == confirmPassword

    val isPasswordMismatch: Boolean
        get() = newPassword.isNotEmpty() && confirmPassword.isNotEmpty() && newPassword != confirmPassword

    val canSubmit: Boolean
        get() = isPasswordMatching && !isLoading
}

// =============================================================================
// Navigation Events
// =============================================================================

sealed class ChangePasswordEvent {
    data class NavigateToHome(val userName: String) : ChangePasswordEvent()
    data class NavigateToMedicalProfile(val userName: String) : ChangePasswordEvent()
    data class ShowToast(val message: String) : ChangePasswordEvent()
}

// =============================================================================
// ViewModel
// =============================================================================

class ChangePasswordViewModel : ViewModel() {

    companion object {
        private const val TAG = "ChangePasswordViewModel"
    }

    // API Services
    private val authService = RetrofitClient.createService(AuthApiService::class.java)
    private val profileService = RetrofitClient.createService(ProfileApiService::class.java)

    // UI State
    private val _uiState = MutableStateFlow(ChangePasswordUiState())
    val uiState: StateFlow<ChangePasswordUiState> = _uiState.asStateFlow()

    // One-time events (navigation, toast)
    private val _events = Channel<ChangePasswordEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    // =============================================================================
    // Public Methods
    // =============================================================================

    fun initialize(context: Context) {
        AuthManager.init(context)
    }

    fun onNewPasswordChanged(password: String) {
        _uiState.value = _uiState.value.copy(
            newPassword = password,
            errorMessage = null
        )
    }

    fun onConfirmPasswordChanged(password: String) {
        _uiState.value = _uiState.value.copy(
            confirmPassword = password,
            errorMessage = null
        )
    }

    fun onToggleNewPasswordVisibility() {
        _uiState.value = _uiState.value.copy(
            isNewPasswordVisible = !_uiState.value.isNewPasswordVisible
        )
    }

    fun onToggleConfirmPasswordVisibility() {
        _uiState.value = _uiState.value.copy(
            isConfirmPasswordVisible = !_uiState.value.isConfirmPasswordVisible
        )
    }

    /**
     * 비밀번호 변경
     * 성공 시 프로필 상태 확인 후 네비게이션
     */
    fun changePassword() {
        val state = _uiState.value
        if (!state.canSubmit) return

        if (state.isPasswordMismatch) {
            _uiState.value = _uiState.value.copy(errorMessage = "비밀번호가 일치하지 않습니다")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            try {
                val response = authService.changePassword(ChangePasswordRequest(state.newPassword))

                if (response.isSuccessful && response.body()?.success == true) {
                    Log.d(TAG, "비밀번호 변경 성공")
                    _events.send(ChangePasswordEvent.ShowToast("비밀번호가 변경되었습니다"))

                    // 비밀번호 변경 완료 후 프로필 상태 확인
                    val userName = AuthManager.authState.value.hunName ?: ""
                    checkProfileAndNavigate(userName)
                } else {
                    val errorMsg = response.body()?.message ?: "비밀번호 변경에 실패했습니다"
                    _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
                    _events.send(ChangePasswordEvent.ShowToast(errorMsg))
                }
            } catch (e: Exception) {
                val errorMsg = getErrorMessageFromException(e)
                _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
                _events.send(ChangePasswordEvent.ShowToast(errorMsg))
            }

            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    // =============================================================================
    // Private Methods
    // =============================================================================

    private suspend fun checkProfileAndNavigate(userName: String) {
        Log.d(TAG, ">>> Starting profile API call...")
        try {
            val profileResponse = profileService.getProfile()

            if (profileResponse.isSuccessful) {
                val profile = profileResponse.body()
                val infoStatus = profile?.infoStatus ?: ""
                Log.d(TAG, "Profile infoStatus: $infoStatus")

                if (infoStatus == "COMPLETED") {
                    _events.send(ChangePasswordEvent.NavigateToHome(userName))
                } else {
                    _events.send(ChangePasswordEvent.NavigateToMedicalProfile(userName))
                }
            } else {
                Log.e(TAG, "Profile API failed: ${profileResponse.code()}")
                _events.send(ChangePasswordEvent.NavigateToMedicalProfile(userName))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Profile API exception: ${e.message}", e)
            _events.send(ChangePasswordEvent.NavigateToMedicalProfile(userName))
        }
    }

    private fun getErrorMessageFromException(exception: Exception): String {
        return when (exception) {
            is SocketTimeoutException -> "서버 응답 시간이 초과되었습니다\n다시 시도해주세요"
            is UnknownHostException -> "서버에 연결할 수 없습니다\n네트워크를 확인해주세요"
            is IOException -> "네트워크 연결을 확인해주세요"
            else -> "오류가 발생했습니다\n다시 시도해주세요"
        }
    }
}
