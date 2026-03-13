package com.platformforge.tiger.utils

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

object PermissionUtils {

    // 권한 요청 코드
    const val REQUEST_CODE_LOCATION = 100
    const val REQUEST_CODE_BODY_SENSORS = 101
    const val REQUEST_CODE_ALL = 102

    // 필수 권한 목록
    private val requiredPermissions = mutableListOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.BODY_SENSORS
    ).apply {
        // Android 10(Q) 이상에서는 백그라운드 위치 권한 추가
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }

        // Android 13(Tiramisu) 이상에서는 알림 권한 추가
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }

        // Android S 이상에서는 백그라운드 신체 센서 권한 추가
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.BODY_SENSORS_BACKGROUND)
        }
    }

    /**
     * 모든 필수 권한이 허용되었는지 확인
     */
    fun hasAllPermissions(context: Context): Boolean {
        return requiredPermissions.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * 위치 권한이 허용되었는지 확인
     */
    fun hasLocationPermission(context: Context): Boolean {
        val fineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineLocation && coarseLocation
    }

    /**
     * 백그라운드 위치 권한이 허용되었는지 확인
     */
    fun hasBackgroundLocationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            // Android Q 미만에서는 백그라운드 위치 권한이 별도로 필요하지 않음
            hasLocationPermission(context)
        }
    }

    /**
     * 신체 센서 권한이 허용되었는지 확인
     */
    fun hasBodySensorsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BODY_SENSORS
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * 백그라운드 신체 센서 권한이 허용되었는지 확인
     */
    fun hasBackgroundBodySensorsPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BODY_SENSORS_BACKGROUND
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            // Android 13 미만에서는 백그라운드 신체 센서 권한이 별도로 필요하지 않음
            hasBodySensorsPermission(context)
        }
    }

    /**
     * 필요한 권한들을 요청
     */
    fun requestAllPermissions(activity: Activity) {
        val permissionsToRequest = requiredPermissions.filter { permission ->
            ContextCompat.checkSelfPermission(activity, permission) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()

        if (permissionsToRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                activity,
                permissionsToRequest,
                REQUEST_CODE_ALL
            )
        }
    }

    /**
     * 위치 권한만 요청
     */
    fun requestLocationPermissions(activity: Activity) {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissions.add(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }

        ActivityCompat.requestPermissions(
            activity,
            permissions.toTypedArray(),
            REQUEST_CODE_LOCATION
        )
    }

    /**
     * 신체 센서 권한만 요청
     */
    fun requestBodySensorsPermissions(activity: Activity) {
        val permissions = mutableListOf(
            Manifest.permission.BODY_SENSORS
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.BODY_SENSORS_BACKGROUND)
        }

        ActivityCompat.requestPermissions(
            activity,
            permissions.toTypedArray(),
            REQUEST_CODE_BODY_SENSORS
        )
    }

    /**
     * 권한 요청 결과 처리
     */
    fun handlePermissionResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
        onAllGranted: () -> Unit,
        onDenied: (List<String>) -> Unit
    ) {
        val deniedPermissions = mutableListOf<String>()

        for (i in permissions.indices) {
            if (grantResults[i] != PackageManager.PERMISSION_GRANTED) {
                deniedPermissions.add(permissions[i])
            }
        }

        if (deniedPermissions.isEmpty()) {
            onAllGranted()
        } else {
            onDenied(deniedPermissions)
        }
    }

    /**
     * 권한 설명 문자열 생성
     */
    fun getPermissionDescription(permission: String): String {
        return when (permission) {
            Manifest.permission.ACCESS_FINE_LOCATION -> "정확한 위치 정보"
            Manifest.permission.ACCESS_COARSE_LOCATION -> "대략적인 위치 정보"
            Manifest.permission.ACCESS_BACKGROUND_LOCATION -> "백그라운드 위치 정보"
            Manifest.permission.BODY_SENSORS -> "심박수 센서"
            Manifest.permission.BODY_SENSORS_BACKGROUND -> "백그라운드 심박수 센서"
            Manifest.permission.POST_NOTIFICATIONS -> "알림 표시"
            else -> "기타 권한"
        }
    }

    /**
     * 거부된 권한들의 설명 문자열 생성
     */
    fun getDeniedPermissionsMessage(deniedPermissions: List<String>): String {
        val descriptions = deniedPermissions.map { getPermissionDescription(it) }
        return "다음 권한이 필요합니다:\n${descriptions.joinToString("\n• ", prefix = "• ")}"
    }
}