package com.hostelcare.presentation.warden

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.Priority
import com.hostelcare.presentation.common.components.EmptyState
import com.hostelcare.presentation.common.components.ErrorState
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
import com.hostelcare.presentation.common.theme.StatusOpen
import com.hostelcare.presentation.common.theme.StatusResolved
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardenDashboardScreen(
    viewModel: WardenViewModel,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToProfile: () -> Unit,
    unreadNotificationCount: Int = 0
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val pullRefreshState = rememberPullToRefreshState()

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
                title = "Warden Dashboard",
                actions = {
                    IconButton(onClick = onNavigateToNotifications) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationCount > 0) {
                                    Badge(
                                        containerColor = StatusEscalated,
                                        contentColor = Color.White
                                    ) {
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
            onRefresh = { viewModel.loadData() },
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
                    Text(
                        text = "Block Overview & SLAs",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

                    // KPI Summary Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                    ) {
                        KpiSummaryCard(
                            title = "Open",
                            count = uiState.openCount,
                            color = StatusOpen,
                            icon = Icons.Outlined.ReportProblem,
                            modifier = Modifier.weight(1f)
                        )
                        KpiSummaryCard(
                            title = "In Progress",
                            count = uiState.inProgressCount,
                            color = StatusInProgress,
                            icon = Icons.Outlined.HourglassBottom,
                            modifier = Modifier.weight(1f)
                        )
                        KpiSummaryCard(
                            title = "Escalated",
                            count = uiState.escalatedCount,
                            color = StatusEscalated,
                            icon = Icons.Filled.Warning,
                            modifier = Modifier.weight(1f)
                        )
                        KpiSummaryCard(
                            title = "Resolved",
                            count = uiState.resolvedCount,
                            color = StatusResolved,
                            icon = Icons.Filled.CheckCircle,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    // Filter Chips Bar
                    Text(
                        text = "Filter by Ticket Status",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpacingExtraSmall))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                    ) {
                        FilterChip(
                            selected = uiState.selectedStatusFilter == null,
                            onClick = { viewModel.setStatusFilter(null) },
                            label = { Text("All (${uiState.totalCount})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryBlue.copy(alpha = 0.2f),
                                selectedLabelColor = PrimaryBlue
                            )
                        )
                        FilterChip(
                            selected = uiState.selectedStatusFilter == ComplaintStatus.OPEN,
                            onClick = { viewModel.setStatusFilter(ComplaintStatus.OPEN) },
                            label = { Text("Open (${uiState.openCount})") }
                        )
                        FilterChip(
                            selected = uiState.selectedStatusFilter == ComplaintStatus.ASSIGNED,
                            onClick = { viewModel.setStatusFilter(ComplaintStatus.ASSIGNED) },
                            label = { Text("Assigned") }
                        )
                        FilterChip(
                            selected = uiState.selectedStatusFilter == ComplaintStatus.IN_PROGRESS,
                            onClick = { viewModel.setStatusFilter(ComplaintStatus.IN_PROGRESS) },
                            label = { Text("In Progress (${uiState.inProgressCount})") }
                        )
                        FilterChip(
                            selected = uiState.selectedStatusFilter == ComplaintStatus.ESCALATED,
                            onClick = { viewModel.setStatusFilter(ComplaintStatus.ESCALATED) },
                            label = { Text("Escalated (${uiState.escalatedCount})") }
                        )
                        FilterChip(
                            selected = uiState.selectedStatusFilter == ComplaintStatus.RESOLVED,
                            onClick = { viewModel.setStatusFilter(ComplaintStatus.RESOLVED) },
                            label = { Text("Resolved (${uiState.resolvedCount})") }
                        )
                    }
                }

                if (uiState.filteredComplaints.isEmpty() && !uiState.isLoading) {
                    item {
                        EmptyState(
                            title = "No Complaints Found",
                            description = if (uiState.selectedStatusFilter != null) {
                                "No complaints currently match '${uiState.selectedStatusFilter?.displayName}' filter."
                            } else {
                                "All block complaints have been addressed!"
                            },
                            isFullScreen = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = Dimens.SpacingExtraLarge)
                        )
                    }
                } else {
                    items(uiState.filteredComplaints, key = { it.id }) { complaint ->
                        WardenComplaintCard(
                            complaint = complaint,
                            onClick = { onNavigateToDetail(complaint.id) },
                            onActionClick = { viewModel.openStatusTransitionDialog(complaint) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(Dimens.SpacingLarge))
                }
            }
        }
    }

    // Status Transition Dialog
    if (uiState.showStatusDialog && uiState.selectedComplaintForAction != null) {
        StatusTransitionDialog(
            complaint = uiState.selectedComplaintForAction!!,
            staffMembers = uiState.staffMembers,
            isLoading = uiState.isActionLoading,
            onDismiss = { viewModel.dismissStatusDialog() },
            onConfirm = { status, comment, staffId ->
                viewModel.updateComplaintStatus(status, comment, staffId)
            }
        )
    }
}

@Composable
fun KpiSummaryCard(
    title: String,
    count: Int,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    HcGlassCard(
        modifier = modifier,
        onClick = {}
    ) {
        Column(
            modifier = Modifier.padding(Dimens.SpacingSmall),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun WardenComplaintCard(
    complaint: Complaint,
    onClick: () -> Unit,
    onActionClick: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    HcGlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(Dimens.SpacingMedium)
        ) {
            // Header: Category chip, Priority Badge, Status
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
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    PriorityBadge(priority = complaint.priority)
                }
                StatusChip(status = complaint.status)
            }

            Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

            // Title & Room Location
            Text(
                text = complaint.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            complaint.roomNumber?.let { room ->
                Text(
                    text = "Room $room",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(Dimens.SpacingExtraSmall))

            // Description preview
            Text(
                text = complaint.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // SLA Warning if Escalated
            if (complaint.status == ComplaintStatus.ESCALATED) {
                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(StatusEscalated.copy(alpha = 0.12f))
                        .padding(horizontal = Dimens.SpacingSmall, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "SLA Escalation",
                        tint = StatusEscalated,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "SLA Breach Escalated to Chief Warden / Admin",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusEscalated,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

            // Footer: Timestamp and Quick Action Button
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

                // Action button depending on status
                val buttonText = when (complaint.status) {
                    ComplaintStatus.OPEN -> "Assign Staff"
                    ComplaintStatus.ASSIGNED -> "Commence Work"
                    ComplaintStatus.IN_PROGRESS -> "Resolve Ticket"
                    ComplaintStatus.ESCALATED -> "Update Status"
                    else -> "Action"
                }

                if (complaint.status != ComplaintStatus.RESOLVED && complaint.status != ComplaintStatus.CLOSED) {
                    HcButton(
                        text = buttonText,
                        onClick = onActionClick,
                        variant = if (complaint.status == ComplaintStatus.OPEN) HcButtonVariant.PRIMARY else HcButtonVariant.OUTLINED,
                        height = 36.dp
                    )
                }
            }
        }
    }
}

@Composable
fun StatusTransitionDialog(
    complaint: Complaint,
    staffMembers: List<com.hostelcare.domain.model.StaffMember>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (ComplaintStatus, String?, String?) -> Unit
) {
    // Valid next statuses depending on current
    val availableNextStatuses = when (complaint.status) {
        ComplaintStatus.OPEN -> listOf(ComplaintStatus.ASSIGNED)
        ComplaintStatus.ASSIGNED -> listOf(ComplaintStatus.IN_PROGRESS, ComplaintStatus.RESOLVED)
        ComplaintStatus.IN_PROGRESS -> listOf(ComplaintStatus.RESOLVED)
        ComplaintStatus.ESCALATED -> listOf(ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS, ComplaintStatus.RESOLVED)
        else -> listOf(ComplaintStatus.RESOLVED)
    }

    var selectedStatus by remember { mutableStateOf(availableNextStatuses.first()) }
    var selectedStaff by remember { mutableStateOf<com.hostelcare.domain.model.StaffMember?>(staffMembers.firstOrNull()) }
    var comment by remember { mutableStateOf("") }
    var staffDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Update Status for #${complaint.id.take(8)}",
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
                    text = "Select Next State:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                ) {
                    availableNextStatuses.forEach { status ->
                        FilterChip(
                            selected = selectedStatus == status,
                            onClick = { selectedStatus = status },
                            label = { Text(status.displayName) }
                        )
                    }
                }

                // If ASSIGNED, require Staff Selection
                if (selectedStatus == ComplaintStatus.ASSIGNED) {
                    Spacer(modifier = Modifier.height(Dimens.SpacingExtraSmall))
                    Text(
                        text = "Assign Maintenance Staff:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedStaff?.fullName ?: "Select Staff Member",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = {
                                IconButton(onClick = { staffDropdownExpanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Select Staff")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { staffDropdownExpanded = true }
                        )

                        DropdownMenu(
                            expanded = staffDropdownExpanded,
                            onDismissRequest = { staffDropdownExpanded = false }
                        ) {
                            if (staffMembers.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("No staff available") },
                                    onClick = { staffDropdownExpanded = false }
                                )
                            } else {
                                staffMembers.forEach { staff ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(staff.fullName, fontWeight = FontWeight.SemiBold)
                                                staff.phone?.let {
                                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        },
                                        onClick = {
                                            selectedStaff = staff
                                            staffDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.SpacingExtraSmall))
                Text(
                    text = "Warden Remarks (Optional):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    placeholder = { Text("Add instructions or resolution details...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )
            }
        },
        confirmButton = {
            HcButton(
                text = "Apply Status",
                onClick = {
                    onConfirm(
                        selectedStatus,
                        comment.ifBlank { null },
                        if (selectedStatus == ComplaintStatus.ASSIGNED) selectedStaff?.id else null
                    )
                },
                isLoading = isLoading,
                height = 36.dp
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
