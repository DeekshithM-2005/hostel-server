package com.hostelcare.presentation.home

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.PriorityBadge
import com.hostelcare.presentation.common.components.StatusChip
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.SecondaryTeal
import com.hostelcare.presentation.complaint.ComplaintViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun StudentHomeScreen(
    viewModel: ComplaintViewModel,
    onNavigateToCreateComplaint: () -> Unit,
    onNavigateToComplaintList: () -> Unit,
    onNavigateToComplaintDetail: (String) -> Unit,
    onNavigateToMenu: () -> Unit,
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    unreadNotificationCount: Int = 0,
    onLogout: () -> Unit
) {
    val complaints by viewModel.offlineComplaints.collectAsStateWithLifecycle()

    val openCount = complaints.count { it.status == ComplaintStatus.OPEN || it.status == ComplaintStatus.IN_PROGRESS || it.status == ComplaintStatus.ASSIGNED }
    val resolvedCount = complaints.count { it.status == ComplaintStatus.RESOLVED || it.status == ComplaintStatus.CLOSED }

    Scaffold { paddingValues ->
        LazyColumn(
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
                .padding(horizontal = Dimens.SpacingLarge),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium)
        ) {
            item {
                Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                // Profile Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(onClick = onNavigateToProfile)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(PrimaryBlue.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                        Column {
                            Text(
                                text = "Hello, ${viewModel.studentName} 👋",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${viewModel.studentRoom} • Hostel Campus",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onNavigateToNotifications) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationCount > 0) {
                                        Badge(
                                            containerColor = com.hostelcare.presentation.common.theme.StatusEscalated,
                                            contentColor = Color.White
                                        ) {
                                            Text(unreadNotificationCount.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = if (unreadNotificationCount > 0) {
                                        androidx.compose.ui.res.pluralStringResource(
                                            com.hostelcare.R.plurals.cd_notifications_badge,
                                            unreadNotificationCount,
                                            unreadNotificationCount
                                        )
                                    } else {
                                        androidx.compose.ui.res.stringResource(com.hostelcare.R.string.cd_notifications)
                                    },
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = onNavigateToProfile) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = androidx.compose.ui.res.stringResource(com.hostelcare.R.string.cd_profile),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Overview Stats Card
            item {
                HcGlassCard {
                    Text(
                        text = "Tickets Overview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        StatItem(
                            count = complaints.size,
                            label = "Total",
                            color = PrimaryBlue
                        )
                        StatItem(
                            count = openCount,
                            label = "Active",
                            color = Color(0xFFD97706)
                        )
                        StatItem(
                            count = resolvedCount,
                            label = "Resolved",
                            color = Color(0xFF059669)
                        )
                    }
                }
            }

            // Quick Actions Section
            item {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = Dimens.SpacingSmall)
                )
                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                ) {
                    QuickActionButton(
                        title = "Raise Room Issue",
                        icon = Icons.Outlined.Build,
                        backgroundColor = PrimaryBlue,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToCreateComplaint
                    )
                    QuickActionButton(
                        title = "Mess Complaint",
                        icon = Icons.Outlined.Fastfood,
                        backgroundColor = Color(0xFFEA580C),
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToCreateComplaint
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                ) {
                    QuickActionButton(
                        title = "My Tickets",
                        icon = Icons.Outlined.ConfirmationNumber,
                        backgroundColor = SecondaryTeal,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToComplaintList
                    )
                    QuickActionButton(
                        title = "Weekly Menu",
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        backgroundColor = Color(0xFF7C3AED),
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToMenu
                    )
                }
            }

            // Recent Complaints Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Tickets",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "See all",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryBlue,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onNavigateToComplaintList() }
                    )
                }
            }

            if (complaints.isEmpty()) {
                item {
                    HcGlassCard {
                        Text(
                            text = "No maintenance tickets filed yet. Tap 'Raise Room Issue' above if you need help with your room amenities.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(
                    items = complaints.take(3),
                    key = { it.id },
                    contentType = { "complaint_summary" }
                ) { complaint ->
                    ComplaintSummaryCard(
                        complaint = complaint,
                        onClick = { onNavigateToComplaintDetail(complaint.id) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(Dimens.SpacingLarge))
            }
        }
    }
}

@Composable
private fun StatItem(count: Int, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuickActionButton(
    title: String,
    icon: ImageVector,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(96.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimens.SpacingMedium),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(backgroundColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = backgroundColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ComplaintSummaryCard(
    complaint: Complaint,
    onClick: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }

    HcGlassCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = complaint.category.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = PrimaryBlue,
                fontWeight = FontWeight.Bold
            )
            StatusChip(status = complaint.status)
        }

        Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

        Text(
            text = complaint.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(Dimens.SpacingExtraSmall))

        Text(
            text = complaint.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2
        )

        Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PriorityBadge(priority = complaint.priority)
            Text(
                text = dateFormat.format(complaint.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
