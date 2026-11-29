package com.hostelcare.presentation.common.components

import android.app.Activity
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

/**
 * Applies WindowManager.LayoutParams.FLAG_SECURE while this composable is in view so
 * screenshots, screen recording, and recent-apps thumbnails are blocked on sensitive screens
 * (Login and Profile).
 */
@Composable
fun SecureScreenEffect(enabled: Boolean = true) {
    val view = LocalView.current
    if (!enabled || view.isInEditMode) return

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val hadSecureFlag = window != null &&
            (window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0

        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        onDispose {
            if (!hadSecureFlag) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}
