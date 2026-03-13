package com.platformforge.tiger.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.platformforge.tiger.MyApplication
import com.platformforge.tiger.R
import com.platformforge.tiger.data.model.beacon.BeaconData
import com.platformforge.tiger.data.model.beacon.BeaconScanState
import com.platformforge.tiger.presentation.MainActivity
import com.platformforge.tiger.utils.LogTags
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BeaconScanService : Service() {

    companion object {
        private const val TAG = LogTags.BEACON_SCAN_SERVICE
        private const val NOTIFICATION_ID = 1
        private const val BEACON_TIMEOUT_MS = 30000L // 30초 후 비콘 제거

        const val ACTION_START_SCAN = "action_start_scan"
        const val ACTION_STOP_SCAN = "action_stop_scan"
    }
    
    private val binder = LocalBinder()
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var bluetoothLeScanner: BluetoothLeScanner? = null
    private val handler = Handler(Looper.getMainLooper())
    
    private val _scanState = MutableStateFlow(BeaconScanState())
    val scanState: StateFlow<BeaconScanState> = _scanState.asStateFlow()
    
    private val beaconMap = mutableMapOf<String, BeaconData>()
    private val timeoutRunnables = mutableMapOf<String, Runnable>()
    
    inner class LocalBinder : Binder() {
        fun getService(): BeaconScanService = this@BeaconScanService
    }
    
    override fun onBind(intent: Intent): IBinder {
        return binder
    }
    
    override fun onCreate() {
        super.onCreate()
        initializeBluetooth()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_SCAN -> startScanning()
            ACTION_STOP_SCAN -> stopScanning()
        }
        return START_STICKY
    }
    
    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        return NotificationCompat.Builder(this, MyApplication.NOTIFICATION_CHANNEL_ID)
            .setContentTitle("비콘 스캔 중")
            .setContentText("${beaconMap.size}개의 비콘을 발견했습니다")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }
    
    private fun initializeBluetooth() {
        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter
        bluetoothLeScanner = bluetoothAdapter?.bluetoothLeScanner
    }
    
    fun startScanning() {
        if (bluetoothAdapter?.isEnabled != true) {
            _scanState.value = _scanState.value.copy(
                error = "블루투스가 비활성화되어 있습니다"
            )
            return
        }
        
        if (_scanState.value.isScanning) {
            return
        }
        
        startForeground(NOTIFICATION_ID, createNotification())

        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_POWER)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
            .setNumOfMatches(ScanSettings.MATCH_NUM_MAX_ADVERTISEMENT)
            .build()
        
        val scanFilters = listOf<ScanFilter>() // 모든 디바이스 스캔
        
        try {
            bluetoothLeScanner?.startScan(scanFilters, scanSettings, scanCallback)
            _scanState.value = _scanState.value.copy(
                isScanning = true,
                error = null
            )
            Log.d(TAG, "BLE 스캔 시작")
        } catch (e: SecurityException) {
            _scanState.value = _scanState.value.copy(
                error = "블루투스 권한이 필요합니다: ${e.message}"
            )
        } catch (e: Exception) {
            _scanState.value = _scanState.value.copy(
                error = "스캔 시작 실패: ${e.message}"
            )
        }
    }
    
    fun stopScanning() {
        if (!_scanState.value.isScanning) {
            return
        }
        
        try {
            bluetoothLeScanner?.stopScan(scanCallback)
            _scanState.value = _scanState.value.copy(
                isScanning = false,
                error = null
            )
            
            // 모든 타임아웃 제거
            timeoutRunnables.values.forEach { handler.removeCallbacks(it) }
            timeoutRunnables.clear()
            
            stopForeground(true)
            Log.d(TAG, "BLE 스캔 중지")
        } catch (e: SecurityException) {
            _scanState.value = _scanState.value.copy(
                error = "블루투스 권한이 필요합니다: ${e.message}"
            )
        }
    }
    
    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val beaconData = BeaconData.fromScanResult(result)
            if (beaconData != null) {
                updateBeacon(beaconData)
            }
        }
        
        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            results.forEach { result ->
                val beaconData = BeaconData.fromScanResult(result)
                if (beaconData != null) {
                    updateBeacon(beaconData)
                }
            }
        }
        
        override fun onScanFailed(errorCode: Int) {
            val errorMessage = when (errorCode) {
                SCAN_FAILED_ALREADY_STARTED -> "이미 스캔이 진행 중입니다"
                SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "앱 등록 실패"
                SCAN_FAILED_INTERNAL_ERROR -> "내부 오류"
                SCAN_FAILED_FEATURE_UNSUPPORTED -> "지원되지 않는 기능"
                else -> "알 수 없는 오류 (코드: $errorCode)"
            }
            
            _scanState.value = _scanState.value.copy(
                isScanning = false,
                error = "스캔 실패: $errorMessage"
            )
            Log.e(TAG, "스캔 실패: $errorMessage")
        }
    }
    
    private fun updateBeacon(beaconData: BeaconData) {
        val key = beaconData.deviceAddress
        
        // 기존 타임아웃 제거
        timeoutRunnables[key]?.let { handler.removeCallbacks(it) }
        
        // 비콘 업데이트
        beaconMap[key] = beaconData
        
        // 새로운 타임아웃 설정
        val timeoutRunnable = Runnable {
            beaconMap.remove(key)
            timeoutRunnables.remove(key)
            updateScanState()
        }
        
        timeoutRunnables[key] = timeoutRunnable
        handler.postDelayed(timeoutRunnable, BEACON_TIMEOUT_MS)
        
        updateScanState()
    }
    
    private fun updateScanState() {
        _scanState.value = _scanState.value.copy(
            beacons = beaconMap.values.sortedByDescending { it.rssi }
        )
    }

    override fun onDestroy() {
        stopScanning()
        super.onDestroy()
    }
}