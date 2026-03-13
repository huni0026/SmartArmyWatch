package com.platformforge.tiger.receiver

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.platformforge.tiger.manager.MqttManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 긴급 알림 확인 처리 BroadcastReceiver
 */
class AcknowledgeReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "AcknowledgeReceiver"
        private const val ACK_TOPIC_PREFIX = "smartarmy/ack"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "ACTION_ACK_EMERGENCY") {
            val messageId = intent.getStringExtra("messageId")
            if (messageId != null) {
                handleAcknowledge(context, messageId)
            } else {
                Log.w(TAG, "messageId is null in ACK intent")
            }
        }
    }

    private fun handleAcknowledge(context: Context, messageId: String) {
        Log.d(TAG, "User acknowledged emergency message: $messageId")

        // 알림 제거
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(messageId.hashCode())

        // MQTT로 ACK 메시지 전송
        sendAcknowledgeToServer(messageId)
    }

    private fun sendAcknowledgeToServer(messageId: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val topic = "$ACK_TOPIC_PREFIX/$messageId"
                val payload = """
                    {
                        "messageId": "$messageId",
                        "acknowledgedAt": "${System.currentTimeMillis()}",
                        "status": "acknowledged"
                    }
                """.trimIndent()

                MqttManager.publish(topic, payload)
                Log.d(TAG, "ACK sent to server: messageId=$messageId")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send ACK to server", e)
            }
        }
    }
}
