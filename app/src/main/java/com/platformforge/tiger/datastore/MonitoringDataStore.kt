package com.platformforge.tiger.datastore

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.platformforge.tiger.utils.MqttConstants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.monitoringDataStore by preferencesDataStore("monitoring")

object MonitoringDataStore {
    private val LATITUDE = doublePreferencesKey("latitude")
    private val LONGITUDE = doublePreferencesKey("longitude")
    private val BPM = floatPreferencesKey("bpm")
    private val BATTERY = intPreferencesKey("battery")
    private val TX_COUNT = intPreferencesKey("tx_count")
    private val INTERVAL = intPreferencesKey("interval")

    private val GPS_ACCURACY = floatPreferencesKey("gps_accuracy")
    private val ALTITUDE = doublePreferencesKey("altitude")
    private val SPEED = floatPreferencesKey("speed")
    private val BEARING = floatPreferencesKey("bearing")
    private val SATELLITE_COUNT = intPreferencesKey("satellite_count")

    suspend fun setGpsAccuracy(context: Context, value: Float) {
        context.monitoringDataStore.edit { it[GPS_ACCURACY] = value }
    }

    fun gpsAccuracyFlow(context: Context): Flow<Float> =
        context.monitoringDataStore.data.map { it[GPS_ACCURACY] ?: 0f }

    suspend fun setAltitude(context: Context, value: Double) {
        context.monitoringDataStore.edit { it[ALTITUDE] = value }
    }

    suspend fun setSpeed(context: Context, value: Float) {
        context.monitoringDataStore.edit { it[SPEED] = value }
    }

    suspend fun setBearing(context: Context, value: Float) {
        context.monitoringDataStore.edit { it[BEARING] = value }
    }

    suspend fun setSatelliteCount(context: Context, value: Int) {
        context.monitoringDataStore.edit { it[SATELLITE_COUNT] = value }
    }

    // GPS 좌표 저장/읽기
    suspend fun setLatitude(context: Context, value: Double) {
        context.monitoringDataStore.edit { it[LATITUDE] = value }
    }

    fun latitudeFlow(context: Context): Flow<Double> =
        context.monitoringDataStore.data.map { it[LATITUDE] ?: 0.0 }

    suspend fun setLongitude(context: Context, value: Double) {
        context.monitoringDataStore.edit { it[LONGITUDE] = value }
    }

    fun longitudeFlow(context: Context): Flow<Double> =
        context.monitoringDataStore.data.map { it[LONGITUDE] ?: 0.0 }

    // 심박수 저장/읽기
    suspend fun setBPM(context: Context, value: Float) {
        context.monitoringDataStore.edit { it[BPM] = value }
    }

    fun bpmFlow(context: Context): Flow<Float> =
        context.monitoringDataStore.data.map { it[BPM] ?: 0f }

    // 배터리 저장/읽기
    suspend fun setBattery(context: Context, value: Int) {
        context.monitoringDataStore.edit { it[BATTERY] = value }
    }

    fun batteryFlow(context: Context): Flow<Int> =
        context.monitoringDataStore.data.map { it[BATTERY] ?: 0 }

    // 전송 카운트 저장/읽기
    suspend fun updateTxCount(context: Context) {
        context.monitoringDataStore.edit { prefs ->
            val current = prefs[TX_COUNT] ?: 0
            prefs[TX_COUNT] = current + 1
        }
    }

    fun txCountFlow(context: Context): Flow<Int> =
        context.monitoringDataStore.data.map { it[TX_COUNT] ?: 0 }

    // 전송 주기 저장/읽기
    suspend fun setInterval(context: Context, value: Int) {
        context.monitoringDataStore.edit { it[INTERVAL] = value }
    }

    fun intervalFlow(context: Context): Flow<Int> =
        context.monitoringDataStore.data.map { it[INTERVAL] ?: MqttConstants.DEFAULT_TRANSMISSION_INTERVAL_SECONDS }
}