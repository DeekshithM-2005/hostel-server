package com.hostelcare.presentation.auth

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
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
fun RegisterScreen(
    viewModel: AuthViewModel,
    onNavigateToVerifyOtp: (String) -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val rateLimitSeconds by viewModel.rateLimitSeconds.collectAsStateWithLifecycle()

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var roomNumber by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var termsAccepted by remember { mutableStateOf(false) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is AuthUiState.Success -> {
                viewModel.resetState()
                onNavigateToVerifyOtp(email.trim())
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
                title = "Create Account",
                canNavigateBack = true,
                onNavigateBack = onNavigateToLogin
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
                    .padding(horizontal = Dimens.SpacingLarge, vertical = Dimens.SpacingMedium)
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Rate limit banner
                RateLimitCountdownBanner(
                    secondsRemaining = rateLimitSeconds,
                    modifier = Modifier.padding(bottom = Dimens.SpacingMedium)
                )

                HcGlassCard {
                    Text(
                        text = "Student Registration",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
                    Text(
                        text = "Join your hostel community using your official college email address",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    // Full Name
                    HcTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError != null) nameError = null
                        },
                        label = "Full Name",
                        placeholder = "e.g. John Doe",
                        errorMessage = nameError,
                        leadingIcon = {
                            Icon(Icons.Outlined.Person, contentDescription = null, tint = PrimaryBlue)
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    // College Email
                    HcTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            if (emailError != null) emailError = null
                        },
                        label = "College Email",
                        placeholder = "student@college.edu",
                        errorMessage = emailError,
                        helperText = "Must end with @college.edu",
                        leadingIcon = {
                            Icon(Icons.Outlined.Email, contentDescription = null, tint = PrimaryBlue)
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    // Room Number (Optional)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                    ) {
                        HcTextField(
                            value = roomNumber,
                            onValueChange = { roomNumber = it },
                            label = "Room Number (Opt)",
                            placeholder = "e.g. B-302",
                            modifier = Modifier.weight(1f),
                            leadingIcon = {
                                Icon(Icons.Outlined.Home, contentDescription = null, tint = PrimaryBlue)
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) })
                        )

                        HcTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = "Phone (Opt)",
                            placeholder = "9876543210",
                            modifier = Modifier.weight(1f),
                            leadingIcon = {
                                Icon(Icons.Outlined.Phone, contentDescription = null, tint = PrimaryBlue)
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                        )
                    }

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    // Password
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

                    // Confirm Password
                    HcTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            if (confirmPasswordError != null) confirmPasswordError = null
                        },
                        label = "Confirm Password",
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

                    Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

                    // Terms Checkbox
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { termsAccepted = !termsAccepted },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = termsAccepted,
                            onCheckedChange = { termsAccepted = it },
                            colors = CheckboxDefaults.colors(checkedColor = PrimaryBlue)
                        )
                        Text(
                            text = "I accept the hostel rules & code of conduct",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    // Submit Button
                    HcButton(
                        text = "Create Account & Send OTP",
                        onClick = {
                            focusManager.clearFocus()
                            val nValid = Validators.validateName(name)
                            val eValid = Validators.validateCollegeEmail(email)
                            val pValid = Validators.validatePassword(password)
                            val cpValid = Validators.validateConfirmPassword(password, confirmPassword)

                            nameError = nValid.errorMessage
                            emailError = eValid.errorMessage
                            passwordError = pValid.errorMessage
                            confirmPasswordError = cpValid.errorMessage

                            if (!termsAccepted) {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                // Show snackbar to accept terms
                                return@HcButton
                            }

                            if (nValid.isValid && eValid.isValid && pValid.isValid && cpValid.isValid) {
                                viewModel.register(name, email, password, phone, roomNumber)
                            }
                        },
                        isLoading = uiState is AuthUiState.Loading,
                        enabled = rateLimitSeconds == 0
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.SpacingLarge))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Already registered? ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Sign In",
                        style = MaterialTheme.typography.labelLarge,
                        color = PrimaryBlue,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onNavigateToLogin() }
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.SpacingLarge))
            }
        }
    }
}
