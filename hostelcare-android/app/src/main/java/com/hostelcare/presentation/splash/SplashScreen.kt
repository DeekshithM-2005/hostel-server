package com.hostelcare.presentation.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.hostelcare.domain.model.Role
import com.hostelcare.presentation.auth.AuthViewModel
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcButtonVariant
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.SecondaryTeal
import com.hostelcare.presentation.navigation.RoleBasedNav
import com.hostelcare.presentation.navigation.Screen
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    viewModel: AuthViewModel,
    onNavigateToDashboard: (String) -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val context = LocalContext.current
    val scale = remember { Animatable(0.7f) }
    val alpha = remember { Animatable(0f) }
    var showBiometricUnlockPrompt by remember { mutableStateOf(false) }

    val hasSession = remember { viewModel.hasValidSession() }
    val isBiometricEnabled = remember { viewModel.isBiometricEnabled }
    val role = remember { viewModel.getCurrentRole() }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                )
            }
            launch {
                alpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 280)
                )
            }
        }

        delay(120L)

        if (hasSession) {
            if (isBiometricEnabled) {
                val activity = context as? FragmentActivity
                if (activity != null) {
                    viewModel.loginWithBiometrics(
                        activity = activity,
                        onSuccess = { authenticatedRole ->
                            onNavigateToDashboard(RoleBasedNav.getDashboardRoute(authenticatedRole))
                        }
                    )
                    showBiometricUnlockPrompt = true
                } else {
                    onNavigateToDashboard(RoleBasedNav.getDashboardRoute(role))
                }
            } else {
                onNavigateToDashboard(RoleBasedNav.getDashboardRoute(role))
            }
        } else {
            onNavigateToLogin()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        PrimaryBlue.copy(alpha = 0.08f),
                        SecondaryTeal.copy(alpha = 0.05f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(Dimens.SpacingLarge)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .scale(scale.value)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(PrimaryBlue, SecondaryTeal)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Apartment,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(52.dp)
                )
            }

            Spacer(modifier = Modifier.height(Dimens.SpacingLarge))

            Text(
                text = "HostelCare",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.alpha(alpha.value)
            )

            Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

            Text(
                text = "Smart Campus Living & Facility Management",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alpha(alpha.value)
            )

            Spacer(modifier = Modifier.height(Dimens.SpacingExtraLarge))

            if (showBiometricUnlockPrompt) {
                HcButton(
                    text = "Unlock with Biometrics",
                    onClick = {
                        (context as? FragmentActivity)?.let { activity ->
                            viewModel.loginWithBiometrics(
                                activity = activity,
                                onSuccess = { authenticatedRole ->
                                    onNavigateToDashboard(RoleBasedNav.getDashboardRoute(authenticatedRole))
                                }
                            )
                        }
                    },
                    variant = HcButtonVariant.PRIMARY,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = null
                        )
                    }
                )
                Spacer(modifier = Modifier.height(Dimens.SpacingMedium))
                HcButton(
                    text = "Sign in with another account",
                    onClick = onNavigateToLogin,
                    variant = HcButtonVariant.TEXT
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(32.dp)
                        .alpha(alpha.value),
                    strokeWidth = 2.5.dp,
                    color = PrimaryBlue
                )
            }
        }
    }
}
