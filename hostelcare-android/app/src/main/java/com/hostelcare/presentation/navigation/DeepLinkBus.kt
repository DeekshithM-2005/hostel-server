package com.hostelcare.presentation.navigation

import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds pending notification/URI deep links so MainActivity and NavGraph
 * can safely route users to complaint details on cold start or foreground taps.
 */
@Singleton
class DeepLinkBus @Inject constructor() {

    private val _pendingComplaintId = MutableStateFlow<String?>(null)
    val pendingComplaintId: StateFlow<String?> = _pendingComplaintId.asStateFlow()

    fun emitComplaintDeepLink(complaintId: String) {
        if (complaintId.isNotBlank()) {
            _pendingComplaintId.value = complaintId
        }
    }

    fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val fromUri = intent.data?.let { uri ->
            if (uri.scheme == "hostelcare" && uri.host == "complaints") {
                uri.lastPathSegment
            } else {
                null
            }
        }
        val fromExtra = intent.getStringExtra(EXTRA_COMPLAINT_ID)
        val targetId = fromUri?.takeIf { it.isNotBlank() } ?: fromExtra?.takeIf { it.isNotBlank() }
        if (targetId != null) {
            _pendingComplaintId.value = targetId
        }
    }

    fun consumeComplaintDeepLink() {
        _pendingComplaintId.value = null
    }

    companion object {
        const val EXTRA_COMPLAINT_ID = "complaintId"
        const val COMPLAINT_DEEP_LINK_BASE = "hostelcare://complaints"
    }
}
