package com.platformforge.tiger.service.monitoring

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.app.ActivityCompat
import com.platformforge.tiger.data.model.beacon.BeaconData
import com.platformforge.tiger.manager.BeaconManager
import com.platformforge.tiger.utils.LogTags

/**
 * BLE 비콘 스캔 모니터
 *
 * 등록된 비콘을 연속 스캔하고, 최고 RSSI 비콘 선택
 */
class BeaconScanMonitor(
    private val context: Context,
    private val callback: BeaconScanMonitorCallback
) {
    companion object {
        private const val TAG = LogTags.MONITORING_SERVICE

        // BLE 스캔 재시도 관련
        private const val BLE_MAX_RETRY = 5
        private const val BLE_RETRY_BASE_DELAY_MS = 5000L // 5초

        // 비콘 타임아웃 (90초)
        private const val BEACON_TIMEOUT_MS = 90000L

        // 스캔 설정 기본값 (MQTT CONFIG로 변경 가능)
        private const val DEFAULT_SCAN_MODE = ScanSettings.SCAN_MODE_LOW_POWER
        private const val DEFAULT_REPORT_DELAY_MS = 500L
    }

    /**
     * 비콘 스캔 모니터 콜백 인터페이스
     */
    interface BeaconScanMonitorCallback {
        /**
         * 등록된 비콘 감지 시 호출
         * @param beacon 비콘 데이터
         */
        fun onBeaconDetected(beacon: BeaconData)

        /**
         * 모든 비콘 손실 시 호출
         */
        fun onAllBeaconsLost()

        /**
         * 스캔 에러 발생 시 호출
         * @param error 에러 메시지
         */
        fun onScanError(error: String)
    }

    // Bluetooth 관련
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var bluetoothLeScanner: BluetoothLeScanner? = null
    private var isBeaconScanActive: Boolean = false

    // 등록된 비콘 추적 (MAC 주소 -> BeaconData)
    private val detectedRegisteredBeacons = mutableMapOf<String, BeaconData>()
    private var lastBeacon: BeaconData? = null
    private var lastBeaconTimestamp: Long = 0  // 마지막 비콘 감지 타임스탬프
    private var lastBeaconCallbackTime: Long = 0

    // BLE 스캔 재시도 관련
    private var bleRetryCount: Int = 0
    private val bleRetryHandler = Handler(Looper.getMainLooper())
    private var isBeaconRetryPending: Boolean = false

    // 동적 스캔 설정 (MQTT CONFIG로 변경 가능)
    private var currentScanMode: Int = DEFAULT_SCAN_MODE
    private var currentReportDelayMs: Long = DEFAULT_REPORT_DELAY_MS

    // Bluetooth 상태 리시버
    private val bluetoothStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    when (state) {
                        BluetoothAdapter.STATE_ON -> {
                            Log.d(TAG, "🔵 Bluetooth turned ON - restarting beacon scanning")
                            Handler(Looper.getMainLooper()).postDelayed({
                                if (isBeaconScanActive) {
                                    startScanning()
                                }
                            }, 1000L)
                        }
                        BluetoothAdapter.STATE_OFF -> {
                            Log.d(TAG, "🔵 Bluetooth turned OFF - stopping beacon scanning")
                            stopScanning()
                            isBeaconScanActive = false
                        }
                    }
                }
            }
        }
    }

    init {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter
        bluetoothLeScanner = bluetoothAdapter?.bluetoothLeScanner

        Log.d(TAG, "Bluetooth initialized: ${bluetoothAdapter?.isEnabled}")
    }

    /**
     * 스캔 시작
     */
    fun start(): Boolean {
        if (isBeaconScanActive) {
            Log.w(TAG, "BeaconScanMonitor already started")
            return true
        }

        // Bluetooth 상태 리시버 등록
        val bluetoothFilter = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
        context.registerReceiver(bluetoothStateReceiver, bluetoothFilter)
        Log.d(TAG, "Bluetooth state receiver registered")

        // 스캔 시작
        if (startScanning()) {
            isBeaconScanActive = true
            Log.d(TAG, "✅ BeaconScanMonitor started")
            return true
        } else {
            return false
        }
    }

    /**
     * 스캔 중지
     */
    fun stop() {
        if (!isBeaconScanActive) {
            Log.w(TAG, "BeaconScanMonitor already stopped")
            return
        }

        try {
            context.unregisterReceiver(bluetoothStateReceiver)
            Log.d(TAG, "Bluetooth state receiver unregistered")
        } catch (e: Exception) {
            Log.e(TAG, "Error unregistering Bluetooth state receiver", e)
        }

        stopScanning()
        detectedRegisteredBeacons.clear()
        lastBeacon = null
        isBeaconScanActive = false

        // 재시도 핸들러 정리
        bleRetryHandler.removeCallbacksAndMessages(null)
        bleRetryCount = 0

        Log.d(TAG, "✅ BeaconScanMonitor stopped")
    }

    /**
     * 실제 BLE 스캔 시작
     */
    private fun startScanning(): Boolean {
        if (bluetoothAdapter?.isEnabled != true) {
            Log.w(TAG, "⚠️ Bluetooth is not enabled")
            scheduleBleScanRetry()
            return false
        }

        // 권한 확인
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
            val error = "BLUETOOTH_SCAN permission not granted"
            Log.e(TAG, "❌ $error")
            callback.onScanError(error)
            return false
        }

        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            val error = "Location permission not granted for BLE scan"
            Log.e(TAG, "❌ $error")
            callback.onScanError(error)
            return false
        }

        try {
            val scanSettings = buildScanSettings()

            bluetoothLeScanner?.startScan(emptyList(), scanSettings, beaconScanCallback)
            val modeStr = if (currentScanMode == ScanSettings.SCAN_MODE_LOW_POWER) "LOW_POWER" else "BALANCED"
            Log.d(TAG, "✅ Started beacon scanning (mode=$modeStr, reportDelay=${currentReportDelayMs}ms)")
            bleRetryCount = 0
            return true

        } catch (e: SecurityException) {
            Log.e(TAG, "❌ Beacon scan security exception", e)
            scheduleBleScanRetry()
            return false
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to start beacon scanning", e)
            scheduleBleScanRetry()
            return false
        }
    }

    /**
     * BLE 스캔 중지
     */
    private fun stopScanning() {
        try {
            bluetoothLeScanner?.stopScan(beaconScanCallback)
            Log.d(TAG, "Stopped beacon scanning")
        } catch (e: SecurityException) {
            Log.e(TAG, "Beacon scan security exception", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping beacon scanning", e)
        }
    }

    /**
     * 스캔 설정 빌드
     */
    private fun buildScanSettings(): ScanSettings {
        return ScanSettings.Builder()
            .setScanMode(currentScanMode)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .setMatchMode(ScanSettings.MATCH_MODE_STICKY)
            .setNumOfMatches(ScanSettings.MATCH_NUM_FEW_ADVERTISEMENT)
            .setReportDelay(currentReportDelayMs)
            .build()
    }

    /**
     * 스캔 모드 업데이트 (MQTT CONFIG)
     * @param mode "LOW_POWER" 또는 "BALANCED"
     */
    fun updateScanMode(mode: String) {
        val newMode = when (mode.uppercase()) {
            "LOW_POWER" -> ScanSettings.SCAN_MODE_LOW_POWER
            "BALANCED" -> ScanSettings.SCAN_MODE_BALANCED
            else -> {
                Log.w(TAG, "Unknown scan mode: $mode, keeping current")
                return
            }
        }

        if (newMode != currentScanMode) {
            currentScanMode = newMode
            Log.d(TAG, "📡 Scan mode updated to: $mode")
            restartScanningIfActive()
        }
    }

    /**
     * Report Delay 업데이트 (MQTT CONFIG)
     * @param delayMs 배칭 지연 시간 (0~1000ms 권장)
     */
    fun updateReportDelay(delayMs: Long) {
        val clampedDelay = delayMs.coerceIn(0L, 5000L)
        if (clampedDelay != currentReportDelayMs) {
            currentReportDelayMs = clampedDelay
            Log.d(TAG, "📡 Report delay updated to: ${clampedDelay}ms")
            restartScanningIfActive()
        }
    }

    /**
     * 스캔 재시작 (설정 변경 시)
     */
    private fun restartScanningIfActive() {
        if (isBeaconScanActive && bluetoothAdapter?.isEnabled == true) {
            Log.d(TAG, "🔄 Restarting scan with new settings...")
            stopScanning()
            startScanning()
        }
    }

    /**
     * BLE 스캔 재시도 스케줄링
     */
    private fun scheduleBleScanRetry() {
        if (bleRetryCount >= BLE_MAX_RETRY) {
            Log.e(TAG, "❌ BLE scan retry limit reached ($BLE_MAX_RETRY attempts)")
            callback.onScanError("BLE scan retry limit reached")
            return
        }

        bleRetryCount++
        val delayMs = BLE_RETRY_BASE_DELAY_MS * (1 shl (bleRetryCount - 1))
        Log.w(TAG, "🔄 Scheduling BLE scan retry #$bleRetryCount in ${delayMs / 1000}s")

        bleRetryHandler.postDelayed({
            Log.d(TAG, "🔄 Retrying BLE scan (attempt #$bleRetryCount)")
            startScanning()
        }, delayMs)
    }

    /**
     * 비콘 스캔 콜백
     */
    private val beaconScanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            lastBeaconCallbackTime = System.currentTimeMillis()

            val beaconData = BeaconData.fromScanResult(result)
            val isRegistered = BeaconManager.isRegisteredBeacon(beaconData.deviceAddress)

            if (isRegistered) {
                Log.d(TAG, "✅ Registered beacon detected: ${beaconData.deviceAddress}, RSSI=${beaconData.rssi}dBm")
                onBeaconDetected(beaconData)
            }
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            lastBeaconCallbackTime = System.currentTimeMillis()

            results.forEach { result ->
                val beaconData = BeaconData.fromScanResult(result)
                val isRegistered = BeaconManager.isRegisteredBeacon(beaconData.deviceAddress)

                if (isRegistered) {
                    Log.d(TAG, "✅ Registered beacon detected: ${beaconData.deviceAddress}, RSSI=${beaconData.rssi}dBm")
                    onBeaconDetected(beaconData)
                }
            }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "❌ Beacon scan failed with error code: $errorCode")

            if (errorCode == ScanCallback.SCAN_FAILED_ALREADY_STARTED) {
                Log.d(TAG, "📡 Scan already running - updating flag only")
                return
            }

            if (isBeaconRetryPending) {
                Log.d(TAG, "⏳ Beacon scan retry already pending - skipping duplicate")
                return
            }

            isBeaconRetryPending = true
            bleRetryHandler.removeCallbacksAndMessages(null)
            bleRetryHandler.postDelayed({
                isBeaconRetryPending = false
                Log.d(TAG, "🔄 Attempting to restart beacon scan after failure...")
                startScanning()
            }, 5000L)
        }
    }

    /**
     * 비콘 감지 처리
     */
    private fun onBeaconDetected(beaconData: BeaconData) {
        val macAddress = beaconData.deviceAddress

        // 등록된 비콘 맵에 저장/업데이트
        detectedRegisteredBeacons[macAddress] = beaconData

        // 마지막 비콘 타임스탬프 업데이트
        lastBeaconTimestamp = System.currentTimeMillis()

        // 최고 RSSI 비콘 선택
        selectStrongestBeacon()
    }

    /**
     * 최고 RSSI 비콘 선택
     */
    private fun selectStrongestBeacon() {
        val strongestBeacon = detectedRegisteredBeacons.values.maxByOrNull { it.rssi }
        if (strongestBeacon != null) {
            lastBeacon = strongestBeacon
            callback.onBeaconDetected(strongestBeacon)
            Log.d(TAG, "Strongest beacon: ${strongestBeacon.deviceAddress}, RSSI: ${strongestBeacon.rssi}dBm")
        }
    }

    /**
     * 오래된 비콘 정리 (90초 타임아웃)
     */
    fun cleanupStaleBeacons() {
        val currentTime = System.currentTimeMillis()
        val staleBeacons = mutableListOf<String>()

        detectedRegisteredBeacons.forEach { (macAddress, beaconData) ->
            val timeSinceUpdate = currentTime - beaconData.lastSeen
            if (timeSinceUpdate > BEACON_TIMEOUT_MS) {
                staleBeacons.add(macAddress)
                Log.d(TAG, "⚠️ Beacon $macAddress timed out (no update for ${timeSinceUpdate/1000}s)")
            }
        }

        if (staleBeacons.isNotEmpty()) {
            staleBeacons.forEach { macAddress ->
                detectedRegisteredBeacons.remove(macAddress)
                Log.w(TAG, "⏱️ Beacon timeout: $macAddress removed")
            }

            if (detectedRegisteredBeacons.isEmpty()) {
                Log.d(TAG, "📍 All beacons lost")
                lastBeacon = null
                callback.onAllBeaconsLost()
            } else {
                selectStrongestBeacon()
            }
        }
    }

    /**
     * 마지막 비콘 반환
     */
    fun getLastBeacon(): BeaconData? = lastBeacon

    /**
     * 감지된 비콘 개수 반환
     */
    fun getDetectedBeaconCount(): Int = detectedRegisteredBeacons.size

    /**
     * 스캔 활성 여부 반환
     */
    fun isScanActive(): Boolean = isBeaconScanActive

    /**
     * 마지막 비콘이 stale 상태인지 확인 (90초 초과)
     * @return true if 비콘이 없거나 90초 초과, false if 90초 이내
     */
    fun isLastBeaconStale(): Boolean {
        if (lastBeacon == null) return true
        return (System.currentTimeMillis() - lastBeaconTimestamp) > BEACON_TIMEOUT_MS
    }

    /**
     * 정리 (메모리 누수 방지)
     */
    fun cleanup() {
        bleRetryHandler.removeCallbacksAndMessages(null)
        if (isBeaconScanActive) {
            stop()
        }
    }
}
