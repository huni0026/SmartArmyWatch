package com.platformforge.tiger.manager

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.platformforge.tiger.encryption.EncryptionManager
import com.platformforge.tiger.network.encryption.EncryptionParamsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object AuthManager {
    private const val TAG = "AuthManager"
    private const val TOKEN_EXPIRY_BUFFER = 60000L // 1분 버퍼 (만료 1분 전에 갱신)

    private lateinit var prefs: SharedPreferences
    private val _authState = MutableStateFlow(AuthState())
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    fun init(context: Context) {
        val masterKey = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        prefs = EncryptedSharedPreferences.create(
            "auth_prefs",
            masterKey,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        loadAuthState()
        validateStoredTokens() // 앱 시작 시 저장된 토큰 검증
    }

    /**
     * AuthManager가 초기화되었는지 확인
     * @return true if prefs is initialized, false otherwise
     */
    fun isInitialized(): Boolean = ::prefs.isInitialized

    fun saveTokens(accessToken: String, refreshToken: String, expiresIn: Int) {
        val expiryTime = System.currentTimeMillis() + (expiresIn * 1000L)
        Log.d(TAG, "Saving tokens - Expires at: ${java.util.Date(expiryTime)}")

        prefs.edit().apply {
            putString("access_token", accessToken)
            putString("refresh_token", refreshToken)
            putLong("token_expiry", expiryTime)
            putLong("refresh_token_expiry", expiryTime + (30 * 24 * 60 * 60 * 1000L)) // RefreshToken은 30일
            apply()
        }
        loadAuthState()
    }

    fun saveUserInfo(
        hunName: String,
        eduRgmn: Int,
        eduCmpn: Int,
        battalion: Int,
        hunNo: String,
        armyNo: String? = null,
        eduYear: Int = 0,
        gisu: String? = null,
        eduPltn: Int = 0,
        eduSqud: Int = 0,
        watchId: String? = null,
        inStatus: Int = 0
    ) {
        prefs.edit().apply {
            putString("hun_name", hunName)
            putInt("edu_rgmn", eduRgmn)
            putInt("edu_cmpn", eduCmpn)
            putInt("battalion", battalion)
            putString("hun_no", hunNo)
            putString("army_no", armyNo)
            putInt("edu_year", eduYear)
            putString("gisu", gisu)
            putInt("edu_pltn", eduPltn)
            putInt("edu_squd", eduSqud)
            putString("watch_id", watchId)
            putInt("in_status", inStatus)
            apply()
        }
        loadAuthState()
    }

    fun clearAuth() {
        Log.d(TAG, "Clearing all authentication data")
        prefs.edit().clear().apply()
        _authState.value = AuthState()

        // 비콘 데이터도 함께 삭제
        BeaconManager.clearBeaconMasters()
        Log.d(TAG, "Beacon masters cleared on logout")

        // KCMVP 세션 폐기
        EncryptionParamsManager.stopAutoRefresh()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                EncryptionParamsManager.revokeSession()
                Log.d("KCMVP", "KCMVP session revoked on logout")
            } catch (e: Exception) {
                Log.e("KCMVP", "Error revoking KCMVP session", e)
            }
        }
        EncryptionManager.clear()
    }

    fun getAccessToken(): String? {
        val token = prefs.getString("access_token", null)
        if (token != null && isAccessTokenExpired()) {
            Log.d(TAG, "Access token expired, returning null")
            return null
        }
        return token
    }

    fun getRefreshToken(): String? {
        val token = prefs.getString("refresh_token", null)
        if (token != null && isRefreshTokenExpired()) {
            Log.d(TAG, "Refresh token expired, clearing auth")
            clearAuth()
            return null
        }
        return token
    }

    fun isTokenExpired(): Boolean = isAccessTokenExpired()

    fun isAccessTokenExpired(): Boolean {
        val expiry = prefs.getLong("token_expiry", 0)
        val now = System.currentTimeMillis()
        // 버퍼를 고려하여 만료 1분 전에 갱신하도록 함
        return now > (expiry - TOKEN_EXPIRY_BUFFER)
    }

    fun isRefreshTokenExpired(): Boolean {
        val expiry = prefs.getLong("refresh_token_expiry", 0)
        return System.currentTimeMillis() > expiry
    }

    /**
     * 앱 시작 시 저장된 토큰의 유효성을 검증
     * 만료된 토큰은 자동으로 제거
     */
    private fun validateStoredTokens() {
        Log.d(TAG, "Validating stored tokens...")

        val accessToken = prefs.getString("access_token", null)
        val refreshToken = prefs.getString("refresh_token", null)

        if (accessToken == null && refreshToken == null) {
            Log.d(TAG, "No tokens found")
            return
        }

        // RefreshToken이 만료된 경우 모든 인증 정보 제거
        if (isRefreshTokenExpired()) {
            Log.d(TAG, "Refresh token expired, clearing all auth data")
            clearAuth()
            return
        }

        // AccessToken이 만료되었지만 RefreshToken이 유효한 경우
        if (isAccessTokenExpired() && refreshToken != null) {
            Log.d(TAG, "Access token expired but refresh token is valid")
            // AccessToken만 제거 (RefreshToken으로 갱신 필요)
            prefs.edit().remove("access_token").apply()
            loadAuthState()
        }

        Log.d(TAG, "Token validation complete")
    }

    private fun loadAuthState() {
        _authState.value = AuthState(
            isLoggedIn = !getAccessToken().isNullOrEmpty(),
            accessToken = getAccessToken(),
            refreshToken = getRefreshToken(),
            hunName = prefs.getString("hun_name", null),
            eduRgmn = prefs.getInt("edu_rgmn", 0),
            eduCmpn = prefs.getInt("edu_cmpn", 0),
            battalion = prefs.getInt("battalion", 0),
            hunNo = prefs.getString("hun_no", null),
            armyNo = prefs.getString("army_no", null),
            eduYear = prefs.getInt("edu_year", 0),
            gisu = prefs.getString("gisu", null),
            eduPltn = prefs.getInt("edu_pltn", 0),
            eduSqud = prefs.getInt("edu_squd", 0),
            watchId = prefs.getString("watch_id", null),
            inStatus = prefs.getInt("in_status", 0)
        )
    }

    data class AuthState(
        val isLoggedIn: Boolean = false,
        val accessToken: String? = null,
        val refreshToken: String? = null,
        val hunName: String? = null,
        val eduRgmn: Int = 0,
        val eduCmpn: Int = 0,
        val battalion: Int = 0,
        val hunNo: String? = null,
        val armyNo: String? = null,
        val eduYear: Int = 0,
        val gisu: String? = null,
        val eduPltn: Int = 0,
        val eduSqud: Int = 0,
        val watchId: String? = null,
        val inStatus: Int = 0
    )
}