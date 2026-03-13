/* While this template provides a good starting point for using Wear Compose, you can always
 * take a look at https://github.com/android/wear-os-samples/tree/main/ComposeStarter to find the
 * most up to date changes to the libraries and their usages.
 */

package com.platformforge.tiger.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.platformforge.tiger.manager.AuthManager
import com.platformforge.tiger.manager.BeaconManager
import com.platformforge.tiger.manager.MessengerWebSocketManager
import com.platformforge.tiger.network.encryption.EncryptionParamsManager
import kotlinx.coroutines.launch
import com.platformforge.tiger.presentation.theme.TigerWatchTheme
import com.platformforge.tiger.presentation.ui.screen.BeaconScanScreen
import com.platformforge.tiger.presentation.ui.screen.HomeScreen
import com.platformforge.tiger.presentation.ui.screen.SOSScreen
import com.platformforge.tiger.presentation.ui.screen.auth.RegimentAndSoldierIdInputScreen
import com.platformforge.tiger.presentation.ui.screen.auth.PasswordInputScreen
import com.platformforge.tiger.presentation.ui.screen.auth.StartupCheckScreen
import com.platformforge.tiger.presentation.ui.screen.changePassword.ChangePasswordScreen
import com.platformforge.tiger.presentation.ui.screen.trainingevaluation.TrainingEvaluationDashboardScreen
import com.platformforge.tiger.presentation.ui.screen.clinic.ClinicDashboardScreen
import com.platformforge.tiger.presentation.ui.screen.clinic.ClinicSelectionScreen
import com.platformforge.tiger.presentation.ui.screen.clinic.ClinicSymptomInputScreen
import com.platformforge.tiger.presentation.ui.screen.health.HealthDashboardScreen
import com.platformforge.tiger.presentation.ui.screen.health.HealthResultScreen
import com.platformforge.tiger.presentation.ui.screen.health.HealthTimerScreen
import com.platformforge.tiger.presentation.ui.screen.interview.InterviewDashboardScreen
import com.platformforge.tiger.presentation.ui.screen.interview.InterviewPlansScreen
import com.platformforge.tiger.presentation.ui.screen.interview.InterviewReasonScreen
import com.platformforge.tiger.presentation.ui.screen.interview.InterviewRequestsScreen
import com.platformforge.tiger.presentation.ui.screen.meals.MealsDashboardScreen
import com.platformforge.tiger.presentation.ui.screen.meals.MealsWeeklyScreen
import com.platformforge.tiger.presentation.ui.screen.medicalprofile.MedicalProfileAllergyScreen
import com.platformforge.tiger.presentation.ui.screen.medicalprofile.MedicalProfileConsentScreen
import com.platformforge.tiger.presentation.ui.screen.medicalprofile.MedicalProfileHospitalVisitScreen
import com.platformforge.tiger.presentation.ui.screen.medicalprofile.MedicalProfileSurgeryScreen
import com.platformforge.tiger.presentation.ui.screen.messenger.MessengerChatScreen
import com.platformforge.tiger.presentation.ui.screen.messenger.MessengerDashboardScreen
import com.platformforge.tiger.presentation.ui.screen.messenger.MessengerInputScreen
import com.platformforge.tiger.presentation.ui.screen.messenger.MessengerQuickReplyScreen
import com.platformforge.tiger.presentation.ui.screen.messenger.MessengerSelectScreen
import com.platformforge.tiger.presentation.ui.screen.religion.ReligionConfirmScreen
import com.platformforge.tiger.presentation.ui.screen.religion.ReligionDashboardScreen
import com.platformforge.tiger.presentation.ui.screen.religion.ReligionScheduleScreen
import com.platformforge.tiger.presentation.ui.screen.religion.ReligionSelectScreen
import com.platformforge.tiger.presentation.ui.screen.survey.SurveyDetailScreen
import com.platformforge.tiger.presentation.ui.screen.survey.SurveyListScreen
import com.platformforge.tiger.presentation.ui.screen.monitoring.MonitoringDashboardScreen
import com.platformforge.tiger.presentation.ui.screen.work.WorkDashboardScreen
import com.platformforge.tiger.presentation.ui.screen.work.WorkScheduleScreen
import com.platformforge.tiger.service.MonitoringService
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings

class MainActivity : ComponentActivity(), DefaultLifecycleObserver {
    private val requiredPermissions = arrayOf(
        Manifest.permission.POST_NOTIFICATIONS,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.BODY_SENSORS,
        Manifest.permission.BLUETOOTH,
        Manifest.permission.BLUETOOTH_ADMIN,
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.BLUETOOTH_ADVERTISE
    )

    private var _isGranted: Boolean = false

    private var _isRequestingPermissions: Boolean = false   // ✅ 추가

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super<ComponentActivity>.onCreate(savedInstanceState)

        // 앱 생명주기 관찰 시작
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)

        // 배터리 최적화 예외 요청 (Doze 모드에서 비콘 스캔 안정성 확보)
        requestBatteryOptimizationExemption()

        checkPermissionAndStartService()

        // 로그인 상태라면 즉시 비콘 로드 및 MonitoringService 시작 (MQTT 포함)
        // 안전 검증: AuthManager 초기화 및 인증 상태 확인
        if (AuthManager.isInitialized() && AuthManager.authState.value.isLoggedIn) {
            val authState = AuthManager.authState.value

            // 1차 검증: accessToken 존재 확인
            if (authState.accessToken.isNullOrEmpty()) {
                Log.w("MainActivity", "⚠️ Access token is missing, skipping beacon load")
            } else if (authState.watchId.isNullOrEmpty()) {
                // 2차 검증: watchId 존재 확인
                Log.w("MainActivity", "⚠️ Watch ID is missing, skipping beacon load")
            } else {
                // 모든 검증 통과 - 비콘 로드 및 서비스 시작
                Log.d("MainActivity", "User is logged in with valid credentials, loading beacons and starting service...")
                Log.d("MainActivity", "  - watchId: ${authState.watchId}")
                Log.d("MainActivity", "  - token available: ${authState.accessToken?.take(20)}...")

                // BeaconManager 초기화 (KCMVP는 MyApplication에서 이미 초기화됨)
                lifecycleScope.launch {
                    // BeaconManager 초기화 및 비콘 로드 (무한 재시도)
                    try {
                        BeaconManager.init(applicationContext)
                        Log.d("MainActivity", "🔄 Starting beacon masters loading with infinite retry...")

                        // 무한 재시도로 비콘 마스터 로드 (성공할 때까지 계속)
                        BeaconManager.loadBeaconMastersUntilSuccess()

                        val beaconCount = BeaconManager.getRegisteredBeacons().size
                        Log.d("MainActivity", "✅ Beacons loaded successfully: $beaconCount beacons")
                    } catch (e: Exception) {
                        // 무한 재시도 함수는 성공할 때까지 반환하지 않으므로 이 블록은 거의 실행되지 않음
                        Log.e("MainActivity", "❌ Unexpected error loading beacons", e)
                    }
                }

                // MonitoringService 시작 (비콘과 독립적으로 실행 가능)
                startMonitoringService()
            }
        } else {
            if (!AuthManager.isInitialized()) {
                Log.w("MainActivity", "⚠️ AuthManager not initialized, skipping beacon load")
            } else {
                Log.w("MainActivity", "⚠️ User not logged in, skipping beacon load")
            }
        }

        setContent {
            WearApp()
        }
    }

    override fun onResume() {
        super<ComponentActivity>.onResume()
        // Activity가 다시 활성화될 때마다 권한 확인 후 재요청
        checkPermissionAndStartService()
    }

    override fun onDestroy() {
        super<ComponentActivity>.onDestroy()
        ProcessLifecycleOwner.get().lifecycle.removeObserver(this)
    }

    // 앱이 포그라운드로 전환될 때
    override fun onStart(owner: LifecycleOwner) {
        Log.d("MainActivity", "App moved to foreground")
        // WebSocket 재연결은 MessengerDashboard나 MessengerChat에서 개별적으로 처리
    }

    // 앱이 백그라운드로 전환될 때
    override fun onStop(owner: LifecycleOwner) {
        Log.d("MainActivity", "App moved to background - disconnecting WebSocket")
        // WebSocket 연결 종료하여 배터리 절약
        MessengerWebSocketManager.disconnect()
    }

    // 런처를 RequestMultiplePermissions로 변경
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            _isRequestingPermissions = false

            // 모든 권한이 허용되었으면 서비스 시작
            if (requiredPermissions.all {
                    ContextCompat.checkSelfPermission(
                        this, it
                    ) == PackageManager.PERMISSION_GRANTED
                }) {
                _isGranted = true
            }
        }

    private fun checkPermissionAndStartService() {
        // 허용되지 않은 권한만 모아서 요청

        Log.d("TRACE", "checkPermissionAndStartService")

        if (_isGranted) return

        if (_isRequestingPermissions) return

        val missing = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        Log.d("TRACE", "Missing permissions: ${missing.joinToString()}")

        if (missing.contains(Manifest.permission.BODY_SENSORS)) {
            Log.w("PERMISSION_CHECK", "BODY_SENSORS must be enabled in app settings")
            //openAppSettings()
            return
        }


        if (missing.isNotEmpty()) {
            _isRequestingPermissions = true   // ✅ launch 직전에 true
            requestPermissionLauncher.launch(missing.toTypedArray())
        }
        else
            _isGranted = true
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    private fun startMonitoringService() {
        try {
            val monitoringIntent = Intent(this, MonitoringService::class.java)
            startForegroundService(monitoringIntent)
            Log.d("MainActivity", "MonitoringService started (includes MQTT)")
        } catch (e: Exception) {
            Log.e("MainActivity", "Failed to start MonitoringService", e)
        }
    }

    /**
     * 배터리 최적화 예외 요청
     * Doze 모드에서도 BLE 비콘 스캔이 안정적으로 작동하도록 함
     */
    private fun requestBatteryOptimizationExemption() {
        try {
            val powerManager = getSystemService(POWER_SERVICE) as PowerManager
            val packageName = packageName

            // 이미 배터리 최적화에서 제외되어 있는지 확인
            if (!powerManager.isIgnoringBatteryOptimizations(packageName)) {
                Log.d("MainActivity", "🔋 Requesting battery optimization exemption for stable beacon scanning")

                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                }

                startActivity(intent)
            } else {
                Log.d("MainActivity", "✅ Battery optimization already disabled")
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "❌ Failed to request battery optimization exemption", e)
        }
    }
}

@Composable
fun WearApp() {
    val navController = rememberSwipeDismissableNavController()
    val authState by AuthManager.authState.collectAsState()

    // 토큰 상태에 따라 시작 화면 결정 (앱 시작 시 한 번만 계산, 이후 authState 변경에는 반응하지 않음)
    val startDestination = remember {
        when {
            authState.isLoggedIn -> "startup_check"  // 유효한 토큰이 있으면 프로필 상태 확인 화면으로
            else -> "auth"  // 토큰이 없거나 만료되면 로그인으로
        }
    }

    Log.d("wearapp", "Starting with destination: $startDestination, isLoggedIn: ${authState.isLoggedIn}")

    TigerWatchTheme {
        SwipeDismissableNavHost(
            navController = navController,
            startDestination = startDestination
        ) {
            // 앱 시작 시 프로필 상태 확인 (로그인 된 상태에서 앱 재시작 시)
            composable("startup_check") {
                StartupCheckScreen(navController)
            }
            composable("auth") {
                RegimentAndSoldierIdInputScreen(navController)
            }
            composable(
                "auth_password/{regiment}/{company}/{number}",
                arguments = listOf(
                    navArgument("regiment") { type = NavType.StringType },
                    navArgument("company") { type = NavType.StringType },
                    navArgument("number") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val regiment = backStackEntry.arguments?.getString("regiment") ?: ""
                val company = backStackEntry.arguments?.getString("company") ?: ""
                val number = backStackEntry.arguments?.getString("number") ?: ""
                PasswordInputScreen(navController, regiment, company, number)
            }
            composable("home") {
                HomeScreen(navController)
            }
            composable("sos") {
                SOSScreen()
            }
            // messenger
            composable("messenger_dashboard") {
                MessengerDashboardScreen(navController)
            }
            composable(
                "messenger_chat/{roomId}?memberIds={memberIds}",
                arguments = listOf(
                    navArgument("roomId") {
                        type = NavType.StringType
                    },
                    navArgument("memberIds") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val roomId = backStackEntry.arguments?.getString("roomId") ?: ""
                val memberIds = backStackEntry.arguments?.getString("memberIds")
                MessengerChatScreen(navController, roomId, memberIds)
            }
            composable(
                "messenger_input/{conversationId}",
                arguments = listOf(navArgument("conversationId") {
                    type = NavType.IntType
                })
            ) { backStackEntry ->
                val conversationId = backStackEntry.arguments?.getInt("conversationId") ?: 0
                MessengerInputScreen(navController, conversationId)
            }
            composable("messenger_select") {
                MessengerSelectScreen(navController)
            }
            composable(
                "messenger_quick_reply/{conversationId}",
                arguments = listOf(navArgument("conversationId") {
                    type = NavType.IntType
                })
            ) { backStackEntry ->
                val conversationId = backStackEntry.arguments?.getInt("conversationId") ?: 0
                MessengerQuickReplyScreen(navController, conversationId)
            }
            //medicalprofile
            composable("medicalprofile_surgery") {
                MedicalProfileSurgeryScreen(navController)
            }
            composable(
                route = "medicalprofile_hospitalvisit/{surgeryType}/{hospitalizationReason}/{surgeryReason}",
                arguments = listOf(
                    navArgument("surgeryType") { type = NavType.StringType },
                    navArgument("hospitalizationReason") { type = NavType.StringType },
                    navArgument("surgeryReason") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val surgeryType = backStackEntry.arguments?.getString("surgeryType") ?: "NONE"
                val hospitalizationReason = backStackEntry.arguments?.getString("hospitalizationReason") ?: ""
                val surgeryReason = backStackEntry.arguments?.getString("surgeryReason") ?: ""
                MedicalProfileHospitalVisitScreen(navController, surgeryType, hospitalizationReason, surgeryReason)
            }
            composable(
                route = "medicalprofile_allergy/{surgeryType}/{hospitalizationReason}/{surgeryReason}/{visitType}/{visitReason}",
                arguments = listOf(
                    navArgument("surgeryType") { type = NavType.StringType },
                    navArgument("hospitalizationReason") { type = NavType.StringType },
                    navArgument("surgeryReason") { type = NavType.StringType },
                    navArgument("visitType") { type = NavType.StringType },
                    navArgument("visitReason") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val surgeryType = backStackEntry.arguments?.getString("surgeryType") ?: "NONE"
                val hospitalizationReason = backStackEntry.arguments?.getString("hospitalizationReason") ?: "_"
                val surgeryReason = backStackEntry.arguments?.getString("surgeryReason") ?: "_"
                val visitType = backStackEntry.arguments?.getString("visitType") ?: "NONE"
                val visitReason = backStackEntry.arguments?.getString("visitReason") ?: "_"
                MedicalProfileAllergyScreen(navController, surgeryType, hospitalizationReason, surgeryReason, visitType, visitReason)
            }
            composable("medicalprofile_consent") {
                MedicalProfileConsentScreen(navController)
            }

            //interview
            composable("interview_dashboard") {
                InterviewDashboardScreen(navController)
            }
            composable("interview_reason") {
                InterviewReasonScreen(navController)
            }
            composable("interview_plans") {
                InterviewPlansScreen(navController)
            }
            composable("interview_requests") {
                InterviewRequestsScreen(navController)
            }

            //health
            composable("health_dashboard") {
                HealthDashboardScreen(navController)
            }
            composable(
                "health_timer?type={type}",
                arguments = listOf(navArgument("type") {
                    type = NavType.StringType
                    defaultValue = "running"
                })
            ) {
                HealthTimerScreen(navController, it)
            }
            composable(
                "health_result?type={type}&time={time}",
                arguments = listOf(
                    navArgument("type") {
                        type = NavType.StringType
                        defaultValue = "running"
                    },
                    navArgument("time") {
                        type = NavType.IntType
                        defaultValue = 0
                    }
                )
            ) {
                HealthResultScreen(navController, it)
            }

            //work
            composable("work_dashboard") {
                WorkDashboardScreen(navController)
            }
            composable("work_schedule") {
                WorkScheduleScreen(navController)
            }

            //meals
            composable("meals_dashboard") {
                MealsDashboardScreen(navController)
            }
            composable("meals_weekly") {
                MealsWeeklyScreen(navController)
            }

            //religion
            composable("religion_dashboard") {
                ReligionDashboardScreen(navController)
            }
            composable("religion_select") {
                ReligionSelectScreen(navController)
            }
            composable(
                "religion_confirm/{selectedReligion}",
                arguments = listOf(navArgument("selectedReligion") { type = NavType.StringType })
            ) { backStackEntry ->
                val selectedReligion = backStackEntry.arguments?.getString("selectedReligion") ?: "종교"
                ReligionConfirmScreen(navController, selectedReligion)
            }
            composable("religion_schedule") {
                ReligionScheduleScreen(navController)
            }

            // clinic
            composable("clinic_dashboard") {
                ClinicDashboardScreen(navController)
            }
            composable("clinic_selection") {
                ClinicSelectionScreen(navController)
            }
            composable(
                route = "clinic_symptom/{medicalKindId}",
                arguments = listOf(
                    navArgument("medicalKindId") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val medicalKindId = backStackEntry.arguments?.getInt("medicalKindId") ?: 0
                ClinicSymptomInputScreen(navController, medicalKindId)
            }

            //beacon
            composable("beacon_scan") {
                BeaconScanScreen()
            }

            // survey
            composable("survey_list") {
                SurveyListScreen(navController)
            }
            composable(
                "survey_detail/{surveyId}",
                arguments = listOf(navArgument("surveyId") {
                    type = NavType.IntType
                })
            ) { backStackEntry ->
                val surveyId = backStackEntry.arguments?.getInt("surveyId") ?: 0
                SurveyDetailScreen(navController, surveyId)
            }

            // monitoring
            composable("monitoring_dashboard") {
                MonitoringDashboardScreen(navController)
            }

            // training evaluation
            composable("training_evaluation_dashboard") {
                TrainingEvaluationDashboardScreen(navController)
            }

            // change password (임시)
            composable("change_password") {
                ChangePasswordScreen(navController)
            }
        }
    }
}

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun DefaultPreview() {
//    MedicalProfileGuideScreen()
}
