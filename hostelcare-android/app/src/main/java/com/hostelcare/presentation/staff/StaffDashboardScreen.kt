package com.hostelcare.presentation.staff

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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.presentation.common.components.EmptyState
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcButtonVariant
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.HcTopAppBar
import com.hostelcare.presentation.common.components.PriorityBadge
import com.hostelcare.presentation.common.components.StatusChip
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.StatusAssigned
import com.hostelcare.presentation.common.theme.StatusEscalated
import com.hostelcare.presentation.common.theme.StatusInProgress
import com.hostelcare.presentation.common.theme.StatusResolved
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffDashboardScreen(
    viewModel: StaffViewModel,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToProfile: () -> Unit,
    unreadNotificationCount: Int = 0
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val pullRefreshState = rememberPullToRefreshState()
    var resolutionNotes by remember { mutableStateOf("") }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            HcTopAppBar(
                title = "Staff Portal",
                actions = {
                    IconButton(onClick = onNavigateToNotifications) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationCount > 0) {
                                    Badge(containerColor = StatusEscalated, contentColor = Color.White) {
                                        Text(unreadNotificationCount.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    IconButton(onClick = onNavigateToProfile) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profile",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = { viewModel.loadAssignedTickets() },
            state = pullRefreshState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Dimens.SpacingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium)
            ) {
                item {
                    Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

                    // Duty Banner Card
                    HcGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Dimens.SpacingMedium),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryBlue.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Engineering,
                                    contentDescription = null,
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(Dimens.SpacingMedium))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Maintenance Tasks",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${uiState.pendingCount} Pending • ${uiState.inProgressCount} In Progress",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusResolved.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "On Duty",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusResolved,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Filter Chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                    ) {
                        FilterChip(
                            selected = uiState.selectedFilter == null,
                            onClick = { viewModel.setFilter(null) },
                            label = { Text("All (${uiState.totalAssigned})") }
                        )
                        FilterChip(
                            selected = uiState.selectedFilter == ComplaintStatus.ASSIGNED,
                            onClick = { viewModel.setFilter(ComplaintStatus.ASSIGNED) },
                            label = { Text("Assigned (${uiState.pendingCount})") }
                        )
                        FilterChip(
                            selected = uiState.selectedFilter == ComplaintStatus.IN_PROGRESS,
                            onClick = { viewModel.setFilter(ComplaintStatus.IN_PROGRESS) },
                            label = { Text("In Progress (${uiState.inProgressCount})") }
                        )
                        FilterChip(
                            selected = uiState.selectedFilter == ComplaintStatus.RESOLVED,
                            onClick = { viewModel.setFilter(ComplaintStatus.RESOLVED) },
                            label = { Text("Completed (${uiState.resolvedCount})") }
                        )
                    }
                }

                if (uiState.filteredComplaints.isEmpty() && !uiState.isLoading) {
                    item {
                        EmptyState(
                            title = "No Assigned Tasks",
                            description = "You have no active maintenance tasks matching this filter.",
                            isFullScreen = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = Dimens.SpacingExtraLarge)
                        )
                    }
                } else {
                    items(uiState.filteredComplaints, key = { it.id }) { complaint ->
                        StaffTicketCard(
                            complaint = complaint,
                            onClick = { onNavigateToDetail(complaint.id) },
                            onStartWork = { viewModel.startWork(complaint.id) },
                            onResolve = { viewModel.openResolveDialog(complaint) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(Dimens.SpacingLarge))
                }
            }
        }
    }

    // Resolve Ticket Dialog
    if (uiState.showResolveDialog && uiState.selectedComplaintForResolution != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissResolveDialog() },
            title = {
                Text(
                    text = "Complete Maintenance Work",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                ) {
                    Text(
                        text = uiState.selectedComplaintForResolution!!.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Describe repair actions performed (parts replaced, fix verified, etc.):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = resolutionNotes,
                        onValueChange = { resolutionNotes = it },
                        placeholder = { Text("e.g. Replaced leaking valve, water pressure restored.") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )
                }
            },
            confirmButton = {
                HcButton(
                    text = "Mark Resolved",
                    onClick = {
                        viewModel.resolveTicket(resolutionNotes.ifBlank { "Work completed and inspected by staff" })
                        resolutionNotes = ""
                    },
                    isLoading = uiState.isUpdating,
                    height = 36.dp
                )
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissResolveDialog() }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun StaffTicketCard(
    complaint: Complaint,
    onClick: () -> Unit,
    onStartWork: () -> Unit,
    onResolve: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    HcGlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(Dimens.SpacingMedium)) {
            // Category, Priority, Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = PrimaryBlue.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = complaint.category,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    PriorityBadge(priority = complaint.priority)
                }
                StatusChip(status = complaint.status)
            }

            Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

            Text(
                text = complaint.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            complaint.roomNumber?.let { room ->
                Text(
                    text = "Room $room",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(Dimens.SpacingExtraSmall))

            Text(
                text = complaint.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = dateFormat.format(complaint.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                when (complaint.status) {
                    ComplaintStatus.ASSIGNED -> {
                        HcButton(
                            text = "Start Work",
                            onClick = onStartWork,
                            height = 36.dp
                        )
                    }
                    ComplaintStatus.IN_PROGRESS -> {
                        HcButton(
                            text = "Resolve Ticket",
                            onClick = onResolve,
                            variant = HcButtonVariant.PRIMARY,
                            height = 36.dp
                        )
                    }
                    else -> {}
                }
            }
        }
    }
}
