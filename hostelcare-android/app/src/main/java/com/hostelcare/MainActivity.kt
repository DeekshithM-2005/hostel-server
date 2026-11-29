package com.hostelcare

import android.content.Intent
import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.hostelcare.data.local.preferences.AppPreferences
import com.hostelcare.data.local.preferences.TokenStore
import com.hostelcare.data.local.preferences.UserAppSettings
import com.hostelcare.presentation.common.theme.HostelCareTheme
import com.hostelcare.presentation.common.theme.StatusEscalated
import com.hostelcare.presentation.common.theme.WarningLight
import com.hostelcare.presentation.navigation.DeepLinkBus
import com.hostelcare.presentation.navigation.NavGraph
import com.hostelcare.util.DeviceSecurityChecker
import com.hostelcare.util.DeviceSecurityStatus
import com.hostelcare.util.FcmTokenManager
import com.hostelcare.util.SessionTimeoutManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject lateinit var appPreferences: AppPreferences
    @Inject lateinit var deepLinkBus: DeepLinkBus
    @Inject lateinit var tokenStore: TokenStore
    @Inject lateinit var fcmTokenManager: FcmTokenManager
    @Inject lateinit var deviceSecurityChecker: DeviceSecurityChecker
    @Inject lateinit var sessionTimeoutManager: SessionTimeoutManager

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        deepLinkBus.handleIntent(intent)

        setContent {
            val settings by appPreferences.settingsFlow.collectAsStateWithLifecycle(
                initialValue = UserAppSettings()
            )
            val isLoggedIn by tokenStore.isLoggedIn.collectAsStateWithLifecycle()
            val sessionTimedOut by sessionTimeoutManager.sessionTimedOut.collectAsStateWithLifecycle()

            var securityStatus by remember { mutableStateOf<DeviceSecurityStatus?>(null) }
            var securityWarningDismissed by remember { mutableStateOf(false) }

            // Non-blocking background root & emulator integrity evaluation
            LaunchedEffect(Unit) {
                val status = withContext(Dispatchers.IO) {
                    deviceSecurityChecker.checkDevice()
                }
                if (status.hasRiskWarning) {
                    securityStatus = status
                }
            }

            // Sync FCM token when authenticated & monitor inactivity timeout
            LaunchedEffect(isLoggedIn) {
                if (isLoggedIn) {
                    sessionTimeoutManager.recordUserActivity()
                    fcmTokenManager.syncFcmToken()
                    while (true) {
                        delay(30_000L)
                        if (sessionTimeoutManager.checkAndEnforceTimeout()) {
                            break
                        }
                    }
                }
            }

            HostelCareTheme(
                themeMode = settings.themeMode,
                fontScaleMultiplier = settings.fontScale.scale
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NavGraph(
                        deepLinkBus = deepLinkBus,
                        tokenStore = tokenStore,
                        sessionTimeoutManager = sessionTimeoutManager
                    )

                    // Root / Emulator Security Warning Dialog
                    val activeRisk = securityStatus
                    if (activeRisk != null && activeRisk.hasRiskWarning && !securityWarningDismissed) {
                        AlertDialog(
                            onDismissRequest = { securityWarningDismissed = true },
                            icon = {
                                Icon(
                                    imageVector = if (activeRisk.isRooted) Icons.Default.Warning else Icons.Default.Security,
                                    contentDescription = null,
                                    tint = if (activeRisk.isRooted) StatusEscalated else WarningLight
                                )
                            },
                            title = {
                                Text(
                                    text = if (activeRisk.isRooted) {
                                        stringResource(R.string.security_root_title)
                                    } else {
                                        stringResource(R.string.security_emulator_title)
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (activeRisk.isRooted) {
                                            stringResource(R.string.security_root_message)
                                        } else {
                                            stringResource(R.string.security_emulator_message)
                                        }
                                    )
                                    if (activeRisk.reasons.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        activeRisk.reasons.forEach { reason ->
                                            Text(
                                                text = "• $reason",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { securityWarningDismissed = true }) {
                                    Text(stringResource(R.string.security_continue))
                                }
                            },
                            dismissButton = if (activeRisk.isRooted) {
                                {
                                    TextButton(onClick = { finishAffinity() }) {
                                        Text(
                                            text = stringResource(R.string.security_exit_app),
                                            color = StatusEscalated
                                        )
                                    }
                                }
                            } else {
                                null
                            }
                        )
                    }

                    // Session Timeout Alert Dialog
                    if (sessionTimedOut) {
                        AlertDialog(
                            onDismissRequest = { sessionTimeoutManager.consumeTimeoutNotice() },
                            title = {
                                Text(
                                    text = stringResource(R.string.session_timeout_title),
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Text(stringResource(R.string.session_timeout_message))
                            },
                            confirmButton = {
                                TextButton(onClick = { sessionTimeoutManager.consumeTimeoutNotice() }) {
                                    Text(stringResource(R.string.action_confirm))
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            sessionTimeoutManager.checkAndEnforceTimeout()
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev?.actionMasked == MotionEvent.ACTION_DOWN) {
            sessionTimeoutManager.recordUserActivity()
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkBus.handleIntent(intent)
    }
}
