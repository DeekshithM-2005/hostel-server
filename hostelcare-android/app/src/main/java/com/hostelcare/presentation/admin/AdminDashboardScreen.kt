package com.hostelcare.presentation.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hostelcare.R
import com.hostelcare.presentation.common.components.HcTopAppBar
import com.hostelcare.presentation.common.components.InlineLoading
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.StatusEscalated

private data class AdminNavItem(
    val labelRes: Int,
    val icon: ImageVector
)

@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel,
    onNavigateToNotifications: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToComplaintDetail: (String) -> Unit,
    unreadNotificationCount: Int = 0
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAuditLogsDialog by remember { mutableStateOf(false) }

    val navItems = remember {
        listOf(
            AdminNavItem(R.string.admin_tab_analytics, Icons.Default.Analytics),
            AdminNavItem(R.string.admin_tab_escalations, Icons.Default.Warning),
            AdminNavItem(R.string.admin_tab_hostels, Icons.Default.Apartment),
            AdminNavItem(R.string.admin_tab_users, Icons.Default.Group)
        )
    }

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
                title = stringResource(R.string.admin_title),
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.loadAuditLogs()
                            showAuditLogsDialog = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = stringResource(R.string.cd_audit_logs)
                        )
                    }
                    IconButton(onClick = onNavigateToNotifications) {
                        val notifCd = if (unreadNotificationCount > 0) {
                            pluralStringResource(
                                R.plurals.cd_notifications_badge,
                                unreadNotificationCount,
                                unreadNotificationCount
                            )
                        } else {
                            stringResource(R.string.cd_notifications)
                        }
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
                                contentDescription = notifCd
                            )
                        }
                    }
                    IconButton(onClick = onNavigateToProfile) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = stringResource(R.string.cd_profile)
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                navItems.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            if (index == 1 && uiState.escalatedComplaints.isNotEmpty()) {
                                BadgedBox(
                                    badge = {
                                        Badge(containerColor = StatusEscalated, contentColor = Color.White) {
                                            Text(uiState.escalatedComplaints.size.toString())
                                        }
                                    }
                                ) {
                                    Icon(item.icon, contentDescription = null)
                                }
                            } else {
                                Icon(item.icon, contentDescription = null)
                            }
                        },
                        label = { Text(stringResource(item.labelRes)) }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                0 -> AdminAnalyticsTab(
                    uiState = uiState,
                    onRefresh = { viewModel.loadAnalytics() },
                    onNavigateToComplaintDetail = onNavigateToComplaintDetail
                )
                1 -> AdminEscalationsTab(
                    uiState = uiState,
                    onRefresh = { viewModel.loadEscalations() },
                    onTriggerSlaCheck = { viewModel.triggerEscalationCheck() },
                    onRevealIdentity = { viewModel.revealAnonymousIdentity(it) },
                    onDismissRevealedIdentity = { viewModel.clearRevealedIdentity() },
                    onNavigateToComplaintDetail = onNavigateToComplaintDetail
                )
                2 -> AdminHostelsTab(
                    uiState = uiState,
                    onRefreshHostels = { viewModel.loadHostels() },
                    onSelectHostel = { viewModel.selectHostel(it) },
                    onCreateHostel = { n, c, a -> viewModel.createHostel(n, c, a) },
                    onCreateBlock = { hId, n, c -> viewModel.createBlock(hId, n, c) },
                    onSelectBlockForRooms = { viewModel.selectBlockForRooms(it) },
                    onCreateRoom = { bId, num, fl, cap -> viewModel.createRoom(bId, num, fl, cap) },
                    onAssignWarden = { bId, wId -> viewModel.assignWarden(bId, wId) },
                    onAssignMessManager = { bId, mId -> viewModel.assignMessManager(bId, mId) }
                )
                3 -> AdminUsersTab(
                    uiState = uiState,
                    onRefresh = { viewModel.loadUsers() },
                    onRoleFilterChange = { viewModel.setUserRoleFilter(it) },
                    onActiveFilterChange = { viewModel.setUserActiveFilter(it) },
                    onSearchQueryChange = { viewModel.setUserSearchQuery(it) },
                    onToggleUserStatus = { viewModel.toggleUserStatus(it) }
                )
            }
        }
    }

    if (showAuditLogsDialog) {
        AlertDialog(
            onDismissRequest = { showAuditLogsDialog = false },
            title = {
                Text(stringResource(R.string.admin_audit_logs_title), fontWeight = FontWeight.Bold)
            },
            text = {
                if (uiState.isLoadingAuditLogs) {
                    InlineLoading(message = "Loading audit trail...")
                } else if (uiState.auditLogs.isEmpty()) {
                    Text("No audit entries available.")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.auditLogs, key = { it.id }) { log ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = log.action,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = log.createdAt.take(10),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                Text(
                                    text = "${log.entityType} • ${log.actorEmail ?: "System"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAuditLogsDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }
}
