package com.platformforge.tiger.manager

import android.app.NotificationManager
import android.content.Context
import android.media.RingtoneManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.platformforge.tiger.MyApplication
import com.platformforge.tiger.R
import com.platformforge.tiger.network.RetrofitClient
import com.platformforge.tiger.service.BeaconMasterApiService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 비콘 마스터 관리자
 *
 * 서버에서 등록된 비콘 MAC 주소 목록을 가져와 관리합니다.
 * - 메모리(StateFlow)에만 저장 (영구 저장 안 함)
 * - 앱 종료 시 자동 삭제
 * - StateFlow로 반응형 상태 공유
 */
object BeaconManager {
    private const val TAG = "BeaconManager"

    private var isInitialized = false
    private val _beaconMasters = MutableStateFlow<Set<String>>(emptySet())
    val beaconMasters: StateFlow<Set<String>> = _beaconMasters.asStateFlow()

    // 로딩 상태 관리
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _lastLoadSuccess = MutableStateFlow(false)
    val lastLoadSuccess: StateFlow<Boolean> = _lastLoadSuccess.asStateFlow()

    // 동시 호출 방지를 위한 Mutex
    private val loadMutex = Mutex()

    /**
     * BeaconManager 초기화
     *
     * @param context Application Context (사용하지 않지만 호환성 유지)
     */
    fun init(context: Context) {
        if (isInitialized) {
            Log.d(TAG, "BeaconManager already initialized")
            return
        }

        isInitialized = true
        Log.d(TAG, "BeaconManager initialized (memory-only mode)")
    }

    /**
     * BeaconManager가 초기화되었는지 확인
     */
    fun isInitialized(): Boolean = isInitialized

    /**
     * 비콘 마스터 목록을 성공할 때까지 무한 재시도
     *
     * 지수 백오프 전략:
     * - 1차: 즉시 시도
     * - 2차: 2초 후
     * - 3차: 5초 후
     * - 4차: 10초 후
     * - 5차: 30초 후
     * - 6차 이상: 60초 간격 반복
     *
     * @return 성공 시 true (절대 false를 반환하지 않음)
     */
    suspend fun loadBeaconMastersUntilSuccess(): Boolean {
        loadMutex.withLock {
            if (_isLoading.value) {
                Log.d(TAG, "⏳ Beacon masters already loading by another coroutine, waiting...")
                return _lastLoadSuccess.value
            }

            _isLoading.value = true
            var attemptCount = 0
            val retryDelays = listOf(0L, 2000L, 5000L, 10000L, 30000L, 60000L)

            while (true) {
                attemptCount++
                Log.d(TAG, "🔄 [Attempt $attemptCount] Trying to load beacon masters...")

                val success = loadBeaconMasters()

                if (success) {
                    Log.d(TAG, "✅ [Attempt $attemptCount] Beacon masters loaded successfully!")
                    _isLoading.value = false
                    _lastLoadSuccess.value = true
                    return true
                }

                // 실패 시 재시도 간격 계산 (최대 60초)
                val delayMs = if (attemptCount <= retryDelays.size) {
                    retryDelays[attemptCount - 1]
                } else {
                    60000L
                }

                if (delayMs > 0) {
                    Log.w(TAG, "⏱️  [Attempt $attemptCount] Failed. Retrying in ${delayMs / 1000} seconds...")
                    delay(delayMs)
                } else {
                    Log.w(TAG, "⏱️  [Attempt $attemptCount] Failed. Retrying immediately...")
                }

                // 인증 상태 재확인 (401 에러는 TokenAuthenticator가 자동으로 토큰 갱신 처리)
                if (!AuthManager.authState.value.isLoggedIn) {
                    Log.w(TAG, "⚠️  User logged out during retry. Please log in again.")
                    // 로그인 상태가 아니면 계속 재시도 (로그인 시 다시 시도)
                }
            }
        }
    }

    /**
     * 서버에서 비콘 마스터 목록을 가져와 메모리에 저장
     *
     * 안전 검증: API 호출 전 인증 상태 확인 (토큰 및 로그인 필수)
     *
     * @return 성공 여부
     */
    suspend fun loadBeaconMasters(): Boolean {
        if (!isInitialized) {
            Log.e(TAG, "❌ BeaconManager not initialized. Call init() first.")
            return false
        }

        // 안전 검증 1: AuthManager 초기화 확인
        if (!AuthManager.isInitialized()) {
            Log.e(TAG, "❌ AuthManager not initialized, cannot load beacons")
            return false
        }

        // 안전 검증 2: 로그인 상태 확인
        if (!AuthManager.authState.value.isLoggedIn) {
            Log.e(TAG, "❌ User not logged in, cannot load beacons")
            return false
        }

        // 안전 검증 3: accessToken 존재 확인
        val accessToken = AuthManager.getAccessToken()
        if (accessToken.isNullOrEmpty()) {
            Log.e(TAG, "❌ Access token is null or empty, cannot load beacons")
            return false
        }

        return try {
            Log.d(TAG, "🔄 Fetching beacon masters from server...")
            Log.d(TAG, "   Auth: token=${accessToken.take(20)}..., user=${AuthManager.authState.value.hunName}")

            val beaconService = RetrofitClient.createService(BeaconMasterApiService::class.java)
            val response = beaconService.getBeaconMasters()

            when {
                response.isSuccessful -> {
                    val beaconList = response.body() ?: emptyList()
                    Log.d(TAG, "📥 Received ${beaconList.size} beacon masters from server: $beaconList")

                    // Set으로 변환하여 중복 제거
                    val beaconSet = beaconList.toSet()

                    // StateFlow에만 저장 (메모리 전용)
                    _beaconMasters.value = beaconSet

                    Log.d(TAG, "✅ Beacon masters loaded to memory: ${beaconSet.size} beacons")
                    Log.d(TAG, "   Beacon list: $beaconSet")
                    true
                }
                response.code() == 401 -> {
                    Log.e(TAG, "❌ Unauthorized (401) - token invalid or expired")
                    false
                }
                response.code() == 403 -> {
                    Log.e(TAG, "❌ Forbidden (403) - insufficient permissions")
                    false
                }
                else -> {
                    Log.e(TAG, "❌ Failed to fetch beacon masters. HTTP ${response.code()}: ${response.message()}")
                    false
                }
            }
        } catch (e: java.net.UnknownHostException) {
            Log.e(TAG, "❌ Network error: Cannot reach server (UnknownHostException)", e)
            false
        } catch (e: java.net.SocketTimeoutException) {
            Log.e(TAG, "❌ Network error: Request timeout (SocketTimeoutException)", e)
            false
        } catch (e: java.io.IOException) {
            Log.e(TAG, "❌ Network error: I/O exception", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "❌ Unexpected error loading beacon masters", e)
            false
        }
    }

    /**
     * 주어진 MAC 주소가 등록된 비콘인지 확인
     *
     * 대소문자, 콜론(:), 하이픈(-), 공백 구분 없이 비교합니다.
     * 예: "FB:14:26:00:01:3E", "fb:14:26:00:01:3e", "FB142600013E", "fb-14-26-00-01-3e" 모두 매칭
     *
     * @param macAddress 확인할 MAC 주소
     * @return 등록된 비콘이면 true, 아니면 false
     */
    fun isRegisteredBeacon(macAddress: String): Boolean {
        // 입력 MAC 주소 정규화 (공백 제거, 소문자, 콜론/하이픈 제거)
        val normalizedInput = macAddress.trim().lowercase().replace(":", "").replace("-", "")

        // 서버 목록의 정규화된 비콘 주소들
        val normalizedBeacons = _beaconMasters.value.map {
            it.trim().lowercase().replace(":", "").replace("-", "")
        }

        // 매칭 확인 (로그 최소화: 등록된 비콘만 로그 출력)
        return normalizedBeacons.contains(normalizedInput)
    }

    /**
     * 등록된 비콘 목록 반환
     *
     * @return 등록된 비콘 MAC 주소 Set
     */
    fun getRegisteredBeacons(): Set<String> {
        return _beaconMasters.value
    }

    /**
     * 비콘 마스터 목록 초기화 (메모리에서만 삭제)
     */
    fun clearBeaconMasters() {
        Log.d(TAG, "Clearing all beacon masters from memory")
        _beaconMasters.value = emptySet()
    }

    /**
     * 비콘 MAC 주소를 서버 전송용 형식으로 정규화
     *
     * BLE에서 받은 MAC 주소 (예: "DC:0D:30:25:6E:7F")를
     * 서버가 요구하는 형식 (예: "DC0D30256E7F")으로 변환
     *
     * @param macAddress 원본 MAC 주소 (콜론 포함/미포함, 대소문자 무관)
     * @return 정규화된 MAC 주소 (콜론 제거, 대문자)
     */
    fun normalizeBeaconMacAddress(macAddress: String): String {
        return macAddress.uppercase().replace(":", "")
    }
}
