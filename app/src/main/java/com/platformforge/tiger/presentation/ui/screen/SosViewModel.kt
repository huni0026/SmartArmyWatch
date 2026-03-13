package com.platformforge.tiger.presentation.ui.screen

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platformforge.tiger.data.model.sos.SosRequest
import com.platformforge.tiger.data.model.monitoring.GpsStatus
import com.platformforge.tiger.data.model.monitoring.SensorStatus
import com.platformforge.tiger.service.MonitoringService
import com.platformforge.tiger.service.SosApiService
import com.platformforge.tiger.utils.LogTags
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// =============================================================================
// UI State Models
// =============================================================================

/**
 * SOS 화면의 UI 상태
 */
data class SosUiState(
    val isLoading: Boolean = false,
    val isSent: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    // 센서 상태
    val hasGpsData: Boolean = false,
    val hasHeartRateData: Boolean = false,
    val hasBeaconData: Boolean = false,
    val gpsStatus: GpsStatus = GpsStatus.DISABLED,
    val heartRateStatus: SensorStatus = SensorStatus.UNAVAILABLE,
    // 센서 데이터
    val latitude: Double? = null,
    val longitude: Double? = null,
    val heartRate: Int = 0,
    val beaconId: String? = null,
    // 자동 복귀 카운트다운
    val autoCloseCountdown: Int = 0,
    // 재시도 횟수 (로그용)
    val retryCount: Int = 0
)

// =============================================================================
// ViewModel
// =============================================================================

class SosViewModel : ViewModel() {

    companion object {
        private const val TAG = LogTags.SOS_API
        private const val AUTO_CLOSE_DELAY_SECONDS = 5 // 성공 후 5초 대기
        private const val DATA_COLLECTION_TIMEOUT_MS = 2000L // 2초 내 데이터 수집 (센서 데이터 없어도 전송)
        private const val RETRY_DELAY_MS = 2000L // 실패 시 2초 후 재시도
    }

    // Dependencies
    private val sosApiService = SosApiService()

    // UI State
    private val _uiState = MutableStateFlow(SosUiState())
    val uiState: StateFlow<SosUiState> = _uiState.asStateFlow()

    // MonitoringService 인스턴스 (외부에서 주입받음)
    private var monitoringService: MonitoringService? = null
    private var monitoringStateCollectionJob: Job? = null
    private var autoCloseJob: Job? = null
    private var retryJob: Job? = null

    // =============================================================================
    // Public Methods
    // =============================================================================

    /**
     * MonitoringService 바인딩
     * SosScreen에서 호출하여 서비스 인스턴스 전달
     */
    fun bindMonitoringService(service: MonitoringService) {
        this.monitoringService = service
        Log.d(TAG, "MonitoringService bound to SosViewModel")
    }

    /**
     * 센서 데이터 수집 시작 및 자동 SOS 전송
     * 화면 진입 시 자동으로 호출
     */
    fun startSosSequence() {
        Log.d(TAG, "Starting SOS sequence")

        // 이미 전송 중이거나 전송 완료된 경우 중복 방지
        if (_uiState.value.isLoading || _uiState.value.isSent) {
            Log.d(TAG, "SOS sequence already in progress or completed")
            return
        }

        // MonitoringService가 바인딩되지 않은 경우
        if (monitoringService == null) {
            Log.e(TAG, "MonitoringService not bound")
            _uiState.value = _uiState.value.copy(
                errorMessage = "모니터링 서비스에 연결할 수 없습니다"
            )
            return
        }

        viewModelScope.launch {
            // 센서 상태 모니터링 시작
            startMonitoringSensorStates()

            // 데이터 수집 대기
            delay(DATA_COLLECTION_TIMEOUT_MS)

            // 수집된 데이터로 SOS 전송
            sendSosRequestFromSensors()
        }
    }

    /**
     * 수동 재시도 (재시도 버튼 클릭 시)
     */
    fun retrySos() {
        Log.d(TAG, "Manual retry requested")
        retryJob?.cancel()
        retryJob = null
        _uiState.value = _uiState.value.copy(
            retryCount = 0,
            errorMessage = null
        )
        startSosSequence()
    }

    /**
     * 자동 복귀 카운트다운 취소
     */
    fun cancelAutoClose() {
        autoCloseJob?.cancel()
        autoCloseJob = null
        _uiState.value = _uiState.value.copy(autoCloseCountdown = 0)
        Log.d(TAG, "Auto-close countdown cancelled")
    }

    /**
     * SOS 상태 초기화 (화면 재진입 시 사용)
     */
    fun resetState() {
        monitoringStateCollectionJob?.cancel()
        monitoringStateCollectionJob = null
        autoCloseJob?.cancel()
        autoCloseJob = null
        retryJob?.cancel()
        retryJob = null
        _uiState.value = SosUiState()
        Log.d(TAG, "SOS state reset")
    }

    // =============================================================================
    // Private Helper Methods
    // =============================================================================

    /**
     * MonitoringService의 StateFlow를 구독하여 센서 상태 모니터링
     */
    private fun startMonitoringSensorStates() {
        val service = monitoringService ?: return

        monitoringStateCollectionJob?.cancel()
        monitoringStateCollectionJob = viewModelScope.launch {
            service.state.collect { monitoringState ->
                // GPS 데이터
                val hasGps = monitoringState.currentData?.let {
                    it.latitude != 0.0 && it.longitude != 0.0
                } ?: false

                // 심박수 데이터
                val hasHeartRate = monitoringState.currentData?.heartRate?.let { it > 0 } ?: false

                // 비콘 데이터
                val hasBeacon = monitoringState.currentBeaconId != null

                Log.d(TAG, "Sensor states - GPS: $hasGps, HR: $hasHeartRate, Beacon: $hasBeacon")

                _uiState.value = _uiState.value.copy(
                    hasGpsData = hasGps,
                    hasHeartRateData = hasHeartRate,
                    hasBeaconData = hasBeacon,
                    gpsStatus = monitoringState.gpsStatus,
                    heartRateStatus = monitoringState.heartRateStatus,
                    latitude = monitoringState.currentData?.latitude,
                    longitude = monitoringState.currentData?.longitude,
                    heartRate = monitoringState.currentData?.heartRate ?: 0,
                    beaconId = monitoringState.currentBeaconId
                )
            }
        }
    }

    /**
     * 수집된 센서 데이터로 SOS 요청 전송
     * 비콘 우선 정책: 비콘이 있으면 GPS는 null, 없으면 GPS 전송
     * 실패 시 성공할 때까지 2초 간격으로 자동 재시도
     */
    private suspend fun sendSosRequestFromSensors() {
        val currentState = _uiState.value

        // 데이터 수집 상태 로깅
        Log.d(TAG, "Sensor data status - GPS: ${currentState.hasGpsData}, Beacon: ${currentState.hasBeaconData}")

        // 비콘 우선, 없으면 GPS
        val latitude = if (currentState.hasBeaconData) null else currentState.latitude
        val longitude = if (currentState.hasBeaconData) null else currentState.longitude

        // 비콘 MAC 주소를 서버 형식으로 정규화 (콜론 제거, 대문자)
        val beaconId = currentState.beaconId?.let {
            com.platformforge.tiger.manager.BeaconManager.normalizeBeaconMacAddress(it)
        }

        Log.d(TAG, "Sending SOS with GPS: ($latitude, $longitude), Beacon: $beaconId")

        // SOS 요청 데이터 생성
        val request = SosRequest(
            latitude = latitude,
            longitude = longitude,
            beaconId = beaconId
        )

        // 성공할 때까지 재시도
        sendWithAutoRetry(request)
    }

    /**
     * SOS 요청을 성공할 때까지 자동 재시도
     * @param request SOS 요청 데이터
     */
    private fun sendWithAutoRetry(request: SosRequest) {
        retryJob?.cancel()
        retryJob = viewModelScope.launch {
            var attemptCount = 0
            var success = false

            while (!success && isActive) {
                attemptCount++

                if (attemptCount > 1) {
                    Log.d(TAG, "SOS 재시도 #${attemptCount - 1}")
                    _uiState.value = _uiState.value.copy(retryCount = attemptCount - 1)
                }

                setLoadingState()

                try {
                    // API 호출
                    val response = sosApiService.sendSosRequest(request)

                    if (response?.success == true) {
                        // 의료시설 정보 포맷팅 (모든 시설 표시)
                        val medicalInfo = response.medicalFacilities?.takeIf { it.isNotEmpty() }?.let { facilities ->
                            val facilityList = facilities.joinToString("\n") { "• ${it.name} (${it.distance})" }
                            "\n\n인근 의료시설:\n$facilityList"
                        } ?: ""

                        val successMsg = (response.message ?: "SOS 요청이 전송되었습니다") + medicalInfo

                        Log.d(TAG, "SOS request sent successfully${if (attemptCount > 1) " (after ${attemptCount - 1} retries)" else ""}")
                        Log.d(TAG, "SOS response: sosId=${response.sosId}, facilities count=${response.medicalFacilities?.size ?: 0}")

                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isSent = true,
                            successMessage = successMsg,
                            errorMessage = null,
                            retryCount = attemptCount - 1
                        )

                        success = true
                        // 성공 시 자동 복귀 카운트다운 시작
                        startAutoCloseCountdown()
                    } else {
                        Log.e(TAG, "SOS request failed (attempt $attemptCount): ${response?.message}")
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isSent = false,
                            errorMessage = response?.message ?: "SOS 요청 전송 실패",
                            successMessage = null,
                            retryCount = attemptCount - 1
                        )

                        // 실패 시 2초 대기 후 재시도
                        delay(RETRY_DELAY_MS)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error sending SOS request (attempt $attemptCount)", e)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isSent = false,
                        errorMessage = "네트워크 오류: ${e.message}",
                        successMessage = null,
                        retryCount = attemptCount - 1
                    )

                    // 예외 발생 시 2초 대기 후 재시도
                    delay(RETRY_DELAY_MS)
                }
            }
        }
    }

    /**
     * 자동 복귀 카운트다운 시작 (성공 후 5초)
     */
    private fun startAutoCloseCountdown() {
        autoCloseJob?.cancel()
        autoCloseJob = viewModelScope.launch {
            for (i in AUTO_CLOSE_DELAY_SECONDS downTo 1) {
                _uiState.value = _uiState.value.copy(autoCloseCountdown = i)
                delay(1000L)
            }
            // 카운트다운 종료 시 0으로 설정 (화면 닫기는 UI에서 처리)
            _uiState.value = _uiState.value.copy(autoCloseCountdown = 0)
        }
    }

    private fun setLoadingState() {
        _uiState.value = _uiState.value.copy(
            isLoading = true,
            errorMessage = null,
            successMessage = null
        )
    }

    override fun onCleared() {
        super.onCleared()
        monitoringStateCollectionJob?.cancel()
        autoCloseJob?.cancel()
        retryJob?.cancel()
        Log.d(TAG, "SosViewModel cleared")
    }
}
