package com.platformforge.tiger.service.monitoring

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.app.ActivityCompat
import com.platformforge.tiger.utils.LogTags

/**
 * GPS 위치 모니터링 클래스
 *
 * GPS Provider 및 GNSS 위성 상태를 모니터링하고,
 * 배터리 레벨과 속도에 따라 적응형 주기 조정
 */
class LocationMonitor(
    private val context: Context,
    private val callback: LocationMonitorCallback
) : LocationListener {

    companion object {
        private const val TAG = LogTags.MONITORING_SERVICE

        // 배터리 레벨 임계값 (BatteryMonitor와 동일)
        private const val BATTERY_HIGH = 50
        private const val BATTERY_MEDIUM = 30
        private const val BATTERY_LOW = 15
    }

    /**
     * 위치 모니터 콜백 인터페이스
     */
    interface LocationMonitorCallback {
        /**
         * 위치 업데이트 시 호출
         * @param location GPS 위치 정보
         */
        fun onLocationUpdated(location: Location)

        /**
         * GNSS 위성 상태 변경 시 호출
         * @param usedSatellites GPS Fix에 사용된 위성 개수
         * @param totalSatellites 감지된 전체 위성 개수
         */
        fun onGnssStatusChanged(usedSatellites: Int, totalSatellites: Int)

        /**
         * 위치 에러 발생 시 호출
         * @param error 에러 메시지
         */
        fun onLocationError(error: String)

        /**
         * GPS 제공자 상태 변경 시 호출
         * @param enabled GPS 제공자 활성화 여부
         */
        fun onProviderStatusChanged(enabled: Boolean)
    }

    // LocationManager
    private val locationManager: LocationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var isMonitoring: Boolean = false

    // 위치 데이터
    private var lastLocation: Location? = null
    private var lastLocationTimestamp: Long = 0

    // GPS 설정 (배터리 기반 적응형)
    private var currentGpsInterval: Long = 30000L  // 기본 30초 (최적화: 15초→30초)
    private var currentGpsDistance: Float = 10f     // 기본 10m

    // GNSS 위성 추적
    private var gnssStatusCallback: GnssStatus.Callback? = null
    private var satelliteCount: Int = 0
    private var totalSatellites: Int = 0

    /**
     * 위치 모니터링 시작
     * @param batteryLevel 배터리 레벨 (0-100), 기본값 100
     */
    fun start(batteryLevel: Int = 100): Boolean {
        if (isMonitoring) {
            Log.w(TAG, "LocationMonitor already started")
            return true
        }

        // 권한 확인
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            val error = "Location permission not granted"
            Log.e(TAG, "❌ $error")
            callback.onLocationError(error)
            return false
        }

        try {
            // 배터리 레벨에 따른 GPS 주기 결정
            val (interval, distance) = getGpsIntervalForBattery(batteryLevel)
            currentGpsInterval = interval
            currentGpsDistance = distance

            // GPS Provider 확인
            if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                val error = "GPS provider is not enabled"
                Log.e(TAG, "❌ $error")
                callback.onLocationError(error)
                callback.onProviderStatusChanged(false)
                return false
            }

            // Last Known Location 로드 (GPS Fix 실패 시 fallback)
            val lastKnownLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            if (lastKnownLocation != null) {
                lastLocation = lastKnownLocation
                Log.d(TAG, "Loaded last known GPS location: ${lastKnownLocation.latitude}, ${lastKnownLocation.longitude}")
            }

            // GPS 위치 업데이트 시작
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                currentGpsInterval,
                currentGpsDistance,
                this
            )

            // Network Provider 추가 (실내 환경 대응, GPS의 2배 주기)
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                try {
                    locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        currentGpsInterval * 2,  // GPS의 2배 주기
                        currentGpsDistance * 2,   // GPS의 2배 거리
                        this
                    )
                    Log.d(TAG, "Network Provider enabled for indoor fallback")
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to enable Network Provider: ${e.message}")
                }
            }

            isMonitoring = true
            Log.d(TAG, "✅ LocationMonitor started: interval=${currentGpsInterval}ms, distance=${currentGpsDistance}m, battery=$batteryLevel%")

            // GNSS 위성 추적 시작
            startGnssStatusMonitoring()

            return true

        } catch (e: Exception) {
            val error = "Failed to start location monitoring: ${e.message}"
            Log.e(TAG, "❌ $error", e)
            callback.onLocationError(error)
            return false
        }
    }

    /**
     * 위치 모니터링 중지
     */
    fun stop() {
        if (!isMonitoring) {
            Log.w(TAG, "LocationMonitor already stopped")
            return
        }

        try {
            locationManager.removeUpdates(this)
            stopGnssStatusMonitoring()
            isMonitoring = false
            Log.d(TAG, "✅ LocationMonitor stopped")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error stopping location monitoring", e)
        }
    }

    /**
     * 배터리 레벨 기반 GPS 주기 조정
     * @param batteryLevel 배터리 레벨 (0-100)
     */
    fun updateGpsIntervalByBattery(batteryLevel: Int) {
        val (interval, distance) = getGpsIntervalForBattery(batteryLevel)
        val speed = lastLocation?.speed ?: 0f
        val adjustedInterval = adjustGpsIntervalBySpeed(interval, speed)

        // 현재 주기와 다르면 재시작
        if (adjustedInterval != currentGpsInterval || distance != currentGpsDistance) {
            currentGpsInterval = adjustedInterval
            currentGpsDistance = distance
            Log.d(TAG, "Updating GPS interval: ${currentGpsInterval}ms, distance=${currentGpsDistance}m (battery=$batteryLevel%, speed=$speed m/s)")

            if (isMonitoring) {
                stop()
                start(batteryLevel)
            }
        }
    }

    /**
     * 배터리 레벨 기반 GPS 주기 결정
     * @param battery 배터리 퍼센트 (0-100)
     * @return Pair<interval(ms), distance(m)>
     *
     * 2025-12-06: 배터리 최적화 - HIGH 레벨 15초 → 30초
     */
    private fun getGpsIntervalForBattery(battery: Int): Pair<Long, Float> {
        return when {
            battery > BATTERY_HIGH -> Pair(30000L, 10f)      // 30초, 10m (최적화: 15초→30초)
            battery > BATTERY_MEDIUM -> Pair(45000L, 15f)    // 45초, 15m (최적화: 30초→45초)
            battery > BATTERY_LOW -> Pair(75000L, 20f)       // 75초, 20m (최적화: 60초→75초)
            else -> Pair(120000L, 30f)                       // 120초, 30m (유지)
        }
    }

    /**
     * 속도 기반 GPS 주기 조정
     * @param baseInterval 기본 주기 (ms)
     * @param speed 현재 속도 (m/s)
     * @return 조정된 주기 (ms)
     */
    private fun adjustGpsIntervalBySpeed(baseInterval: Long, speed: Float): Long {
        return when {
            speed < 0.5f -> baseInterval * 2               // 정지: 2배 느리게
            speed < 1.0f -> baseInterval                   // 느린 이동: 유지
            else -> (baseInterval * 0.7).toLong()          // 빠른 이동: 30% 빠르게
        }
    }

    /**
     * GNSS 위성 상태 모니터링 시작
     */
    private fun startGnssStatusMonitoring() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            gnssStatusCallback = object : GnssStatus.Callback() {
                override fun onSatelliteStatusChanged(status: GnssStatus) {
                    val total = status.satelliteCount
                    val usedInFix = (0 until total).count { status.usedInFix(it) }

                    satelliteCount = usedInFix
                    totalSatellites = total

                    callback.onGnssStatusChanged(usedInFix, total)
                    Log.d(TAG, "GPS Satellites: $usedInFix/$total used in fix")
                }

                override fun onStarted() {
                    Log.d(TAG, "GNSS status monitoring started")
                }

                override fun onStopped() {
                    Log.d(TAG, "GNSS status monitoring stopped")
                }
            }

            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                try {
                    locationManager.registerGnssStatusCallback(
                        gnssStatusCallback!!,
                        Handler(Looper.getMainLooper())
                    )
                    Log.d(TAG, "GNSS status callback registered")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to register GNSS status callback", e)
                }
            }
        } else {
            Log.w(TAG, "GNSS status monitoring requires Android N or higher")
        }
    }

    /**
     * GNSS 위성 상태 모니터링 중지
     */
    private fun stopGnssStatusMonitoring() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            gnssStatusCallback?.let {
                try {
                    locationManager.unregisterGnssStatusCallback(it)
                    gnssStatusCallback = null
                    satelliteCount = 0
                    totalSatellites = 0
                    Log.d(TAG, "GNSS status callback unregistered")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to unregister GNSS status callback", e)
                }
            }
        }
    }

    /**
     * 마지막 위치 반환
     */
    fun getLastLocation(): Location? = lastLocation

    /**
     * 마지막 위치 타임스탬프 반환
     */
    fun getLastLocationTimestamp(): Long = lastLocationTimestamp

    /**
     * 현재 GPS 간격 반환
     */
    fun getCurrentGpsInterval(): Long = currentGpsInterval

    /**
     * 현재 GPS 거리 반환
     */
    fun getCurrentGpsDistance(): Float = currentGpsDistance

    /**
     * 위성 정보 반환
     */
    fun getSatelliteInfo(): Pair<Int, Int> = Pair(satelliteCount, totalSatellites)

    /**
     * 모니터링 중인지 여부 반환
     */
    fun isMonitoringActive(): Boolean = isMonitoring

    /**
     * GPS 제공자 상태 확인
     */
    fun checkGpsProviderStatus(): Boolean {
        return try {
            val hasGPS = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            Log.d(TAG, "GPS Provider enabled: $hasGPS")
            callback.onProviderStatusChanged(hasGPS)
            hasGPS
        } catch (e: Exception) {
            Log.e(TAG, "Error checking GPS provider status", e)
            false
        }
    }

    // ==================== LocationListener 구현 ====================

    override fun onLocationChanged(location: Location) {
        Log.d(TAG, "Location updated: ${location.latitude}, ${location.longitude}, accuracy: ${location.accuracy}m, provider: ${location.provider}")

        val timestamp = System.currentTimeMillis()
        lastLocation = location
        lastLocationTimestamp = timestamp

        callback.onLocationUpdated(location)
    }

    override fun onProviderEnabled(provider: String) {
        Log.d(TAG, "Provider enabled: $provider")
        if (provider == LocationManager.GPS_PROVIDER) {
            callback.onProviderStatusChanged(true)
        }
    }

    override fun onProviderDisabled(provider: String) {
        Log.d(TAG, "Provider disabled: $provider")
        if (provider == LocationManager.GPS_PROVIDER) {
            callback.onProviderStatusChanged(false)
        }
    }

    @Deprecated("Deprecated in API level 29")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
        // API 29 이상에서는 사용하지 않음
    }
}
