package com.hostelcare.presentation.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hostelcare.domain.model.Role
import com.hostelcare.presentation.auth.components.RateLimitCountdownBanner
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcButtonVariant
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.HcTextField
import com.hostelcare.presentation.common.components.SecureScreenEffect
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.SecondaryTeal
import com.hostelcare.presentation.navigation.RoleBasedNav
import com.hostelcare.util.BiometricAuthManager
import com.hostelcare.util.Validators

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateToDashboard: (String) -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    SecureScreenEffect()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val rateLimitSeconds by viewModel.rateLimitSeconds.collectAsStateWithLifecycle()

    var email by remember { mutableStateOf(viewModel.rememberedEmail ?: "") }
    var password by remember { mutableStateOf("") }
    var rememberEmail by remember { mutableStateOf(true) }
    var enableBiometric by remember { mutableStateOf(viewModel.isBiometricEnabled) }

    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    val isBiometricAvailable = remember { BiometricAuthManager.isBiometricAvailable(context) }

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
                            PrimaryBlue.copy(alpha = 0.05f),
                            SecondaryTeal.copy(alpha = 0.03f)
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
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Apartment,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                    Text(
                        text = "HostelCare",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

                Text(
                    text = "Sign in with your university account",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(Dimens.SpacingLarge))

                // Rate limit countdown banner if active
                RateLimitCountdownBanner(
                    secondsRemaining = rateLimitSeconds,
                    modifier = Modifier.padding(bottom = Dimens.SpacingMedium)
                )

                // Login Form Card
                HcGlassCard {
                    Text(
                        text = "Welcome Back",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    // Email input
                    HcTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            if (emailError != null) emailError = null
                        },
                        label = "College Email",
                        placeholder = "student@college.edu",
                        errorMessage = emailError,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Email,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        )
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    // Password input
                    HcTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (passwordError != null) passwordError = null
                        },
                        label = "Password",
                        placeholder = "••••••••",
                        isPassword = true,
                        errorMessage = passwordError,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                val emailValidation = Validators.validateCollegeEmail(email)
                                val passValidation = Validators.validatePassword(password)
                                emailError = emailValidation.errorMessage
                                passwordError = passValidation.errorMessage
                                if (emailValidation.isValid && passValidation.isValid) {
                                    viewModel.login(email, password, rememberEmail, enableBiometric)
                                }
                            }
                        )
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

                    // Remember me and Forgot Password
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { rememberEmail = !rememberEmail }
                        ) {
                            Checkbox(
                                checked = rememberEmail,
                                onCheckedChange = { rememberEmail = it },
                                colors = CheckboxDefaults.colors(checkedColor = PrimaryBlue)
                            )
                            Text(
                                text = "Remember email",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = "Forgot password?",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onNavigateToForgotPassword() }
                        )
                    }

                    // Biometric Option if available
                    if (isBiometricAvailable) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = Dimens.SpacingSmall),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Fingerprint,
                                    contentDescription = null,
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                                Text(
                                    text = "Enable Biometric Login",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Switch(
                                checked = enableBiometric,
                                onCheckedChange = {
                                    enableBiometric = it
                                    viewModel.setBiometricPreference(it)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PrimaryBlue,
                                    checkedTrackColor = PrimaryBlue.copy(alpha = 0.3f)
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    // Login Button & Biometric Quick Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HcButton(
                            text = "Sign In",
                            onClick = {
                                focusManager.clearFocus()
                                val emailValidation = Validators.validateCollegeEmail(email)
                                val passValidation = Validators.validatePassword(password)
                                emailError = emailValidation.errorMessage
                                passwordError = passValidation.errorMessage

                                if (emailValidation.isValid && passValidation.isValid) {
                                    viewModel.login(email, password, rememberEmail, enableBiometric)
                                }
                            },
                            isLoading = uiState is AuthUiState.Loading,
                            enabled = rateLimitSeconds == 0,
                            modifier = Modifier.weight(1f)
                        )

                        if (isBiometricAvailable && viewModel.isBiometricEnabled) {
                            Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                            IconButton(
                                onClick = {
                                    (context as? FragmentActivity)?.let { activity ->
                                        viewModel.loginWithBiometrics(
                                            activity = activity,
                                            onSuccess = { role ->
                                                onNavigateToDashboard(RoleBasedNav.getDashboardRoute(role))
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .size(Dimens.ButtonHeight)
                                    .background(PrimaryBlue.copy(alpha = 0.1f), MaterialTheme.shapes.medium)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Fingerprint,
                                    contentDescription = "Sign in with Biometrics",
                                    tint = PrimaryBlue
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.SpacingLarge))

                // Navigation to Register
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Don't have an account? ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Register",
                        style = MaterialTheme.typography.labelLarge,
                        color = PrimaryBlue,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onNavigateToRegister() }
                    )
                }
            }
        }
    }
}
