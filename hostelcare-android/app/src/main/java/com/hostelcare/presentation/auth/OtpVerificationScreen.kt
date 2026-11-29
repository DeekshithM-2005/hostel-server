package com.hostelcare.presentation.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hostelcare.presentation.auth.components.RateLimitCountdownBanner
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcButtonVariant
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.HcTopAppBar
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.SecondaryTeal
import com.hostelcare.presentation.navigation.RoleBasedNav
import com.hostelcare.util.Validators
import kotlinx.coroutines.delay

@Composable
fun OtpVerificationScreen(
    email: String,
    viewModel: AuthViewModel,
    onNavigateToDashboard: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val rateLimitSeconds by viewModel.rateLimitSeconds.collectAsStateWithLifecycle()

    var otp by remember { mutableStateOf("") }
    var otpError by remember { mutableStateOf<String?>(null) }
    var resendTimer by remember { mutableIntStateOf(60) }

    LaunchedEffect(Unit) {
        while (resendTimer > 0) {
            delay(1000L)
            resendTimer--
        }
    }

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is AuthUiState.Success -> {
                val route = RoleBasedNav.getDashboardRoute(state.role)
                onNavigateToDashboard(route)
            }
            is AuthUiState.Error -> {
                if (!state.isRateLimit) {
                    snackbarHostState.showSnackbar(state.message)
                }
            }
            else -> Unit
        }
    }

    Scaffold(
        topBar = {
            HcTopAppBar(
                title = "Verification",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            PrimaryBlue.copy(alpha = 0.04f),
                            SecondaryTeal.copy(alpha = 0.02f)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.SpacingLarge, vertical = Dimens.SpacingLarge)
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Rate limit banner
                RateLimitCountdownBanner(
                    secondsRemaining = rateLimitSeconds,
                    modifier = Modifier.padding(bottom = Dimens.SpacingMedium)
                )

                HcGlassCard {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(PrimaryBlue.copy(alpha = 0.1f))
                            .align(Alignment.CenterHorizontally),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mail,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    Text(
                        text = "Verify Your Email",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

                    Text(
                        text = "We sent a 6-digit verification code to:\n$email",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpacingLarge))

                    // 6-digit OTP Box Visualizer
                    BasicTextField(
                        value = otp,
                        onValueChange = {
                            if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                                otp = it
                                otpError = null
                                if (it.length == 6) {
                                    focusManager.clearFocus()
                                    viewModel.verifyOtp(email, it)
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                val validation = Validators.validateOtp(otp)
                                otpError = validation.errorMessage
                                if (validation.isValid) {
                                    viewModel.verifyOtp(email, otp)
                                }
                            }
                        ),
                        decorationBox = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                for (i in 0 until 6) {
                                    val digit = otp.getOrNull(i)?.toString() ?: ""
                                    val isFocused = otp.length == i

                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(
                                                width = if (isFocused) 2.dp else 1.dp,
                                                color = when {
                                                    otpError != null -> MaterialTheme.colorScheme.error
                                                    isFocused -> PrimaryBlue
                                                    digit.isNotEmpty() -> PrimaryBlue.copy(alpha = 0.5f)
                                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                                },
                                                shape = RoundedCornerShape(10.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = digit,
                                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    )

                    if (otpError != null) {
                        Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
                        Text(
                            text = otpError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(Dimens.SpacingLarge))

                    // Verify Button
                    HcButton(
                        text = "Verify Code",
                        onClick = {
                            focusManager.clearFocus()
                            val validation = Validators.validateOtp(otp)
                            otpError = validation.errorMessage
                            if (validation.isValid) {
                                viewModel.verifyOtp(email, otp)
                            }
                        },
                        isLoading = uiState is AuthUiState.Loading,
                        enabled = rateLimitSeconds == 0 && otp.length == 6
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    // Resend Timer Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (resendTimer > 0) {
                            Text(
                                text = "Resend code in ${resendTimer}s",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "Didn't receive the code? ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Resend OTP",
                                style = MaterialTheme.typography.labelMedium,
                                color = PrimaryBlue,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable {
                                    resendTimer = 60
                                    viewModel.resendOtp(email)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
