package com.platformforge.tiger.service.monitoring

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.platformforge.tiger.MyApplication
import com.platformforge.tiger.R
import com.platformforge.tiger.data.model.push.*
import com.platformforge.tiger.presentation.MainActivity
import com.platformforge.tiger.utils.LogTags

/**
 * 알림 모니터
 *
 * 포그라운드 서비스 알림 및 푸시 알림 생성/업데이트
 * 배터리 최적화를 위해 1초 간격으로 배칭하여 업데이트
 */
class NotificationMonitor(
    private val context: Context
) {
    companion object {
        private const val TAG = LogTags.MONITORING_SERVICE
        const val NOTIFICATION_ID = 2
        private const val UPDATE_INTERVAL_MS = 1000L  // 1초 배칭
    }

    private val gson = Gson()
    private val handler = Handler(Looper.getMainLooper())

    // 배칭용 상태
    private var pendingUpdate: ForegroundNotificationData? = null
    private var isUpdateScheduled = false

    /**
     * 알림 데이터 클래스
     */
    data class ForegroundNotificationData(
        val watchId: String?,
        val location: String?,  // "비콘: XX" 또는 "GPS: XX, YY" 또는 "위치 수신 중..."
        val heartRate: Int,
        val configStatus: String? = null  // "[ADVERTISING] 10초" 또는 "[RUNNING_TEST] 5분 30초"
    )

    /**
     * 포그라운드 서비스 알림 생성
     */
    fun createForegroundNotification(data: ForegroundNotificationData): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "스마트육군 상황판"
        val watchIdText = "교번: ${data.watchId ?: "미등록"}"

        // 확장 시 표시할 텍스트
        val expandedLines = mutableListOf<String>()
        expandedLines.add(watchIdText)                           // 1. 교번
        expandedLines.add(data.location ?: "위치 수신 중...")     // 2. 위치
        expandedLines.add("HR: ${data.heartRate}bpm")            // 3. 심박수
        if (data.configStatus != null) {                         // 4. CONFIG 상태
            expandedLines.add(data.configStatus)
        }

        val contentText = expandedLines.joinToString("\n")

        return NotificationCompat.Builder(context, MyApplication.NOTIFICATION_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(watchIdText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    /**
     * 포그라운드 알림 업데이트 (배칭)
     * 센서 변경이 빈번하므로 1초 간격으로 배칭하여 업데이트
     */
    fun updateForegroundNotification(data: ForegroundNotificationData) {
        // 최신 데이터로 업데이트
        pendingUpdate = data

        // 이미 업데이트가 예약되어 있으면 스킵
        if (isUpdateScheduled) {
            return
        }

        // 업데이트 예약
        isUpdateScheduled = true
        handler.postDelayed({
            pendingUpdate?.let { latestData ->
                performUpdate(latestData)
            }
            isUpdateScheduled = false
            pendingUpdate = null
        }, UPDATE_INTERVAL_MS)
    }

    /**
     * 포그라운드 알림 즉시 업데이트
     * 서비스 시작/중지 등 중요한 상황에서 사용
     */
    fun updateForegroundNotificationImmediate(data: ForegroundNotificationData) {
        // 예약된 업데이트 취소
        if (isUpdateScheduled) {
            handler.removeCallbacksAndMessages(null)
            isUpdateScheduled = false
        }

        // 즉시 업데이트
        performUpdate(data)
        pendingUpdate = null
    }

    /**
     * 실제 알림 업데이트 수행
     */
    private fun performUpdate(data: ForegroundNotificationData) {
        try {
            val notification = createForegroundNotification(data)
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update notification", e)
        }
    }

    /**
     * 정리 작업 (서비스 종료 시 호출)
     */
    fun cleanup() {
        handler.removeCallbacksAndMessages(null)
        isUpdateScheduled = false
        pendingUpdate = null
    }

    /**
     * 비콘 로딩 상태 알림 생성
     */
    fun createBeaconLoadingNotification(
        watchId: String?,
        isLoading: Boolean,
        success: Boolean = false,
        count: Int = 0
    ): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "스마트육군 상황판"
        val watchIdText = "교번: ${watchId ?: "미등록"}"

        val beaconLoadingText = when {
            isLoading -> "[비콘 로딩 중...]"
            success -> "[비콘 ${count}개 등록]"
            else -> "[비콘 로드 실패]"
        }

        val expandedLines = mutableListOf<String>()
        expandedLines.add(watchIdText)
        expandedLines.add("위치 수신 중...")
        expandedLines.add("HR: 0bpm")
        expandedLines.add(beaconLoadingText)

        val contentText = expandedLines.joinToString("\n")

        return NotificationCompat.Builder(context, MyApplication.NOTIFICATION_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(watchIdText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    /**
     * 푸시 알림 생성
     */
    fun showPushNotification(
        title: String,
        content: String,
        priority: MessagePriority = MessagePriority.NORMAL,
        messageId: String? = null,
        sender: String? = null
    ) {
        val channelId = when (priority) {
            MessagePriority.CRITICAL -> MyApplication.NOTIFICATION_CHANNEL_CRITICAL
            MessagePriority.HIGH -> MyApplication.NOTIFICATION_CHANNEL_HIGH
            MessagePriority.NORMAL -> MyApplication.NOTIFICATION_CHANNEL_NORMAL
        }

        val notificationPriority = when (priority) {
            MessagePriority.CRITICAL -> NotificationCompat.PRIORITY_MAX
            MessagePriority.HIGH -> NotificationCompat.PRIORITY_HIGH
            MessagePriority.NORMAL -> NotificationCompat.PRIORITY_DEFAULT
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setAutoCancel(true)
            .setPriority(notificationPriority)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))

        sender?.let {
            builder.setSubText(it)
        }

        if (priority == MessagePriority.CRITICAL) {
            builder.setVibrate(longArrayOf(0, 500, 200, 500))
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val notificationId = messageId?.hashCode() ?: System.currentTimeMillis().toInt()
        manager.notify(notificationId, builder.build())
    }

    /**
     * 다이얼로그 표시 (앱이 포그라운드일 때)
     */
    fun showMessageDialog(payload: JsonObject) {
        try {
            val currentActivity = MyApplication.currentActivity
            if (currentActivity == null) {
                Log.d(TAG, "No current activity - skipping dialog display")
                return
            }

            val (title, content, sender) = extractMessageInfo(payload)

            Handler(Looper.getMainLooper()).post {
                try {
                    val dialogBuilder = android.app.AlertDialog.Builder(currentActivity)
                        .setTitle(title)
                        .setMessage(if (sender != null) "발신: $sender\n\n$content" else content)
                        .setPositiveButton("확인") { dialog, _ ->
                            dialog.dismiss()
                        }
                        .setCancelable(true)

                    dialogBuilder.create().show()
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to show dialog", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error showing message dialog", e)
        }
    }

    /**
     * 메시지 페이로드에서 제목, 내용, 발신자 정보 추출
     */
    private fun extractMessageInfo(payload: JsonObject): Triple<String, String, String?> {
        var title = "알림"
        var content = ""
        var sender: String? = null

        try {
            if (payload.has("type")) {
                when (payload.get("type").asString) {
                    "chat" -> {
                        val message = gson.fromJson(payload, ChatMessage::class.java)
                        title = message.title
                        content = message.content
                        sender = message.sender
                    }
                    "general" -> {
                        val message = gson.fromJson(payload, GeneralMessage::class.java)
                        title = message.title
                        content = message.content
                        sender = message.sender
                    }
                    "interview" -> {
                        val message = gson.fromJson(payload, InterviewMessage::class.java)
                        title = message.title
                        content = if (message.location != null) {
                            "${message.content}\n장소: ${message.location}"
                        } else {
                            message.content
                        }
                        sender = message.sender
                    }
                    "emergency" -> {
                        val message = gson.fromJson(payload, EmergencyMessage::class.java)
                        title = message.title
                        content = if (message.location != null) {
                            "${message.content}\n집합장소: ${message.location}"
                        } else {
                            message.content
                        }
                        sender = message.sender
                    }
                    "duty_assignment" -> {
                        val message = gson.fromJson(payload, DutyAssignmentMessage::class.java)
                        title = message.title
                        content = message.content
                        sender = message.sender
                    }
                    else -> {
                        title = payload.get("title")?.asString ?: "알림"
                        content = payload.get("content")?.asString ?: payload.toString()
                        sender = payload.get("sender")?.asString
                    }
                }
            } else {
                title = payload.get("title")?.asString ?: "알림"
                content = payload.get("content")?.asString ?: payload.toString()
                sender = payload.get("sender")?.asString
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error extracting message info", e)
            title = "알림"
            content = payload.toString()
        }

        return Triple(title, content, sender)
    }

    /**
     * 통합 푸시 알림 - CONFIG를 제외한 모든 메시지에 대해 동일한 알림 생성
     */
    fun showUnifiedPushNotification(payload: JsonObject) {
        try {
            val (title, content, sender) = extractMessageInfo(payload)
            val messageId = payload.get("messageId")?.asString

            val finalContent = if (sender != null) {
                "발신: $sender\n\n$content"
            } else {
                content
            }

            showPushNotification(
                title = title,
                content = finalContent,
                priority = MessagePriority.CRITICAL,
                messageId = messageId,
                sender = sender
            )

            Log.d(TAG, "Unified push notification shown: title=$title, sender=$sender")
        } catch (e: Exception) {
            Log.e(TAG, "Error showing unified push notification", e)
        }
    }

    /**
     * JSON이 아닌 메시지에 대한 기본 알림
     */
    fun showGenericNotification(topic: String, message: String) {
        try {
            showPushNotification(
                title = "메시지 수신",
                content = "토픽: $topic\n\n$message",
                priority = MessagePriority.CRITICAL,
                messageId = null,
                sender = null
            )
            Log.d(TAG, "Generic notification shown for topic: $topic")
        } catch (e: Exception) {
            Log.e(TAG, "Error showing generic notification", e)
        }
    }
}
