package com.hostelcare.presentation.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hostelcare.presentation.auth.components.RateLimitCountdownBanner
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.HcTextField
import com.hostelcare.presentation.common.components.HcTopAppBar
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.SecondaryTeal
import com.hostelcare.util.Validators

@Composable
fun ResetPasswordScreen(
    email: String,
    viewModel: AuthViewModel,
    onNavigateToLogin: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val rateLimitSeconds by viewModel.rateLimitSeconds.collectAsStateWithLifecycle()

    var userEmail by remember { mutableStateOf(email) }
    var otp by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var otpError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is AuthUiState.Success -> {
                viewModel.resetState()
                onNavigateToLogin()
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
                title = "Set New Password",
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
                    Text(
                        text = "Create New Password",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
                    Text(
                        text = "Enter the 6-digit reset code received on $email along with your new password.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpacingLarge))

                    // OTP field
                    HcTextField(
                        value = otp,
                        onValueChange = {
                            if (it.length <= 6) {
                                otp = it
                                if (otpError != null) otpError = null
                            }
                        },
                        label = "6-Digit Reset Code",
                        placeholder = "123456",
                        errorMessage = otpError,
                        leadingIcon = {
                            Icon(Icons.Outlined.Key, contentDescription = null, tint = PrimaryBlue)
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    // New Password field
                    HcTextField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            if (passwordError != null) passwordError = null
                        },
                        label = "New Password",
                        placeholder = "••••••••",
                        isPassword = true,
                        errorMessage = passwordError,
                        helperText = "Min 8 chars, uppercase, lowercase & number",
                        leadingIcon = {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = PrimaryBlue)
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    // Confirm New Password field
                    HcTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            if (confirmPasswordError != null) confirmPasswordError = null
                        },
                        label = "Confirm New Password",
                        placeholder = "••••••••",
                        isPassword = true,
                        errorMessage = confirmPasswordError,
                        leadingIcon = {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = PrimaryBlue)
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpacingLarge))

                    HcButton(
                        text = "Reset Password & Login",
                        onClick = {
                            focusManager.clearFocus()
                            val oValid = Validators.validateOtp(otp)
                            val pValid = Validators.validatePassword(newPassword)
                            val cpValid = Validators.validateConfirmPassword(newPassword, confirmPassword)

                            otpError = oValid.errorMessage
                            passwordError = pValid.errorMessage
                            confirmPasswordError = cpValid.errorMessage

                            if (oValid.isValid && pValid.isValid && cpValid.isValid) {
                                viewModel.resetPassword(userEmail, otp, newPassword)
                            }
                        },
                        isLoading = uiState is AuthUiState.Loading,
                        enabled = rateLimitSeconds == 0
                    )
                }
            }
        }
    }
}
