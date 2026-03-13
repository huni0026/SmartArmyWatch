package com.platformforge.tiger.data.model.beacon

import android.annotation.SuppressLint
import android.bluetooth.le.ScanResult
import androidx.compose.runtime.Immutable

@Immutable
data class BeaconData(
    val deviceAddress: String,
    val deviceName: String?,
    val rssi: Int,
    val uuid: String?,
    val major: Int?,
    val minor: Int?,
    val txPower: Int?,
    val distance: Double?,
    val lastSeen: Long = System.currentTimeMillis()
) {
    companion object {
        /**
         * ScanResult에서 BeaconData 생성
         *
         * iBeacon 프로토콜을 지원하지만, 일반 BLE 디바이스도 처리합니다.
         * - iBeacon: UUID, Major, Minor, TxPower, 거리 계산 포함
         * - 일반 BLE: MAC 주소와 RSSI만 포함
         *
         * @param scanResult BLE 스캔 결과
         * @return BeaconData (항상 non-null, MAC 주소와 RSSI는 필수)
         */
        @SuppressLint("MissingPermission")
        fun fromScanResult(scanResult: ScanResult): BeaconData {
            val scanRecord = scanResult.scanRecord

            var uuid: String? = null
            var major: Int? = null
            var minor: Int? = null
            var txPower: Int? = null
            var distance: Double? = null

            // iBeacon 데이터 파싱 시도 (Apple Company ID: 0x004C)
            if (scanRecord != null) {
                val manufacturerData = scanRecord.manufacturerSpecificData
                val iBeaconData = manufacturerData?.get(0x004C)

                if (iBeaconData != null && iBeaconData.size >= 23) {
                    // iBeacon 형식 확인
                    if (iBeaconData[0] == 0x02.toByte() && iBeaconData[1] == 0x15.toByte()) {
                        // UUID (16 bytes)
                        val uuidBytes = iBeaconData.sliceArray(2..17)
                        uuid = uuidBytes.joinToString("") { "%02x".format(it) }
                            .let { raw ->
                                "${raw.substring(0, 8)}-${raw.substring(8, 12)}-${raw.substring(12, 16)}-${raw.substring(16, 20)}-${raw.substring(20, 32)}"
                            }

                        // Major (2 bytes)
                        major = ((iBeaconData[18].toInt() and 0xFF) shl 8) or (iBeaconData[19].toInt() and 0xFF)

                        // Minor (2 bytes)
                        minor = ((iBeaconData[20].toInt() and 0xFF) shl 8) or (iBeaconData[21].toInt() and 0xFF)

                        // TX Power (1 byte)
                        txPower = iBeaconData[22].toInt()

                        // 거리 계산 (대략적)
                        distance = if (txPower != null) {
                            val ratio = (txPower * 1.0) / scanResult.rssi
                            if (ratio < 1.0) {
                                Math.pow(ratio, 10.0)
                            } else {
                                val accuracy = (0.89976 * Math.pow(ratio, 7.7095)) + 0.111
                                accuracy
                            }
                        } else null
                    }
                }
            }

            // 항상 BeaconData 반환 (iBeacon이 아니어도 MAC 주소와 RSSI는 유효)
            // 주의: BluetoothDevice.getName()은 Binder 호출로 타임아웃 발생 가능
            // ScanRecord.deviceName만 사용하여 안전하게 이름 획득
            return BeaconData(
                deviceAddress = scanResult.device.address,
                deviceName = scanRecord?.deviceName,
                rssi = scanResult.rssi,
                uuid = uuid,
                major = major,
                minor = minor,
                txPower = txPower,
                distance = distance
            )
        }
    }
}

data class BeaconScanState(
    val isScanning: Boolean = false,
    val beacons: List<BeaconData> = emptyList(),
    val error: String? = null
)