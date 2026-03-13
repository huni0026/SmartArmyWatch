package com.platformforge.tiger.service.monitoring

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.util.Log
import androidx.core.app.ActivityCompat
import com.platformforge.tiger.utils.LogTags
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

/**
 * BLE 비콘 광고 모니터
 *
 * BLE 광고를 시작/중지하고, 서버 트리거로 임시 송신 모드 지원
 */
class BeaconAdvertiseMonitor(
    private val context: Context,
    private val callback: BeaconAdvertiseMonitorCallback
) {
    companion object {
        private const val TAG = LogTags.MONITORING_SERVICE

        // 기본 임시 송신 시간 (초)
        const val DEFAULT_TEMPORARY_ADVERTISE_SECONDS = 30
    }


    // enum과 상태 변수 추가
    enum class AdvertiseProfile {
        DEFAULT_BEACON,    // 기존: UUID + manufacturer data
        UUID_NAME_ONLY     // 신규: UUID + device name (샘플)
    }

    private var currentProfile: AdvertiseProfile = AdvertiseProfile.DEFAULT_BEACON
    private var currentServiceUuid: UUID? = null

    /**
     * 비콘 광고 모니터 콜백 인터페이스
     */
    interface BeaconAdvertiseMonitorCallback {
        /**
         * 광고 시작 성공 시 호출
         */
        fun onAdvertisingStarted()

        /**
         * 광고 중지 시 호출
         */
        fun onAdvertisingStopped()

        /**
         * 광고 에러 발생 시 호출
         * @param error 에러 메시지
         */
        fun onAdvertisingError(error: String)

        /**
         * 광고 AuthManager에서 훈련병 정보 가져오기
         * @return Triple<regiment, company, hunNo> 또는 null
         */
        fun getTraineeInfo(): Triple<Int, Int, String>?
    }

    // Bluetooth 관련
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var bluetoothLeAdvertiser: BluetoothLeAdvertiser? = null
    private var isAdvertising: Boolean = false
    private var advertiseCallback: AdvertiseCallback? = null
    private var advertiseCallbackQuuppa: AdvertiseCallback? = null




    // 임시 송신 모드 관련
    private var advertisingEndTime: Long? = null
    private var temporaryAdvertiseHandler = Handler(Looper.getMainLooper())
    private var temporaryAdvertiseRunnable: Runnable? = null

    init {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter
        bluetoothLeAdvertiser = bluetoothAdapter?.bluetoothLeAdvertiser

        Log.d(TAG, "BluetoothLeAdvertiser available: ${bluetoothLeAdvertiser != null}")
    }

    /**
     * 광고 사용 가능 여부
     */
    fun isAdvertiserAvailable(): Boolean = bluetoothLeAdvertiser != null

    /**
     * 광고 중인지 여부
     */
    fun isAdvertisingActive(): Boolean = isAdvertising


    fun getCurrentServiceUuidText(): String = currentServiceUuid?.toString() ?: "-"
    fun getCurrentProfile(): AdvertiseProfile = currentProfile

    /**
     * 임시 송신 모드 시작
     * @param durationSeconds 송신 지속 시간 (초)
     */
    fun startTemporaryAdvertising(durationSeconds: Int): Boolean {
        val duration = if (durationSeconds > 0) durationSeconds else DEFAULT_TEMPORARY_ADVERTISE_SECONDS

        Log.d(TAG, "📡 Starting temporary advertising mode for $duration seconds")

        // 이미 송신 중이면 타이머만 갱신
        if (isAdvertising) {
            Log.d(TAG, "⚠️ Already advertising, extending duration")
            advertisingEndTime = System.currentTimeMillis() + (duration * 1000L)
            return true
        }

        // 광고 시작
        if (!startAdvertising()) {
            return false
        }

        advertisingEndTime = System.currentTimeMillis() + (duration * 1000L)

        // 타이머 설정 (만료 시 자동 중지)
        temporaryAdvertiseRunnable?.let { temporaryAdvertiseHandler.removeCallbacks(it) }
        temporaryAdvertiseRunnable = Runnable {
            stopAdvertising()
        }
        temporaryAdvertiseHandler.postDelayed(temporaryAdvertiseRunnable!!, duration * 1000L)

        Log.d(TAG, "✅ Temporary advertising started, will stop at $advertisingEndTime")
        return true
    }

    /**
     * 임시 송신 모드 중지
     */
    fun stopTemporaryAdvertising() {
        Log.d(TAG, "🛑 Stopping temporary advertising mode")

        // 타이머 제거
        temporaryAdvertiseRunnable?.let { temporaryAdvertiseHandler.removeCallbacks(it) }
        temporaryAdvertiseRunnable = null
        advertisingEndTime = null

        // 광고 중지
        stopAdvertising()

        Log.d(TAG, "✅ Temporary advertising stopped")
    }


    private fun createQuuppaAddress(tagID: String): ByteArray {
        val bytes = ByteArray(6)
        bytes[0] = Integer.parseInt(tagID.substring(0, 2), 16).toByte()
        bytes[1] = Integer.parseInt(tagID.substring(2, 4), 16).toByte()
        bytes[2] = Integer.parseInt(tagID.substring(4, 6), 16).toByte()
        bytes[3] = Integer.parseInt(tagID.substring(6, 8), 16).toByte()
        bytes[4] = Integer.parseInt(tagID.substring(8, 10), 16).toByte()
        bytes[5] = Integer.parseInt(tagID.substring(10, 12), 16).toByte()
        return bytes
    }

    private data class TagID(
        var id: String = "",
        var isDeviceMac: Boolean = false
    )

    private fun createBytesWithQuuppaDFPacket(tagID: TagID, mode: Int, txPower: Int): ByteArray? {
        var header: Byte = if (tagID.isDeviceMac) {
            (2 shl 4).toByte()
        } else {
            (1 shl 4).toByte()
        }

        header = when (txPower) {
            AdvertiseSettings.ADVERTISE_TX_POWER_LOW -> (header.toInt() or (1 shl 2)).toByte()
            AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM -> (header.toInt() or (2 shl 2)).toByte()
            AdvertiseSettings.ADVERTISE_TX_POWER_HIGH -> (header.toInt() or (3 shl 2)).toByte()
            AdvertiseSettings.ADVERTISE_TX_POWER_ULTRA_LOW -> header
            else -> header
        }

        header = when (mode) {
            AdvertiseSettings.ADVERTISE_MODE_BALANCED -> (header.toInt() or 1).toByte()
            AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY -> (header.toInt() or 2).toByte()
            AdvertiseSettings.ADVERTISE_MODE_LOW_POWER -> header
            else -> header
        }

        val bytes = byteArrayOf(
            0x01,
            0x21,
            header,
            0x01, 0x02, 0x03, 0x04, 0x05, 0x06,
            0xb4.toByte(),
            0x67, 0xF7.toByte(), 0xDB.toByte(), 0x34, 0xC4.toByte(), 0x03, 0x8E.toByte(), 0x5C, 0x0B, 0xAA.toByte(),
            0x97.toByte(), 0x30, 0x56, 0xE6.toByte()
        )

        val qAddress = createQuuppaAddress(tagID.id)
        System.arraycopy(qAddress, 0, bytes, 3, 6)

        return try {
            bytes[9] = CRC8.simpleCRC(bytes.copyOfRange(1, 9))
            bytes
        } catch (e: Exception) {
            Log.d(TAG, "CRC failed", e)
            null
        }
    }


    private fun ByteArray.toHexString(): String =
        joinToString(separator = " ") { "%02X".format(it) }

    fun startAdvertisingQuuppaDfPacket(
        tagId12Hex: String = "123456789012",
        mode: Int = AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY,
        txPower: Int = AdvertiseSettings.ADVERTISE_TX_POWER_HIGH
    ): Boolean {

        // ✅ 기존 광고 중이면 전환을 위해 중지
        if (isAdvertising) {
            Log.d(TAG, "Quuppa-BLE:Switching to QUUPPA_DF_PACKET. Stop current advertising first.")
            stopAdvertisingInternal(silent = true)
        }

        // ✅ 권한 확인 (Android 12+)
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
//            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE)
//                != PackageManager.PERMISSION_GRANTED
//            ) {
//                val error = "BLUETOOTH_ADVERTISE permission not granted"
//                Log.w(TAG, "Quuppa-BLE:❌ $error")
//                callback.onAdvertisingError(error)
//                return false
//            }
//        }

        // ✅ advertiser 사용 가능 여부
        if (bluetoothLeAdvertiser == null) {
            val error = "BluetoothLeAdvertiser not available"
            Log.w(TAG, "Quuppa-BLE:❌ $error")
            callback.onAdvertisingError(error)
            return false
        }

        // ✅ DF bytes 생성 (MainActivity 로직을 여기로 옮겨온 상태라고 가정)
        val tag = TagID(tagId12Hex, isDeviceMac = false)
        val bytes = createBytesWithQuuppaDFPacket(tag, mode, txPower)
        if (bytes == null) {
            val error = "Failed to create Quuppa DF packet bytes"
            Log.w(TAG, "Quuppa-BLE:❌ $error")
            callback.onAdvertisingError(error)
            return false
        }

        Log.d(TAG, "Quuppa-BLE:Quuppa DF bytes (${bytes.size}): ${bytes.toHexString()}")

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(mode)
            .setTxPowerLevel(txPower)
            .setConnectable(true)
            .setTimeout(0)
            .build()

        val advertiseData = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .setIncludeTxPowerLevel(false)
            // ✅ 핵심: Quuppa 데모처럼 manufacturer data로 DF bytes를 그대로 전송
            .addManufacturerData(0x00C7, bytes)
            .build()

        val scanResponse = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .build()

        advertiseCallbackQuuppa = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
                isAdvertising = true
                currentProfile = AdvertiseProfile.DEFAULT_BEACON // 원하면 QUUPPA 전용 상태변수 추가
                currentServiceUuid = null
                Log.d(TAG, "Quuppa-BLE:✅ Quuppa DF advertising started")
                callback.onAdvertisingStarted()
            }

            override fun onStartFailure(errorCode: Int) {
                isAdvertising = false
                Log.w(TAG, "Quuppa-BLE:❌ Quuppa DF advertising failed errorCode=$errorCode")
                callback.onAdvertisingError("Quuppa DF advertising failed: $errorCode")
            }



        }

        return try {
            bluetoothLeAdvertiser?.startAdvertising(settings, advertiseData, scanResponse, advertiseCallbackQuuppa)
            Log.d(TAG, "Quuppa-BLE:Starting Quuppa DF advertising...")
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "Quuppa-BLE:❌ SecurityException in Quuppa DF advertising", e)
            callback.onAdvertisingError("SecurityException: ${e.message}")
            false
        } catch (e: Exception) {
            Log.e(TAG, "Quuppa-BLE:❌ Exception in Quuppa DF advertising", e)
            callback.onAdvertisingError("Exception: ${e.message}")
            false
        }
    }



    /**
     * 광고 시작
     */
    fun startAdvertising(
        profile: AdvertiseProfile = AdvertiseProfile.DEFAULT_BEACON,
        uuidForUuidNameOnly: UUID? = null
    ): Boolean {

        // ✅ 이미 광고 중이면 같은 프로필/UUID면 그대로 true, 아니면 전환
        if (isAdvertising) {
            val sameProfile = (currentProfile == profile)
            val sameUuid = when (profile) {
                AdvertiseProfile.DEFAULT_BEACON -> true // 기본 모드는 UUID 고정/내부 데이터라 UUID 비교 생략
                AdvertiseProfile.UUID_NAME_ONLY -> (currentServiceUuid == uuidForUuidNameOnly)
            }

            if (sameProfile && sameUuid) {
                Log.d(TAG, "Already advertising with same profile=$profile, uuid=$currentServiceUuid")
                return true
            }

            Log.d(TAG, "Switching advertising profile: $currentProfile -> $profile")
            stopAdvertisingInternal(silent = true) // ✅ 전환을 위해 조용히 중지
        }

        // ✅ 권한 확인 (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                val error = "BLUETOOTH_ADVERTISE permission not granted"
                Log.w(TAG, "❌ $error")
                callback.onAdvertisingError(error)
                return false
            }
        }

        // ✅ Advertiser 사용 가능 여부 확인
        if (bluetoothLeAdvertiser == null) {
            val error = "BluetoothLeAdvertiser not available"
            Log.w(TAG, "❌ $error")
            callback.onAdvertisingError(error)
            return false
        }

        // ✅ 광고 데이터 생성(프로필별)
        val advertisePair: Pair<AdvertiseData, AdvertiseData> = when (profile) {
            AdvertiseProfile.DEFAULT_BEACON -> {
                val p = buildAdvertiseData()
                if (p == null) {
                    val error = "Failed to build DEFAULT_BEACON advertise data"
                    Log.w(TAG, "❌ $error")
                    callback.onAdvertisingError(error)
                    return false
                }
                // 기본 모드는 현재 UUID를 “기본 UUID”로 기록하거나 null로 둬도 됨
                // (원하면 여기서 UUID 상수를 박아도 됨)
                currentServiceUuid = null
                p
            }

            AdvertiseProfile.UUID_NAME_ONLY -> {
                val uuid = uuidForUuidNameOnly ?: run {
                    val error = "UUID_NAME_ONLY requires a service UUID"
                    Log.w(TAG, "❌ $error")
                    callback.onAdvertisingError(error)
                    return false
                }
                currentServiceUuid = uuid
                buildUuidNameOnlyData(uuid)


            }
        }

        val (advertiseData, scanResponse) = advertisePair

        // ✅ 광고 설정(원래 코드 유지)
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
            .setConnectable(false)
            .setTimeout(0) // 무제한
            .build()

        // ✅ 광고 콜백(원래 코드 유지 + 상태 기록)
        advertiseCallback = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
                Log.d(TAG, "✅ BLE advertising started successfully (profile=$profile, uuid=$currentServiceUuid)")
                isAdvertising = true
                currentProfile = profile
                callback.onAdvertisingStarted()
            }

            override fun onStartFailure(errorCode: Int) {
                Log.e(TAG, "❌ BLE advertising failed with error code: $errorCode (profile=$profile)")
                isAdvertising = false
                // 실패 시 프로필은 이전 상태로 되돌리거나, 현재 시도한 것으로 놔도 되는데
                // 여기서는 "현재 프로필 갱신은 성공 시에만" 하므로 그냥 그대로 둠.
                callback.onAdvertisingError("BLE advertising failed: $errorCode")
            }
        }

        // ✅ 광고 시작
        return try {
            bluetoothLeAdvertiser?.startAdvertising(settings, advertiseData, scanResponse, advertiseCallback)
            Log.d(TAG, "Starting BLE advertising... (profile=$profile, uuid=$currentServiceUuid)")
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "❌ SecurityException while starting advertising", e)
            callback.onAdvertisingError("SecurityException: ${e.message}")
            false
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exception while starting advertising", e)
            callback.onAdvertisingError("Exception: ${e.message}")
            false
        }
    }

    /**
     * 광고 중지
     */
    fun stopAdvertising() {

        stopAdvertisingInternal(silent = false)

    }

    private fun stopAdvertisingInternal(silent: Boolean) {
        if (!isAdvertising) {
            Log.d(TAG, "Advertising already stopped")
            return
        }

        Log.d(TAG, "Stopping BLE advertising... (silent=$silent)")

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    Log.w(TAG, "BLUETOOTH_ADVERTISE permission not granted for stopping")
                    // 권한이 없어도 내부 상태는 정리
                    isAdvertising = false
                    advertiseCallback = null
                    if (!silent) callback.onAdvertisingStopped()
                    return
                }
            }

            // 동일한 콜백 인스턴스로 중지
            advertiseCallback?.let { cb ->
                bluetoothLeAdvertiser?.stopAdvertising(cb)
                Log.d(TAG, "✅ BLE advertising stopped successfully")
                if (!silent) callback.onAdvertisingStopped()
            } ?: run {
                Log.w(TAG, "Advertise callback is null - cannot stop advertising properly")
                if (!silent) callback.onAdvertisingStopped()
            }

        } catch (e: SecurityException) {
            Log.e(TAG, "❌ SecurityException while stopping advertising", e)
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exception while stopping advertising", e)
        } finally {
            isAdvertising = false
            advertiseCallback = null
        }
    }

    /**
     * BLE 광고 데이터 생성
     * Service UUID: FDA50693-A4E2-4FB1-AFCF-C6EB07647825
     * Manufacturer Data (Company ID: 0xFFFF):
     *   - Byte 0: Protocol version (0x01)
     *   - Byte 1: 연대 (eduRgmn)
     *   - Byte 2: 중대 (eduCmpn)
     *   - Byte 3-4: 교번 (hunNo, Big-Endian)
     */
    private fun buildAdvertiseData(): Pair<AdvertiseData, AdvertiseData>? {
        try {
            val traineeInfo = callback.getTraineeInfo()
            if (traineeInfo == null) {
                Log.w(TAG, "Cannot build advertise data: trainee info not available")
                return null
            }

            val (regiment, company, hunNoStr) = traineeInfo

            if (regiment == 0 || company == 0 || hunNoStr.isEmpty()) {
                Log.w(TAG, "Cannot build advertise data: missing values (regiment=$regiment, company=$company, hunNo=$hunNoStr)")
                return null
            }

            // 교번 파싱 (형식: "01-001" 또는 "001")
            val hunNo = try {
                val parts = hunNoStr.split("-")
                if (parts.size >= 2) {
                    parts.last().toInt()  // "01-001" -> 1
                } else {
                    hunNoStr.toInt()  // "001" -> 1
                }
            } catch (e: NumberFormatException) {
                Log.e(TAG, "Invalid hunNo format: $hunNoStr", e)
                return null
            }

            // Manufacturer Data 생성
            val manufacturerData = ByteBuffer.allocate(5)
                .order(ByteOrder.BIG_ENDIAN)
                .put(0x01.toByte())           // Protocol version
                .put(regiment.toByte())        // 연대
                .put(company.toByte())         // 중대
                .putShort(hunNo.toShort())     // 교번 (Big-Endian, 2 bytes)
                .array()

            Log.d(TAG, "Built advertise data: regiment=$regiment, company=$company, hunNo=$hunNo")

            // Service UUID
            val serviceUuid = UUID.fromString("FDA50693-A4E2-4FB1-AFCF-C6EB07647825")

            // AdvertiseData 생성 (브로드캐스트 패킷)
            val advertiseData = AdvertiseData.Builder()
                .setIncludeDeviceName(false)
                .addServiceUuid(ParcelUuid(serviceUuid))
                .addManufacturerData(0xFFFF, manufacturerData)
                .build()

            // Scan Response 데이터 (선택적)
            val scanResponse = AdvertiseData.Builder()
                .setIncludeDeviceName(false)
                .build()

            return Pair(advertiseData, scanResponse)
        } catch (e: Exception) {
            Log.e(TAG, "Error building advertise data", e)
            return null
        }
    }

    private fun buildUuidNameOnlyData(serviceUuid: UUID): Pair<AdvertiseData, AdvertiseData> {
        val advertiseData = AdvertiseData.Builder()
            .setIncludeDeviceName(false)               // ✅ 이름 포함
            .addServiceUuid(ParcelUuid(serviceUuid))  // ✅ UUID 포함
            .build()

        Log.d("BLE-UUID", "UUID_NAME_ONLY serviceUuid = $serviceUuid")

        val scanResponse = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .build()

        return Pair(advertiseData, scanResponse)
    }

    /**
     * 임시 송신 모드 남은 시간 반환 (초)
     */
    fun getRemainingAdvertiseSeconds(): Long {
        return advertisingEndTime?.let {
            ((it - System.currentTimeMillis()) / 1000).coerceAtLeast(0)
        } ?: 0
    }



    /**
     * 정리 (메모리 누수 방지)
     */
    fun cleanup() {
        temporaryAdvertiseRunnable?.let { temporaryAdvertiseHandler.removeCallbacks(it) }
        temporaryAdvertiseRunnable = null
        advertisingEndTime = null

        if (isAdvertising) {
            stopAdvertising()
        }
    }
}
