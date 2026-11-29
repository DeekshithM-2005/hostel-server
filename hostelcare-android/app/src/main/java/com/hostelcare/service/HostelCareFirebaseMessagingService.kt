package com.hostelcare.service

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.hostelcare.data.local.preferences.AppPreferences
import com.hostelcare.data.local.preferences.TokenStore
import com.hostelcare.util.FcmTokenManager
import com.hostelcare.util.NotificationHelper
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Handles incoming Firebase Cloud Messaging push notifications and token rotations.
 * Extracts `complaintId` and `type` payloads to display deep-link notifications directly to ticket detail.
 */
class HostelCareFirebaseMessagingService : FirebaseMessagingService() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface FcmServiceEntryPoint {
        fun notificationHelper(): NotificationHelper
        fun fcmTokenManager(): FcmTokenManager
        fun appPreferences(): AppPreferences
        fun tokenStore(): TokenStore
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val entryPoint: FcmServiceEntryPoint by lazy {
        EntryPointAccessors.fromApplication(applicationContext, FcmServiceEntryPoint::class.java)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Timber.d("FCM onNewToken received")
        serviceScope.launch {
            entryPoint.fcmTokenManager().handleRefreshedToken(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val title = message.notification?.title ?: data["title"] ?: "HostelCare Update"
        val body = message.notification?.body ?: data["body"] ?: "Tap to view details"
        val complaintId = data["complaintId"]
        val type = data["type"]

        Timber.d("FCM message received: type=$type complaintId=$complaintId")

        serviceScope.launch {
            if (!entryPoint.appPreferences().isPushEnabled()) {
                Timber.d("Suppressing FCM notification because push alerts are disabled in Settings")
                return@launch
            }
            if (entryPoint.tokenStore().getAccessToken().isNullOrBlank()) {
                Timber.d("Suppressing FCM notification because user is signed out")
                return@launch
            }

            val helper = entryPoint.notificationHelper()
            val channelId = helper.resolveChannelForType(type)
            val notificationId = (complaintId?.hashCode() ?: System.currentTimeMillis().toInt())
            helper.showNotification(
                id = notificationId,
                channelId = channelId,
                title = title,
                message = body,
                complaintId = complaintId
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
