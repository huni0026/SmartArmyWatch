package com.platformforge.tiger.presentation.ui.screen.auth

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platformforge.tiger.manager.AuthManager
import com.platformforge.tiger.manager.BeaconManager
import com.platformforge.tiger.network.RetrofitClient
import com.platformforge.tiger.network.encryption.EncryptionParamsManager
import com.platformforge.tiger.service.AuthApiService
import com.platformforge.tiger.service.ChangePasswordRequest
import com.platformforge.tiger.service.LoginRequest
import com.platformforge.tiger.service.MonitoringService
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

data class PasswordInputUiState(
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

// =============================================================================
// Navigation Events
// =============================================================================

sealed class PasswordInputEvent {
    data class NavigateToHome(val userName: String) : PasswordInputEvent()
    data class NavigateToMedicalProfile(val userName: String) : PasswordInputEvent()
    data object NavigateToChangePassword : PasswordInputEvent()
    data class ShowToast(val message: String) : PasswordInputEvent()
}

// =============================================================================
// ViewModel
// =============================================================================

class PasswordInputViewModel : ViewModel() {

    companion object {
        private const val TAG = "PasswordInputViewModel"
    }

    // API Services
    private val authService = RetrofitClient.createService(AuthApiService::class.java)
    private val profileService = RetrofitClient.createService(ProfileApiService::class.java)

    // UI State
    private val _uiState = MutableStateFlow(PasswordInputUiState())
    val uiState: StateFlow<PasswordInputUiState> = _uiState.asStateFlow()

    // One-time events (navigation, toast)
    private val _events = Channel<PasswordInputEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    // =============================================================================
    // Public Methods
    // =============================================================================

    fun initialize(context: Context) {
        AuthManager.init(context)
        BeaconManager.init(context)
    }

    fun onPasswordChanged(newPassword: String) {
        _uiState.value = _uiState.value.copy(password = newPassword)
    }

    fun onTogglePasswordVisibility() {
        _uiState.value = _uiState.value.copy(
            isPasswordVisible = !_uiState.value.isPasswordVisible
        )
    }

    fun clearErrorMessage() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun login(context: Context, regiment: String, company: String, number: String) {
        val password = _uiState.value.password
        if (password.isEmpty() || _uiState.value.isLoading) return

        val userId = "$regiment$company$number"

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            try {
                val response = authService.login(LoginRequest(userId, password))

                if (response.isSuccessful) {
                    response.body()?.let { loginResponse ->
                        // 토큰 저장
                        AuthManager.saveTokens(
                            loginResponse.accessToken,
                            loginResponse.refreshToken,
                            loginResponse.expiresIn
                        )
                        // 사용자 정보 저장
                        AuthManager.saveUserInfo(
                            hunName = loginResponse.hunName,
                            eduRgmn = loginResponse.eduRgmn,
                            eduCmpn = loginResponse.eduCmpn,
                            battalion = loginResponse.battalion,
                            hunNo = loginResponse.hunNo,
                            gisu = loginResponse.gisu,
                            eduPltn = loginResponse.eduPltn,
                            eduSqud = loginResponse.eduSqud,
                            watchId = loginResponse.watchId
                        )

                        // KCMVP 자동 갱신 시작 (세션은 MyApplication에서 이미 초기화됨)
                        EncryptionParamsManager.startAutoRefresh()

                        // MonitoringService 시작
                        startMonitoringService(context)

                        // pwLocked가 0이면 비밀번호 변경 화면으로 이동
                        if (loginResponse.pwLocked == 0) {
                            Log.d(TAG, "pwLocked=0, 비밀번호 변경 필요")
                            checkProfileAndNavigate(loginResponse.hunName)
                            // huni
                            // _events.send(PasswordInputEvent.NavigateToChangePassword)
                            // _events.send(PasswordInputEvent.ShowToast("비밀번호 변경이 필요합니다"))

                        } else {
                            // 프로필 상태 확인 후 네비게이션
                            checkProfileAndNavigate(loginResponse.hunName)
                        }
                    }
                } else {
                    val errorMsg = getErrorMessageFromStatusCode(response.code())
                    _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
                    _events.send(PasswordInputEvent.ShowToast(errorMsg))
                }
            } catch (e: Exception) {
                val errorMsg = getErrorMessageFromException(e)
                _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
                _events.send(PasswordInputEvent.ShowToast(errorMsg))
            }

            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    /**
     * 비밀번호 변경
     * 성공 시 프로필 상태 확인 후 네비게이션
     */
    fun changePassword() {
        val newPassword = _uiState.value.password
        if (newPassword.isEmpty() || _uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            try {
                val response = authService.changePassword(ChangePasswordRequest(newPassword))

                if (response.isSuccessful && response.body()?.success == true) {
                    Log.d(TAG, "비밀번호 변경 성공")
                    _events.send(PasswordInputEvent.ShowToast("비밀번호가 변경되었습니다"))

                    // 비밀번호 변경 완료 후 프로필 상태 확인
                    val userName = AuthManager.authState.value.hunName ?: ""
                    checkProfileAndNavigate(userName)
                } else {
                    val errorMsg = response.body()?.message ?: "비밀번호 변경에 실패했습니다"
                    _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
                    _events.send(PasswordInputEvent.ShowToast(errorMsg))
                }
            } catch (e: Exception) {
                val errorMsg = getErrorMessageFromException(e)
                _uiState.value = _uiState.value.copy(errorMessage = errorMsg)
                _events.send(PasswordInputEvent.ShowToast(errorMsg))
            }

            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    // =============================================================================
    // Private Methods
    // =============================================================================

    private fun startMonitoringService(context: Context) {
        try {
            val monitoringIntent = Intent(context, MonitoringService::class.java)
            context.startForegroundService(monitoringIntent)
            Log.d(TAG, "MonitoringService started (includes MQTT)")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start MonitoringService", e)
        }
    }

    private suspend fun checkProfileAndNavigate(userName: String) {
        Log.d(TAG, ">>> Starting profile API call...")
        try {
            Log.d(TAG, ">>> Calling profileService.getProfile()")
            val profileResponse = profileService.getProfile()
            Log.d(TAG, ">>> Profile API response received")

            if (profileResponse.isSuccessful) {
                val profile = profileResponse.body()
                val infoStatus = profile?.infoStatus ?: ""
                Log.d(TAG, "Profile infoStatus: $infoStatus")

                if (infoStatus == "COMPLETED") {
                    _events.send(PasswordInputEvent.NavigateToHome(userName))
                } else {
                    _events.send(PasswordInputEvent.NavigateToMedicalProfile(userName))
                }
            } else {
                Log.e(TAG, "Profile API failed: ${profileResponse.code()}")
                _events.send(PasswordInputEvent.NavigateToMedicalProfile(userName))
            }
        } catch (e: Exception) {
            Log.e(TAG, ">>> Profile API exception: ${e.javaClass.simpleName}")
            Log.e(TAG, ">>> Exception message: ${e.message}", e)
            _events.send(PasswordInputEvent.NavigateToMedicalProfile(userName))
        }

        _events.send(PasswordInputEvent.ShowToast("로그인 성공: $userName"))
    }

    private fun getErrorMessageFromStatusCode(statusCode: Int): String {
        return when (statusCode) {
            400 -> "ID와 패스워드를 확인해주세요"
            401 -> "아이디 또는 비밀번호가\n올바르지 않습니다"
            403 -> "접근 권한이 없습니다"
            404 -> "존재하지 않는 사용자입니다"
            500 -> "서버 오류가 발생했습니다\n잠시 후 다시 시도해주세요"
            503 -> "서버 점검 중입니다\n잠시 후 다시 시도해주세요"
            else -> "로그인에 실패했습니다\n(코드: $statusCode)"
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
