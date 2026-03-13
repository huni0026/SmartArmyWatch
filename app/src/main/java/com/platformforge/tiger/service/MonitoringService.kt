package com.platformforge.tiger.service

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.os.ParcelUuid
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.provider.Settings
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.RingtoneManager
import android.os.BatteryManager
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.platformforge.tiger.MyApplication
import com.platformforge.tiger.R
import com.platformforge.tiger.data.model.beacon.BeaconData
// import com.platformforge.tiger.data.model.monitoring.ChargingStatusData // 더 이상 사용하지 않음
import com.platformforge.tiger.data.model.monitoring.GpsStatus
import com.platformforge.tiger.data.model.monitoring.SensorStatus
import com.platformforge.tiger.data.model.monitoring.MonitoringData
import com.platformforge.tiger.data.model.monitoring.MonitoringState
import com.platformforge.tiger.manager.MqttManager
import com.platformforge.tiger.manager.BeaconManager
import com.platformforge.tiger.datastore.MonitoringDataStore
import com.platformforge.tiger.presentation.MainActivity
import com.platformforge.tiger.utils.LogTags
import com.platformforge.tiger.utils.MqttConstants
import com.platformforge.tiger.dto.DeviceCommand
import com.google.gson.JsonObject
import com.platformforge.tiger.data.model.push.*
import com.platformforge.tiger.receiver.BeaconScanReceiver
import com.platformforge.tiger.service.monitoring.BatteryMonitor
import com.platformforge.tiger.service.monitoring.HeartRateMonitor
import com.platformforge.tiger.service.monitoring.LocationMonitor
import com.platformforge.tiger.service.monitoring.BeaconAdvertiseMonitor
import com.platformforge.tiger.service.monitoring.BeaconScanMonitor
import com.platformforge.tiger.service.monitoring.NotificationMonitor
import com.platformforge.tiger.service.monitoring.ConfigMonitor
import com.platformforge.tiger.service.monitoring.MqttMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MonitoringService : Service() {

    companion object {
        private const val TAG = LogTags.MONITORING_SERVICE
        private const val NOTIFICATION_ID = 2
        private const val LOCATION_UPDATE_INTERVAL = 15000L // 15초 (배터리 절약)
        private const val LOCATION_MIN_DISTANCE = 10f // 10미터 (배터리 절약)

        // 배터리 레벨 임계값
        private const val BATTERY_HIGH = 50
        private const val BATTERY_MEDIUM = 30
        private const val BATTERY_LOW = 15

        // BLE 스캔 설정
        private const val BEACON_SCAN_DURATION_MS = 5000L      // [deprecated] 간헐적 스캔용 (사용 안 함)
        private const val BEACON_SCAN_PAUSE_MS = 25000L        // [deprecated] 간헐적 스캔용 (사용 안 함)
        private const val BEACON_CONTINUOUS_MODE_DURATION = 60000L  // 비콘 감지 시 60초간 연속 스캔
        private const val BEACON_CONTINUOUS_SCAN_INTERVAL_MS = 5000L  // 연속 스캔 상태 체크 주기 (5초)
        // BEACON_TIMEOUT_MS = [제거됨] 연속 스캔이므로 타임아웃 불필요

        // 심박수 측정: 연속 모니터링 (간헐적 측정 제거됨)

        const val ACTION_START_MONITORING = "action_start_monitoring"
        const val ACTION_STOP_MONITORING = "action_stop_monitoring"
        const val ACTION_TRANSMIT_NOW = "action_transmit_now"
        const val ACTION_BEACON_SCAN_CHECK = "action_beacon_scan_check"
    }

    private val binder = LocalBinder()
    private lateinit var locationManager: LocationManager
    private lateinit var sensorManager: SensorManager

    private val _state = MutableStateFlow(MonitoringState())
    val state: StateFlow<MonitoringState> = _state.asStateFlow()

    private var sensorsStoppedForCharging: Boolean = false

    // Monitors
    private lateinit var batteryMonitor: BatteryMonitor
    private lateinit var heartRateMonitor: HeartRateMonitor
    private lateinit var locationMonitor: LocationMonitor
    private lateinit var beaconAdvertiseMonitor: BeaconAdvertiseMonitor
    private lateinit var beaconScanMonitor: BeaconScanMonitor
    private lateinit var notificationMonitor: NotificationMonitor
    private lateinit var configMonitor: ConfigMonitor
    private lateinit var mqttMonitor: MqttMonitor
    private var isGpsPausedByBeacon: Boolean = false

    // 비콘 스캔 상태 (서비스 레벨 관리)
    private var isBeaconContinuousMode: Boolean = false
    private var beaconContinuousModeEndTime: Long = 0

    // 포그라운드 서비스 상태 관리
    private var isForegroundServiceRunning: Boolean = false

    // 심박수 간헐적 측정 관련 변수 제거됨 (연속 모니터링으로 전환)

    // BLE 모드 상태
    private enum class BleMode {
        CONTINUOUS_SCANNING,    // 계속 수신 중 (기본 모드)
        TEMPORARY_ADVERTISING   // 임시 송신 중 (서버 트리거)
    }
    private var currentBleMode: BleMode = BleMode.CONTINUOUS_SCANNING

    // 비콘 마스터 주기적 새로고침 관련
    private var beaconRefreshRunnable: Runnable? = null
    private val beaconRefreshHandler = Handler(Looper.getMainLooper())
    private val BEACON_REFRESH_INTERVAL_MS = 30000L  // 30초마다 비콘 정보 체크

    // MQTT 전송 관련
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gson = Gson()
    private var mqttTransmissionJob: Job? = null
    private var transmissionInterval: Int = 30 // 기본 30초

    private var isUiUuidNameModeEnabled: Boolean = false

    inner class LocalBinder : Binder() {
        fun getService(): MonitoringService = this@MonitoringService
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service onCreate")

        initializeManagers()
        initializeBatteryMonitor()
        initializeHeartRateMonitor()
        initializeLocationMonitor()
        initializeBeaconAdvertiseMonitor()
        initializeBeaconScanMonitor()
        initializeNotificationMonitor()
        initializeConfigMonitor()
        initializeMqttMonitor()
        loadTransmissionInterval()
        mqttMonitor.initialize()

        // BeaconManager 초기화 확인 및 상태 로그
        if (!BeaconManager.isInitialized()) {
            BeaconManager.init(this)
            Log.d(TAG, "BeaconManager initialized in MonitoringService")
        }

        val beaconCount = BeaconManager.getRegisteredBeacons().size
        if (beaconCount == 0) {
            Log.w(TAG, "⚠️ No registered beacons found. Beacon detection will not work until beacons are loaded.")
        } else {
            Log.d(TAG, "✅ $beaconCount registered beacons available for detection")
        }
    }


    private fun initializeBatteryMonitor() {
        batteryMonitor = BatteryMonitor(this, object : BatteryMonitor.BatteryMonitorCallback {
            override fun onBatteryChanged(level: Int, isCharging: Boolean, chargingType: String?) {
                _state.update {
                    it.copy(
                        isCharging = isCharging,
                        chargingType = chargingType,
                        batteryLevel = level
                    )
                }

                // HeartRateMonitor에 배터리 레벨 전달
                heartRateMonitor.updateBatteryLevel(level)

                notificationMonitor.updateForegroundNotification(buildNotificationData())
            }

            override fun onChargingStarted(chargingType: String?) {
                stopSensorsForCharging()
            }

            override fun onChargingStopped() {
                resumeSensorsAfterCharging()
            }

            override fun onBatteryLevelThresholdChanged(oldLevel: String, newLevel: String, percentage: Int) {
                locationMonitor.updateGpsIntervalByBattery(percentage)
            }
        })
    }

    private fun initializeHeartRateMonitor() {
        heartRateMonitor = HeartRateMonitor(this, object : HeartRateMonitor.HeartRateMonitorCallback {
            override fun onHeartRateChanged(heartRate: Int, isValid: Boolean) {
                _state.update {
                    it.copy(
                        heartRateStatus = if (heartRate > 0) SensorStatus.CONNECTED else SensorStatus.DISCONNECTED,
                        lastHeartRateUpdate = System.currentTimeMillis()
                    )
                }
                updateMonitoringData()
                notificationMonitor.updateForegroundNotification(buildNotificationData())
            }

            override fun onAccuracyChanged(accuracy: Int) {
                Log.d(TAG, "Heart rate sensor accuracy changed: $accuracy")
            }

            override fun onHeartRateError(error: String) {
                _state.update {
                    it.copy(
                        heartRateStatus = SensorStatus.ERROR,
                        error = error
                    )
                }
            }
        })

        // 센서가 없을 경우 상태 업데이트
        if (!heartRateMonitor.isSensorAvailable()) {
            _state.update { it.copy(heartRateStatus = SensorStatus.UNAVAILABLE) }
        }
    }

    private fun initializeLocationMonitor() {
        locationMonitor = LocationMonitor(this, object : LocationMonitor.LocationMonitorCallback {
            override fun onLocationUpdated(location: Location) {
                _state.update {
                    it.copy(
                        gpsStatus = com.platformforge.tiger.data.model.monitoring.GpsStatus.FIXED,
                        lastGpsUpdate = System.currentTimeMillis()
                    )
                }
                updateMonitoringData()
                notificationMonitor.updateForegroundNotification(buildNotificationData())
            }

            override fun onGnssStatusChanged(usedSatellites: Int, totalSatellites: Int) {
                Log.d(TAG, "GNSS Status - Used: $usedSatellites, Total: $totalSatellites")
            }

            override fun onLocationError(error: String) {
                _state.update {
                    it.copy(
                        gpsStatus = com.platformforge.tiger.data.model.monitoring.GpsStatus.ERROR,
                        error = error
                    )
                }
            }

            override fun onProviderStatusChanged(enabled: Boolean) {
                _state.update {
                    it.copy(
                        gpsStatus = if (enabled) {
                            com.platformforge.tiger.data.model.monitoring.GpsStatus.SEARCHING
                        } else {
                            com.platformforge.tiger.data.model.monitoring.GpsStatus.DISABLED
                        }
                    )
                }
            }
        })
    }

    private fun initializeBeaconAdvertiseMonitor() {
        beaconAdvertiseMonitor = BeaconAdvertiseMonitor(this, object : BeaconAdvertiseMonitor.BeaconAdvertiseMonitorCallback {
            override fun onAdvertisingStarted() {
                currentBleMode = BleMode.TEMPORARY_ADVERTISING
                Log.d(TAG, "BLE advertising started")
            }

            override fun onAdvertisingStopped() {
                currentBleMode = BleMode.CONTINUOUS_SCANNING
                Log.d(TAG, "BLE advertising stopped")
            }

            override fun onAdvertisingError(error: String) {
                Log.e(TAG, "BLE advertising error: $error")
            }

            override fun getTraineeInfo(): Triple<Int, Int, String>? {
                val authState = com.platformforge.tiger.manager.AuthManager.authState.value
                return if (authState.isLoggedIn && authState.watchId != null) {
                    Triple(authState.eduRgmn, authState.eduCmpn, authState.watchId!!)
                } else {
                    null
                }
            }
        })
    }

    private fun initializeBeaconScanMonitor() {
        beaconScanMonitor = BeaconScanMonitor(this, object : BeaconScanMonitor.BeaconScanMonitorCallback {
            override fun onBeaconDetected(beacon: BeaconData) {
                Log.d(TAG, "✅ Registered beacon detected via monitor: ${beacon.deviceAddress}, RSSI=${beacon.rssi}dBm")

                val timestamp = System.currentTimeMillis()

                // 비콘 연속 모드 진입 또는 연장
                if (!isBeaconContinuousMode) {
                    isBeaconContinuousMode = true
                    beaconContinuousModeEndTime = timestamp + BEACON_CONTINUOUS_MODE_DURATION
                    Log.d(TAG, "🔵 Beacon detected: switching to continuous scan mode for ${BEACON_CONTINUOUS_MODE_DURATION/1000}s")
                } else {
                    // 이미 연속 모드인 경우 타임아웃 연장
                    beaconContinuousModeEndTime = timestamp + BEACON_CONTINUOUS_MODE_DURATION
                    Log.d(TAG, "🔵 Beacon re-detected: extending continuous mode (+${BEACON_CONTINUOUS_MODE_DURATION/1000}s)")
                }

                // GPS 일시 정지 (비콘 위치가 우선)
                if (!isGpsPausedByBeacon) {
                    locationMonitor.stop()
                    isGpsPausedByBeacon = true
                    Log.d(TAG, "⏸️ GPS paused - using beacon location instead")
                }

                notificationMonitor.updateForegroundNotification(buildNotificationData())
            }

            override fun onAllBeaconsLost() {
                Log.d(TAG, "📍 All beacons lost - clearing beacon and resuming GPS")

                // GPS 재개
                if (isGpsPausedByBeacon) {
                    locationMonitor.start()
                    isGpsPausedByBeacon = false
                    Log.d(TAG, "▶️ GPS resumed - beacon signal lost")
                }

                notificationMonitor.updateForegroundNotification(buildNotificationData())
            }

            override fun onScanError(error: String) {
                Log.e(TAG, "Beacon scan error: $error")
                _state.update {
                    it.copy(error = "Beacon scan error: $error")
                }
            }
        })
    }

    private fun initializeNotificationMonitor() {
        notificationMonitor = NotificationMonitor(this)
    }

    private fun initializeConfigMonitor() {
        configMonitor = ConfigMonitor(object : ConfigMonitor.ConfigMonitorCallback {
            override fun onStartAdvertising(durationSeconds: Int) {
                Log.d(TAG, "ConfigMonitor requested advertising for ${durationSeconds}s")
                beaconAdvertiseMonitor.startTemporaryAdvertising(durationSeconds)
                notificationMonitor.updateForegroundNotification(buildNotificationData())
            }

            override fun onStopAdvertising() {
                Log.d(TAG, "ConfigMonitor requested stop advertising")
                beaconAdvertiseMonitor.stopAdvertising()
                notificationMonitor.updateForegroundNotification(buildNotificationData())
            }

            override fun onUpdateBeaconScanMode(mode: String) {
                Log.d(TAG, "ConfigMonitor requested beacon scan mode: $mode")
                beaconScanMonitor?.updateScanMode(mode)
            }

            override fun onUpdateBeaconReportDelay(delayMs: Long) {
                Log.d(TAG, "ConfigMonitor requested beacon report delay: ${delayMs}ms")
                beaconScanMonitor?.updateReportDelay(delayMs)
            }

            override fun onUpdateBeaconCheckIntervals(idleMs: Long?, activeMs: Long?) {
                Log.d(TAG, "ConfigMonitor requested beacon check intervals: idle=${idleMs}ms, active=${activeMs}ms")
                BeaconScanReceiver.updateIntervals(idleMs, activeMs)
            }
        })
    }

    private fun initializeMqttMonitor() {
        mqttMonitor = MqttMonitor(this, serviceScope, object : MqttMonitor.MqttMonitorCallback {
            override fun onMqttConnected() {
                Log.d(TAG, "MQTT connected via MqttMonitor")
            }

            override fun onMqttDisconnected() {
                Log.d(TAG, "MQTT disconnected via MqttMonitor")
            }

            override fun onMessageReceived(topic: String, message: String) {
                handleMqttMessage(topic, message)
            }

            override fun onMqttError(error: String) {
                Log.e(TAG, "MQTT error: $error")
                _state.update {
                    it.copy(error = "MQTT error: $error")
                }
            }

            override fun getAuthInfo(): MqttMonitor.AuthInfo? {
                val authState = com.platformforge.tiger.manager.AuthManager.authState.value
                return if (authState.isLoggedIn && authState.watchId != null) {
                    MqttMonitor.AuthInfo(
                        isLoggedIn = authState.isLoggedIn,
                        watchId = authState.watchId,
                        eduRgmn = authState.eduRgmn,
                        battalion = authState.battalion,
                        eduCmpn = authState.eduCmpn,
                        eduPltn = authState.eduPltn,
                        eduSqud = authState.eduSqud
                    )
                } else {
                    null
                }
            }
        })
    }

    /**
     * 현재 서비스 상태로부터 포그라운드 알림 데이터 생성
     */
    private fun buildNotificationData(): NotificationMonitor.ForegroundNotificationData {
        val authState = com.platformforge.tiger.manager.AuthManager.authState.value
        val watchId = authState.watchId

        // 위치 정보 (비콘 우선 > GPS > 수신 중)
        val locationText = when {
            beaconScanMonitor.getLastBeacon() != null -> "비콘: ${beaconScanMonitor.getLastBeacon()!!.deviceAddress}"
            locationMonitor.getLastLocation() != null -> {
                val location = locationMonitor.getLastLocation()!!
                val lat = String.format("%.6f", location.latitude)
                val lon = String.format("%.6f", location.longitude)
                "GPS: $lat, $lon"
            }
            else -> null
        }

        // 심박수
        val heartRate = heartRateMonitor.getRawHeartRate()

        // CONFIG 상태 정보
        val configStatus = when {
            currentBleMode == BleMode.TEMPORARY_ADVERTISING -> {
                val remainingSeconds = beaconAdvertiseMonitor.getRemainingAdvertiseSeconds()
                "[ADVERTISING] ${remainingSeconds}초"
            }
            else -> configMonitor.getRunningTestStatus()
        }

        return NotificationMonitor.ForegroundNotificationData(
            watchId = watchId,
            location = locationText,
            heartRate = heartRate,
            configStatus = configStatus
        )
    }

    private fun loadTransmissionInterval() {
        serviceScope.launch {
            // DataStore에서 설정된 값을 불러오되, 기본값은 상수 사용
            val storedInterval = MonitoringDataStore.intervalFlow(applicationContext).first()
            transmissionInterval = if (storedInterval > 0) {
                storedInterval
            } else {
                MqttConstants.DEFAULT_TRANSMISSION_INTERVAL_SECONDS
            }
            Log.d(TAG, "Loaded transmission interval: $transmissionInterval seconds")
        }
    }

    override fun onBind(intent: Intent): IBinder {
        return binder
    }

    private fun hasHealthForegroundPermission(): Boolean {
        val arGranted =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED
            } else true

        Log.d(TAG, "hasHealthForegroundPermission: ${arGranted}")

        return arGranted
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand: ${intent?.action}")

        // 포그라운드 서비스가 아직 시작되지 않은 경우에만 startForeground() 호출
        if (!isForegroundServiceRunning) {

            if (hasHealthForegroundPermission())
            {

                try {
                    startForeground(NOTIFICATION_ID, notificationMonitor.createForegroundNotification(buildNotificationData()))
                    isForegroundServiceRunning = true
                    Log.d(TAG, "✅ Foreground service started with notification")
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Failed to start foreground service")
                    Log.e(TAG, "Message: ${e.message}")

                }

            }


        } else {
            Log.d(TAG, "⏭️ Foreground service already running, skipping startForeground()")
        }

        when (intent?.action) {
            ACTION_START_MONITORING -> startMonitoring()
            ACTION_STOP_MONITORING -> stopMonitoring()
            ACTION_TRANSMIT_NOW -> {
                // AlarmManager로부터 트리거된 즉시 MQTT 전송
                Log.d(TAG, "ACTION_TRANSMIT_NOW received - transmitting data immediately")
                serviceScope.launch {
                    transmitMonitoringDataOnDemand()
                }
            }
            ACTION_BEACON_SCAN_CHECK -> {
                // AlarmManager로부터 트리거된 비콘 스캔 체크
                Log.d(TAG, "ACTION_BEACON_SCAN_CHECK received - checking beacon scan status")
                beaconScanMonitor?.cleanupStaleBeacons()

                // 비콘 감지 상태에 따라 적응형 주기로 다음 알람 예약
                val isBeaconActive = (beaconScanMonitor?.getDetectedBeaconCount() ?: 0) > 0
                BeaconScanReceiver.scheduleNextCheck(this, isBeaconActive)
            }
            else -> {
                // 액션이 없을 때도 기본적으로 모니터링 시작
                Log.d(TAG, "No action specified, starting monitoring by default")
                startMonitoring()
            }
        }

        return START_STICKY
    }


    private fun initializeManagers() {
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager

        // GPS 제공자 확인
        checkGpsProviderStatus()
    }

    private fun checkGpsProviderStatus() {
        try {
            val hasGPS = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            Log.d(TAG, "GPS Provider enabled: $hasGPS")

            if (!hasGPS) {
                _state.update {
                    it.copy(
                        gpsStatus = GpsStatus.DISABLED,
                        error = "GPS가 비활성화되어 있습니다. 시계 설정에서 GPS를 켜주세요."
                    )
                }
            } else {
                // GPS가 활성화되어 있으면 에러 제거
                if (_state.value.gpsStatus == GpsStatus.DISABLED) {
                    _state.update {
                        it.copy(
                            gpsStatus = GpsStatus.SEARCHING,
                            error = null
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking GPS provider status", e)
            _state.update {
                it.copy(
                    gpsStatus = GpsStatus.ERROR,
                    error = "GPS 상태 확인 실패: ${e.message}"
                )
            }
        }
    }

    fun startMonitoring() {
        if (_state.value.isMonitoring) {
            Log.d(TAG, "Already monitoring")
            return
        }

        Log.d(TAG, "Starting monitoring with battery optimization")

        // 포어그라운드 서비스는 onStartCommand에서 이미 시작됨
        // 중복 호출 제거

        // GPS 모니터링 시작 (배터리 기반 주기)
        locationMonitor.start()

        // 심박수 연속 모니터링 시작
        heartRateMonitor.start()

        // BLE 연속 스캔 시작 (BALANCED 모드 - 배터리 절약)
        // 비콘 마스터가 로드되지 않았으면 API에서 무한 재시도로 로드
        serviceScope.launch {
            val beaconCount = BeaconManager.getRegisteredBeacons().size
            if (beaconCount == 0) {
                Log.w(TAG, "⚠️ Beacon masters not loaded. Starting infinite retry until success...")

                // 포그라운드 알림 업데이트 (로딩 중 상태 표시)
                val authState = com.platformforge.tiger.manager.AuthManager.authState.value
                val notification = notificationMonitor.createBeaconLoadingNotification(
                    watchId = authState.watchId,
                    isLoading = true
                )
                val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                notificationManager.notify(NOTIFICATION_ID, notification)

                try {
                    // 무한 재시도로 비콘 마스터 로드 (성공할 때까지 계속)
                    BeaconManager.loadBeaconMastersUntilSuccess()

                    val newCount = BeaconManager.getRegisteredBeacons().size
                    Log.d(TAG, "✅ Loaded $newCount beacon masters successfully!")

                    // 성공 시 알림 업데이트
                    val authState = com.platformforge.tiger.manager.AuthManager.authState.value
                    val notification = notificationMonitor.createBeaconLoadingNotification(
                        watchId = authState.watchId,
                        isLoading = false,
                        success = true,
                        count = newCount
                    )
                    val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                    notificationManager.notify(NOTIFICATION_ID, notification)
                } catch (e: Exception) {
                    // 무한 재시도 함수는 성공할 때까지 반환하지 않으므로 이 블록은 거의 실행되지 않음
                    Log.e(TAG, "❌ Unexpected error in beacon master loading", e)
                    val authState = com.platformforge.tiger.manager.AuthManager.authState.value
                    val notification = notificationMonitor.createBeaconLoadingNotification(
                        watchId = authState.watchId,
                        isLoading = false,
                        success = false
                    )
                    val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                    notificationManager.notify(NOTIFICATION_ID, notification)
                }
            } else {
                Log.d(TAG, "✅ $beaconCount beacon masters already loaded")
            }

            // 비콘 스캔 시작 (beacon masters 확인 후)
            currentBleMode = BleMode.CONTINUOUS_SCANNING
            beaconScanMonitor?.start()
            Log.d(TAG, "📱 Started continuous BLE scanning mode (LOW_POWER - battery optimized)")

            // 비콘 스캔 체크 알람 시작 (초기: 비콘 미감지 상태로 시작)
            BeaconScanReceiver.scheduleNextCheck(applicationContext, isBeaconActive = false)

            // 비콘 마스터 주기적 새로고침 시작 (비콘 정보가 없을 때 30초마다 재시도)
            startPeriodicBeaconRefresh()
        }

        // 배터리 모니터링 시작
        batteryMonitor.start()

        // MQTT 전송 시작 (30초 고정)
        startMqttTransmission()

        _state.update {
            it.copy(
                isMonitoring = true,
                error = null
            )
        }
    }

    fun stopMonitoring() {
        if (!_state.value.isMonitoring) {
            return
        }

        Log.d(TAG, "Stopping monitoring")

        // 위치 및 심박수 중지
        locationMonitor.stop()
        heartRateMonitor.stop()

        // BLE 모드 중지 (임시 송신 타이머 및 스캔 모두 중지)
        beaconAdvertiseMonitor.cleanup()
        beaconScanMonitor?.stop()

        // AlarmManager 기반 비콘 스캔 체크 알람 취소
        BeaconScanReceiver.cancelCheck(applicationContext)
        Log.d(TAG, "🛑 Stopped all BLE operations and canceled beacon scan alarms")

        // 비콘 마스터 주기적 새로고침 중지
        stopPeriodicBeaconRefresh()

        // 배터리 모니터링 중지
        batteryMonitor.stop()

        // MQTT 전송 중지
        stopMqttTransmission()

        _state.update {
            it.copy(
                isMonitoring = false,
                gpsStatus = GpsStatus.DISABLED,
                heartRateStatus = SensorStatus.DISCONNECTED
            )
        }

        stopForeground(true)
        isForegroundServiceRunning = false
        Log.d(TAG, "✅ Foreground service stopped and flag reset")
    }

    // 비콘 마스터 주기적 새로고침 시작
    private fun startPeriodicBeaconRefresh() {
        Log.d(TAG, "Starting periodic beacon refresh (every 30 seconds)")

        beaconRefreshRunnable = object : Runnable {
            override fun run() {
                val currentBeaconCount = BeaconManager.getRegisteredBeacons().size

                if (currentBeaconCount == 0) {
                    Log.d(TAG, "🔄 Beacon list empty. Retrying load from server...")

                    serviceScope.launch {
                        try {
                            val success = BeaconManager.loadBeaconMasters()
                            val newCount = BeaconManager.getRegisteredBeacons().size

                            if (success && newCount > 0) {
                                Log.d(TAG, "✅ Beacon masters refreshed! Found $newCount beacons")
                                val authState = com.platformforge.tiger.manager.AuthManager.authState.value
                                val notification = notificationMonitor.createBeaconLoadingNotification(
                                    watchId = authState.watchId,
                                    isLoading = false,
                                    success = true,
                                    count = newCount
                                )
                                val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                                notificationManager.notify(NOTIFICATION_ID, notification)
                            } else {
                                Log.d(TAG, "⚠️ Beacon refresh completed but list still empty. Will retry in 30s...")
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "❌ Error refreshing beacon masters", e)
                        }
                    }
                } else {
                    Log.d(TAG, "✅ Beacon list has $currentBeaconCount beacons. No refresh needed.")
                }

                // Schedule next refresh
                beaconRefreshHandler.postDelayed(this, BEACON_REFRESH_INTERVAL_MS)
            }
        }

        beaconRefreshHandler.post(beaconRefreshRunnable!!)
    }

    // 비콘 마스터 주기적 새로고침 중지
    private fun stopPeriodicBeaconRefresh() {
        Log.d(TAG, "Stopping periodic beacon refresh")
        beaconRefreshRunnable?.let { beaconRefreshHandler.removeCallbacks(it) }
        beaconRefreshRunnable = null
    }


    fun setUiUuidNameModeEnabled(enabled: Boolean): Boolean {
        isUiUuidNameModeEnabled = enabled

        Log.d(TAG, "Quuppa-BLE:isUiUuidNameModeEnabled=$isUiUuidNameModeEnabled")


        if (beaconAdvertiseMonitor.isAdvertisingActive()) {
            beaconAdvertiseMonitor.stopAdvertising()
        }

        val ok = if (enabled) {

            Log.d(TAG, "Quuppa-BLE:setUiUuidNameModeEnabled")

            // ✅ 토글 ON: 기존 광고 중지 후 UUID+이름 광고 시작
            beaconAdvertiseMonitor.startAdvertisingQuuppaDfPacket(
//                profile = BeaconAdvertiseMonitor.AdvertiseProfile.UUID_NAME_ONLY,
//                uuidForUuidNameOnly = UUID.fromString("0000b81d-0000-1000-8000-00805f9b34fb")
//                // uuidForUuidNameOnly = UUID.fromString("FF010001-0000-0000-0000-123456789012")
            )
        } else {


            // ✅ 토글 OFF: UUID+이름 광고 중지 후 기본 비콘 광고로 복귀
            beaconAdvertiseMonitor.startAdvertising(
                profile = BeaconAdvertiseMonitor.AdvertiseProfile.DEFAULT_BEACON
            )
        }

        notificationMonitor.updateForegroundNotification(buildNotificationData())
        return ok
    }

    fun isUiUuidNameModeEnabled(): Boolean = isUiUuidNameModeEnabled

    fun getCurrentAdvertiseUuidText(): String =
        beaconAdvertiseMonitor.getCurrentServiceUuidText() // 아래 4번에서 추가

    fun isAdvertisingActive(): Boolean {
        return beaconAdvertiseMonitor.isAdvertisingActive()
    }



    // GPS 일시 중지
    private fun pauseGps() {
        try {
            locationMonitor.stop()
            isGpsPausedByBeacon = true
            Log.d(TAG, "GPS paused due to beacon detection")

            // 알림 업데이트 (비콘 모드로 전환 표시)
            notificationMonitor.updateForegroundNotification(buildNotificationData())
        } catch (e: Exception) {
            Log.e(TAG, "Error pausing GPS", e)
        }
    }

    // GPS 재개
    private fun resumeGps() {
        isGpsPausedByBeacon = false
        locationMonitor.start()
        Log.d(TAG, "GPS resumed")

        // 알림 업데이트 (GPS 모드로 복귀 표시)
        notificationMonitor.updateForegroundNotification(buildNotificationData())
    }

    private fun updateMonitoringData() {
        val location = locationMonitor.getLastLocation()
        if (location != null) {
            // HeartRateMonitor가 이미 fallback 로직 처리 (0일 때 2회까지 유효값 사용)
            val heartRateToTransmit = heartRateMonitor.getCurrentHeartRate()

            val data = MonitoringData(
                latitude = location.latitude,
                longitude = location.longitude,
                accuracy = location.accuracy,
                altitude = if (location.hasAltitude()) location.altitude else null,
                speed = if (location.hasSpeed()) location.speed else null,
                bearing = if (location.hasBearing()) location.bearing else null,
                satelliteCount = 0, // GNSS 위성 추적 제거 (배터리 절약)
                heartRate = heartRateToTransmit,
                heartRateAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
                timestamp = System.currentTimeMillis()
            )

            // StateFlow로만 상태 공유 (DataStore 저장 제거)
            _state.update { it.copy(currentData = data) }

            Log.d(TAG, "Updated vital signs data: HR=${data.heartRate}, Lat=${data.latitude}, Lon=${data.longitude}")
        }
    }


    // 충전 중 GPS와 심박수 센서만 중지 (비콘 스캔은 유지)
    private fun stopSensorsForCharging() {
        if (sensorsStoppedForCharging) return

        Log.d(TAG, "Stopping GPS and heart rate for charging (beacon scan continues)")
        locationMonitor.stop()
        heartRateMonitor.stop()

        // BLE 광고만 중지 (스캔은 유지)
        beaconAdvertiseMonitor.stopTemporaryAdvertising()
        // stopBeaconScanning() - 제거: 충전 중에도 비콘 스캔 유지

        sensorsStoppedForCharging = true
    }

    // 충전 종료 후 GPS와 심박수만 재개 (비콘 스캔은 이미 실행 중)
    private fun resumeSensorsAfterCharging() {
        if (!sensorsStoppedForCharging) return

        Log.d(TAG, "Resuming GPS and heart rate after charging (beacon scan was running)")
        locationMonitor.start()
        heartRateMonitor.start()

        // BLE 광고 재개 처리 (스캔은 이미 실행 중이므로 광고만 확인)
        if (currentBleMode == BleMode.TEMPORARY_ADVERTISING) {
            val remainingSeconds = beaconAdvertiseMonitor.getRemainingAdvertiseSeconds()
            if (remainingSeconds > 0) {
                beaconAdvertiseMonitor.startTemporaryAdvertising(remainingSeconds.toInt())
            }
        }
        // else 블록 제거: 비콘 스캔은 이미 실행 중

        sensorsStoppedForCharging = false
    }

    // MQTT 전송 관련 함수들
    /**
     * AlarmManager 기반 MQTT 전송 시작
     *
     * 코루틴 delay() 대신 AlarmManager.setExactAndAllowWhileIdle()를 사용하여
     * Doze 모드에서도 정확한 주기로 MQTT 전송을 보장합니다.
     */
    private fun startMqttTransmission() {
        Log.d(TAG, "Starting AlarmManager-based MQTT transmission (interval: ${transmissionInterval}s)")

        // MqttTransmissionReceiver를 통한 AlarmManager 예약
        com.platformforge.tiger.receiver.MqttTransmissionReceiver.scheduleNextTransmission(
            context = this,
            intervalSeconds = transmissionInterval
        )
    }

    /**
     * AlarmManager 또는 즉시 트리거로부터 호출되는 MQTT 전송 함수
     *
     * BroadcastReceiver에서 호출 가능하도록 public으로 선언합니다.
     */
    suspend fun transmitMonitoringDataOnDemand() {
        try {
            val watchId = com.platformforge.tiger.manager.AuthManager.authState.value.watchId
            if (watchId == null) {
                Log.w(TAG, "watchId is null, skipping MQTT transmission")
                return
            }

            val battery = batteryMonitor.getCurrentBattery()

            // 충전 여부와 관계없이 동일한 포맷으로 전송
            // HeartRateMonitor가 fallback 로직 처리 (0이면 최근 2회까지는 마지막 유효 값 사용)
            val heartRate = heartRateMonitor.getCurrentHeartRate()

            // 심박수가 0일 때 전송 카운트 증가 (HeartRateMonitor 내부 처리)
            if (heartRateMonitor.getRawHeartRate() == 0) {
                heartRateMonitor.incrementZeroTransmitCount()
            }

            val beacon = beaconScanMonitor.getLastBeacon()
            val location = locationMonitor.getLastLocation()

            // GPS가 없을 때는 0.0으로 설정하여 전송 (스킵하지 않음)
            val data = if (location != null) {
                MonitoringData(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracy = location.accuracy,
                    altitude = if (location.hasAltitude()) location.altitude else null,
                    speed = if (location.hasSpeed()) location.speed else null,
                    bearing = if (location.hasBearing()) location.bearing else null,
                    satelliteCount = 0, // GNSS 위성 추적 제거 (배터리 절약)
                    heartRate = heartRate,
                    heartRateAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
                    timestamp = System.currentTimeMillis()
                )
            } else {
                // GPS 정보가 없을 때: 위치는 0.0으로 전송
                Log.w(TAG, "No GPS location available - sending with 0.0 coordinates")
                MonitoringData(
                    latitude = 0.0,
                    longitude = 0.0,
                    accuracy = 0f,
                    altitude = null,
                    speed = null,
                    bearing = null,
                    satelliteCount = 0,
                    heartRate = heartRate,
                    heartRateAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
                    timestamp = System.currentTimeMillis()
                )
            }

            val transmissionData = data.toTransmissionData(
                watchId = watchId,
                battery = battery,
                isCharging = batteryMonitor.isCurrentlyCharging(),
                bodyOff = !heartRateMonitor.isOnBody(),
                beaconMacAddress = beacon?.deviceAddress,
                beaconRssi = beacon?.rssi,
                beaconDistance = beacon?.distance,
                beaconTxPower = beacon?.txPower,
                beaconTimestamp = beacon?.lastSeen,
                heartRateTimestamp = heartRateMonitor.getLastUpdateTimestamp()
            )

            mqttMonitor.transmitData(transmissionData)
            Log.d(TAG, "✅ MQTT data transmitted successfully")

        } catch (e: Exception) {
            Log.e(TAG, "❌ Error transmitting MQTT data", e)
        }
    }

    private fun stopMqttTransmission() {
        Log.d(TAG, "Stopping AlarmManager-based MQTT transmission")

        // AlarmManager 예약 취소
        com.platformforge.tiger.receiver.MqttTransmissionReceiver.cancelTransmission(this)

        // 기존 코루틴 Job도 취소 (혹시 남아있을 경우 대비)
        if (mqttTransmissionJob?.isActive == true) {
            mqttTransmissionJob?.cancel()
            mqttTransmissionJob = null
        }
    }


    private fun handleMqttMessage(topic: String, message: String) {
        try {
            Log.d(TAG, "MQTT message received on topic [$topic]: $message")

            // JSON 파싱 시도
            val payload = try {
                gson.fromJson(message, JsonObject::class.java)
            } catch (e: JsonSyntaxException) {
                Log.w(TAG, "Non-JSON message received on topic [$topic]: $message", e)
                // JSON이 아닌 메시지는 기본 알림으로 처리
                notificationMonitor.showGenericNotification(topic, message)
                return
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse MQTT message: $message", e)
                return
            }

            if (payload == null) {
                Log.w(TAG, "Null payload received from topic [$topic]")
                return
            }

            // messageType이 CONFIG인 경우에만 특수 처리, 나머지는 모두 동일하게 처리
            val messageType = payload.get("messageType")?.asString ?: payload.get("type")?.asString

            if (messageType == "CONFIG") {
                Log.d(TAG, "CONFIG message - processing configuration only")
                configMonitor.processConfigMessage(payload)
                return
            }

            // CONFIG가 아닌 모든 메시지는 동일하게 처리
            // 1. 다이얼로그 표시 (앱이 포그라운드일 때)
            notificationMonitor.showMessageDialog(payload)

            // 2. 푸시 알림 생성 (알림 소리 포함, 포그라운드/백그라운드 상관없이)
            notificationMonitor.showUnifiedPushNotification(payload)

        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error handling MQTT message: $message", e)
        }
    }


    /**
     * 메시지 페이로드에서 제목, 내용, 발신자 정보 추출
     * 모든 메시지 타입에 대해 공통으로 사용
     */



    // ==================== 서비스 수명 주기 ====================

    override fun onDestroy() {
        stopMonitoring()

        // ConfigMonitor 정리
        configMonitor.cleanup()

        // MqttMonitor 연결 해제
        mqttMonitor.disconnect()

        // NotificationMonitor 정리
        notificationMonitor.cleanup()

        serviceScope.cancel()
        super.onDestroy()
        Log.d(TAG, "Service destroyed")
    }
}