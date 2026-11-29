package com.hostelcare.presentation.dashboard

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hostelcare.domain.model.Role
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcButtonVariant
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.HcTopAppBar
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue

@Composable
fun StudentDashboardScreen(
    onLogout: () -> Unit
) {
    DashboardScaffold(
        title = "Student Portal",
        role = Role.STUDENT,
        icon = Icons.Outlined.School,
        description = "File and track your room maintenance & mess complaints",
        onLogout = onLogout
    )
}

@Composable
fun WardenDashboardScreen(
    onLogout: () -> Unit
) {
    DashboardScaffold(
        title = "Warden Portal",
        role = Role.WARDEN,
        icon = Icons.Outlined.Security,
        description = "Manage block maintenance complaints, room allocations & approvals",
        onLogout = onLogout
    )
}

@Composable
fun MessDashboardScreen(
    onLogout: () -> Unit
) {
    DashboardScaffold(
        title = "Mess Manager Portal",
        role = Role.MESS_MANAGER,
        icon = Icons.Outlined.Restaurant,
        description = "Update daily meal menus, manage hygiene reports & food ratings",
        onLogout = onLogout
    )
}

@Composable
fun StaffDashboardScreen(
    onLogout: () -> Unit
) {
    DashboardScaffold(
        title = "Staff Portal",
        role = Role.STAFF,
        icon = Icons.Outlined.Engineering,
        description = "Review assigned tickets and update maintenance progress",
        onLogout = onLogout
    )
}

@Composable
fun AdminDashboardScreen(
    onLogout: () -> Unit
) {
    DashboardScaffold(
        title = "Admin Console",
        role = Role.ADMIN,
        icon = Icons.Outlined.AdminPanelSettings,
        description = "Campus hostel management, analytics, SLA escalation & user roles",
        onLogout = onLogout
    )
}

@Composable
private fun DashboardScaffold(
    title: String,
    role: Role,
    icon: ImageVector,
    description: String,
    onLogout: () -> Unit
) {
    Scaffold(
        topBar = {
            HcTopAppBar(
                title = title,
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                            contentDescription = "Log out",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(Dimens.SpacingLarge),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium)
        ) {
            HcGlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(PrimaryBlue.copy(alpha = 0.12f), MaterialTheme.shapes.medium),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(Dimens.SpacingMedium))
                    Column {
                        Text(
                            text = "Authenticated as",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = role.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            HcButton(
                text = "Sign Out",
                onClick = onLogout,
                variant = HcButtonVariant.OUTLINED,
                leadingIcon = {
                    Icon(Icons.AutoMirrored.Outlined.ExitToApp, contentDescription = null)
                }
            )
        }
    }
}
