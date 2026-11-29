package com.hostelcare.presentation.showcase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.Priority
import com.hostelcare.presentation.common.components.EmptyState
import com.hostelcare.presentation.common.components.ErrorState
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcButtonVariant
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.HcTextField
import com.hostelcare.presentation.common.components.HcTopAppBar
import com.hostelcare.presentation.common.components.InlineLoading
import com.hostelcare.presentation.common.components.PriorityBadge
import com.hostelcare.presentation.common.components.StatusChip
import com.hostelcare.presentation.common.theme.Dimens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComponentShowcaseScreen(
    onNavigateBack: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorInput by remember { mutableStateOf("invalid-text") }
    var isLoadingBtn by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            HcTopAppBar(
                title = "HostelCare UI System",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(Dimens.SpacingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingLarge)
        ) {
            // Glassmorphism Cards Section
            Text(
                text = "1. Light Glassmorphism Cards",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            HcGlassCard {
                Text(
                    text = "Room Issue #204",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(Dimens.SpacingExtraSmall))
                Text(
                    text = "Ceiling fan regulator not working in Block B Room 302",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(Dimens.SpacingMedium))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusChip(status = ComplaintStatus.IN_PROGRESS)
                    PriorityBadge(priority = Priority.HIGH)
                }
            }

            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.5f))

            // Status Chips Section
            Text(
                text = "2. Complaint Status Chips",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
            ) {
                ComplaintStatus.entries.forEach { status ->
                    StatusChip(status = status)
                }
            }

            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.5f))

            // Priority Badges Section
            Text(
                text = "3. Priority Badges",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
            ) {
                Priority.entries.forEach { priority ->
                    PriorityBadge(priority = priority)
                }
            }

            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.5f))

            // Text Fields Section
            Text(
                text = "4. Form Text Fields & Validation",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            HcTextField(
                value = email,
                onValueChange = { email = it },
                label = "College Email",
                placeholder = "student@college.edu",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Email,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                helperText = "Must end with @college.edu"
            )

            HcTextField(
                value = password,
                onValueChange = { password = it },
                label = "Password",
                placeholder = "••••••••",
                isPassword = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )

            HcTextField(
                value = errorInput,
                onValueChange = { errorInput = it },
                label = "Validation Error Field",
                errorMessage = "This field contains an invalid format"
            )

            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.5f))

            // Buttons Section
            Text(
                text = "5. Buttons & States",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            HcButton(
                text = "Primary Button",
                onClick = { isLoadingBtn = !isLoadingBtn },
                variant = HcButtonVariant.PRIMARY,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null
                    )
                }
            )

            HcButton(
                text = "Secondary Button",
                onClick = {},
                variant = HcButtonVariant.SECONDARY
            )

            HcButton(
                text = "Outlined Button",
                onClick = {},
                variant = HcButtonVariant.OUTLINED
            )

            HcButton(
                text = "Danger / Reject Button",
                onClick = {},
                variant = HcButtonVariant.DANGER
            )

            HcButton(
                text = "Loading State Button",
                onClick = {},
                isLoading = true
            )

            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.5f))

            // Inline Loading, Error & Empty States
            Text(
                text = "6. Feedback States",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            HcGlassCard {
                Text(
                    text = "Inline Loading State",
                    style = MaterialTheme.typography.titleSmall
                )
                InlineLoading(message = "Synchronizing complaints with server...")
            }

            HcGlassCard {
                ErrorState(
                    title = "Failed to load meal menu",
                    message = "Could not connect to the hostel server. Please check your network.",
                    onRetry = {},
                    isFullScreen = false
                )
            }

            HcGlassCard {
                EmptyState(
                    title = "No complaints found",
                    description = "You haven't filed any room or mess complaints yet.",
                    actionText = "File Complaint",
                    onActionClick = {},
                    isFullScreen = false
                )
            }

            Spacer(modifier = Modifier.height(Dimens.SpacingHuge))
        }
    }
}
