package com.hostelcare.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hostelcare.MainActivity
import com.hostelcare.R
import com.hostelcare.presentation.navigation.DeepLinkBus
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {

    companion object {
        const val CHANNEL_ID_COMPLAINTS = "hostelcare_complaints"
        const val CHANNEL_ID_MESS = "hostelcare_mess"
        const val CHANNEL_ID_ESCALATIONS = "hostelcare_escalations"
    }

    init {
        createNotificationChannels()
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun createNotificationChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val complaintsChannel = NotificationChannel(
            CHANNEL_ID_COMPLAINTS,
            context.getString(R.string.channel_complaints_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_complaints_desc)
        }

        val messChannel = NotificationChannel(
            CHANNEL_ID_MESS,
            context.getString(R.string.channel_mess_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_mess_desc)
        }

        val escalationsChannel = NotificationChannel(
            CHANNEL_ID_ESCALATIONS,
            context.getString(R.string.channel_escalations_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_escalations_desc)
            enableVibration(true)
        }

        manager.createNotificationChannels(
            listOf(complaintsChannel, messChannel, escalationsChannel)
        )
    }

    fun resolveChannelForType(type: String?): String {
        return when (type?.uppercase()) {
            "ESCALATION", "ESCALATED" -> CHANNEL_ID_ESCALATIONS
            "MENU" -> CHANNEL_ID_MESS
            else -> CHANNEL_ID_COMPLAINTS
        }
    }

    fun showNotification(
        id: Int,
        channelId: String,
        title: String,
        message: String,
        complaintId: String? = null
    ) {
        if (!hasNotificationPermission()) {
            Timber.d("Skipping notification display because POST_NOTIFICATIONS is not granted")
            return
        }

        try {
            val intent = if (!complaintId.isNullOrBlank()) {
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("${DeepLinkBus.COMPLAINT_DEEP_LINK_BASE}/$complaintId"),
                    context,
                    MainActivity::class.java
                ).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(DeepLinkBus.EXTRA_COMPLAINT_ID, complaintId)
                }
            } else {
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val priority = if (channelId == CHANNEL_ID_ESCALATIONS) {
                NotificationCompat.PRIORITY_HIGH
            } else {
                NotificationCompat.PRIORITY_DEFAULT
            }

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(priority)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)

            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (e: SecurityException) {
            Timber.w(e, "Notification permission not granted")
        } catch (e: Exception) {
            Timber.e(e, "Error showing local notification")
        }
    }
}
