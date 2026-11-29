package com.hostelcare.presentation.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hostelcare.R
import com.hostelcare.domain.model.AdminUser
import com.hostelcare.domain.model.Role
import com.hostelcare.presentation.common.components.EmptyState
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcButtonVariant
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.Shapes
import com.hostelcare.presentation.common.theme.StatusEscalated
import com.hostelcare.presentation.common.theme.StatusResolved

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminUsersTab(
    uiState: AdminUiState,
    onRefresh: () -> Unit,
    onRoleFilterChange: (Role?) -> Unit,
    onActiveFilterChange: (Boolean?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleUserStatus: (AdminUser) -> Unit
) {
    var pendingDeactivationUser by remember { mutableStateOf<AdminUser?>(null) }

    PullToRefreshBox(
        isRefreshing = uiState.isLoadingUsers,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Dimens.SpacingMedium)
        ) {
            Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

            OutlinedTextField(
                value = uiState.userSearchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text(stringResource(R.string.admin_users_search_hint)) },
                singleLine = true,
                shape = Shapes.medium,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PrimaryBlue) },
                trailingIcon = {
                    if (uiState.userSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_clear_search)
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

            // Role filter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
            ) {
                FilterChip(
                    selected = uiState.selectedRoleFilter == null,
                    onClick = { onRoleFilterChange(null) },
                    label = { Text("All Roles (${uiState.users.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PrimaryBlue.copy(alpha = 0.16f),
                        selectedLabelColor = PrimaryBlue
                    )
                )
                Role.entries.forEach { role ->
                    FilterChip(
                        selected = uiState.selectedRoleFilter == role,
                        onClick = {
                            onRoleFilterChange(if (uiState.selectedRoleFilter == role) null else role)
                        },
                        label = { Text(role.name.replace("_", " ")) }
                    )
                }
            }

            // Active status filter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Dimens.SpacingSmall),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
            ) {
                FilterChip(
                    selected = uiState.selectedActiveFilter == null,
                    onClick = { onActiveFilterChange(null) },
                    label = { Text("All Accounts") }
                )
                FilterChip(
                    selected = uiState.selectedActiveFilter == true,
                    onClick = { onActiveFilterChange(true) },
                    label = { Text("Active") }
                )
                FilterChip(
                    selected = uiState.selectedActiveFilter == false,
                    onClick = { onActiveFilterChange(false) },
                    label = { Text("Suspended") }
                )
            }

            if (uiState.filteredUsers.isEmpty() && !uiState.isLoadingUsers) {
                EmptyState(
                    title = "No Users Found",
                    description = stringResource(R.string.admin_users_empty),
                    isFullScreen = false,
                    modifier = Modifier.padding(vertical = Dimens.SpacingExtraLarge)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                ) {
                    items(uiState.filteredUsers, key = { it.id }) { user ->
                        AdminUserRowCard(
                            user = user,
                            modifier = Modifier.animateItem(),
                            onToggleStatus = {
                                if (user.isActive) {
                                    pendingDeactivationUser = user
                                } else {
                                    onToggleUserStatus(user)
                                }
                            }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(Dimens.SpacingLarge)) }
                }
            }
        }
    }

    pendingDeactivationUser?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeactivationUser = null },
            title = { Text("Deactivate Account", fontWeight = FontWeight.Bold) },
            text = {
                Text("Suspend ${target.fullName} (${target.email})? They will be unable to sign in until reactivated.")
            },
            confirmButton = {
                HcButton(
                    text = "Suspend",
                    onClick = {
                        onToggleUserStatus(target)
                        pendingDeactivationUser = null
                    },
                    variant = HcButtonVariant.DANGER,
                    height = 38.dp
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDeactivationUser = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun AdminUserRowCard(
    user: AdminUser,
    modifier: Modifier = Modifier,
    onToggleStatus: () -> Unit
) {
    HcGlassCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = user.initials,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryBlue
                )
            }

            Spacer(modifier = Modifier.width(Dimens.SpacingMedium))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (user.isEmailVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "Email verified",
                            tint = StatusResolved,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = user.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = PrimaryBlue.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = user.role.name.replace("_", " "),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = (if (user.isActive) StatusResolved else StatusEscalated).copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (user.isActive) "Active" else "Suspended",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (user.isActive) StatusResolved else StatusEscalated,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            val switchCd = stringResource(R.string.cd_user_status_switch, user.fullName)
            Switch(
                checked = user.isActive,
                onCheckedChange = { onToggleStatus() },
                modifier = Modifier.semantics { contentDescription = switchCd }
            )
        }
    }
}
