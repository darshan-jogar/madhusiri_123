package com.madhusiri.app.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.madhusiri.app.R
import com.madhusiri.app.data.repository.MadhuSiriRepository
import com.madhusiri.app.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MadhuSiriMessagingService : FirebaseMessagingService() {
    private val repository = MadhuSiriRepository()

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val title = remoteMessage.notification?.title ?: remoteMessage.data["title"] ?: "ಮಧು ಸಿರಿ"
        val body = remoteMessage.notification?.body ?: remoteMessage.data["body"] ?: ""
        val type = remoteMessage.data["type"] ?: "general"

        showNotification(title, body, type)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = try { FirebaseAuth.getInstance().currentUser?.uid } catch (_: Exception) { null }
        if (!uid.isNullOrBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                repository.updateFcmToken(uid, token)
            }
        }
    }

    private fun showNotification(title: String, body: String, type: String) {
        val channelId = when (type) {
            "spray_alert" -> CHANNEL_SPRAY_ALERT
            else -> CHANNEL_GENERAL
        }

        createNotificationChannels()

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notifColor = if (type == "spray_alert")
            getColor(R.color.alert_red)
        else
            getColor(R.color.honey_primary)

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_bee_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (type == "spray_alert") NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setColor(notifColor)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVibrate(if (type == "spray_alert") longArrayOf(0, 500, 200, 500) else longArrayOf(0, 250))
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Spray Alert Channel (High Priority)
            val sprayChannel = NotificationChannel(
                CHANNEL_SPRAY_ALERT,
                "ಸಿಂಪಡಣೆ ಎಚ್ಚರಿಕೆ",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "ಕೀಟನಾಶಕ ಸಿಂಪಡಣೆ ಎಚ್ಚರಿಕೆಗಳು"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
            }

            // General Channel
            val generalChannel = NotificationChannel(
                CHANNEL_GENERAL,
                "ಸಾಮಾನ್ಯ ಅಧಿಸೂಚನೆ",
                NotificationManager.IMPORTANCE_DEFAULT
            )

            manager.createNotificationChannel(sprayChannel)
            manager.createNotificationChannel(generalChannel)
        }
    }

    companion object {
        const val CHANNEL_SPRAY_ALERT = "spray_alert_channel"
        const val CHANNEL_GENERAL = "general_channel"
    }
}
