package com.hostelcare.presentation.notification

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hostelcare.R
import com.hostelcare.domain.model.AppNotification
import com.hostelcare.domain.model.NotificationType
import com.hostelcare.presentation.common.components.EmptyState
import com.hostelcare.presentation.common.components.ErrorState
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcButtonVariant
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.HcTopAppBar
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.SecondaryTeal
import com.hostelcare.presentation.common.theme.StatusAssigned
import com.hostelcare.presentation.common.theme.StatusEscalated
import com.hostelcare.presentation.common.theme.StatusInProgress
import com.hostelcare.presentation.common.theme.StatusResolved
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    viewModel: NotificationViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToComplaint: (String) -> Unit,
    onNavigateToMenu: () -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pullRefreshState = rememberPullToRefreshState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val markAllMessage = stringResource(R.string.notifications_marked_all_read)

    var hasPushPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPushPermission = granted
    }

    Scaffold(
        topBar = {
            HcTopAppBar(
                title = stringResource(R.string.notifications_title),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack,
                actions = {
                    if (uiState.unreadCount > 0) {
                        IconButton(
                            onClick = {
                                viewModel.markAllAsRead()
                                scope.launch { snackbarHostState.showSnackbar(markAllMessage) }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = stringResource(R.string.cd_mark_all_read),
                                tint = PrimaryBlue
                            )
                        }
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Dimens.SpacingMedium)
            ) {
                // Notification Permission Banner on Android 13+
                AnimatedVisibility(visible = !hasPushPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    HcGlassCard(modifier = Modifier.padding(top = Dimens.SpacingSmall)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.notifications_permission_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.notifications_permission_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            ) {
                                Text(stringResource(R.string.notifications_permission_allow))
                            }
                        }
                    }
                }

                // Filter chips: All vs Unread
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Dimens.SpacingSmall),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !uiState.showUnreadOnly,
                        onClick = { viewModel.toggleUnreadFilter(false) },
                        label = { Text(stringResource(R.string.notifications_filter_all, uiState.notifications.size)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryBlue.copy(alpha = 0.16f),
                            selectedLabelColor = PrimaryBlue
                        )
                    )
                    FilterChip(
                        selected = uiState.showUnreadOnly,
                        onClick = { viewModel.toggleUnreadFilter(true) },
                        label = { Text(stringResource(R.string.notifications_filter_unread, uiState.unreadCount)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryBlue.copy(alpha = 0.16f),
                            selectedLabelColor = PrimaryBlue
                        )
                    )
                }

                if (uiState.errorMessage != null && uiState.notifications.isEmpty() && !uiState.isLoading) {
                    ErrorState(
                        message = uiState.errorMessage ?: "",
                        onRetry = { viewModel.loadData() }
                    )
                } else if (uiState.filteredNotifications.isEmpty() && !uiState.isLoading) {
                    EmptyState(
                        title = stringResource(R.string.notifications_empty_title),
                        description = if (uiState.showUnreadOnly) {
                            stringResource(R.string.notifications_empty_unread)
                        } else {
                            stringResource(R.string.notifications_empty_all)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(Dimens.SpacingExtraLarge)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                    ) {
                        items(uiState.filteredNotifications, key = { it.id }) { item ->
                            NotificationItemCard(
                                notification = item,
                                modifier = Modifier.animateItem(),
                                onClick = {
                                    if (!item.isRead) {
                                        viewModel.markAsRead(item.id)
                                    }
                                    when {
                                        item.type == NotificationType.MENU -> onNavigateToMenu()
                                        !item.referenceId.isNullOrBlank() -> onNavigateToComplaint(item.referenceId)
                                    }
                                }
                            )
                        }

                        if (uiState.canLoadMore) {
                            item {
                                HcButton(
                                    text = stringResource(R.string.notifications_load_more),
                                    onClick = { viewModel.loadMoreNotifications() },
                                    isLoading = uiState.isLoadingMore,
                                    variant = HcButtonVariant.OUTLINED,
                                    height = 40.dp,
                                    modifier = Modifier.padding(vertical = Dimens.SpacingSmall)
                                )
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(Dimens.SpacingLarge))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationItemCard(
    notification: AppNotification,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val (icon, iconColor) = when (notification.type) {
        NotificationType.ESCALATION, NotificationType.ESCALATED -> Icons.Default.ReportProblem to StatusEscalated
        NotificationType.ASSIGNMENT -> Icons.Default.AssignmentInd to StatusAssigned
        NotificationType.STATUS_CHANGED -> Icons.Default.CheckCircle to StatusResolved
        NotificationType.COMMENT_ADDED -> Icons.Default.Forum to StatusInProgress
        NotificationType.COMPLAINT_UPDATE, NotificationType.COMPLAINT_CREATED -> Icons.Default.Notifications to PrimaryBlue
        NotificationType.MENU -> Icons.Default.RestaurantMenu to SecondaryTeal
        NotificationType.SYSTEM, NotificationType.ANNOUNCEMENT -> Icons.Default.Campaign to PrimaryBlue
        NotificationType.OTHER -> Icons.Default.Notifications to PrimaryBlue
    }

    val targetColor = if (!notification.isRead) {
        PrimaryBlue.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val cardBg by animateColorAsState(targetValue = targetColor, label = "notifCardBg")

    val cdRes = if (!notification.isRead) {
        R.string.cd_notification_item_unread
    } else {
        R.string.cd_notification_item_read
    }
    val itemCd = stringResource(cdRes, notification.title, notification.body)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = itemCd }
            .clip(RoundedCornerShape(Dimens.RadiusMedium))
            .clickable(onClick = onClick),
        color = cardBg,
        tonalElevation = if (!notification.isRead) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.SpacingMedium),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(Dimens.SpacingMedium))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (!notification.isRead) FontWeight.Bold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (!notification.isRead) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(PrimaryBlue)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = notification.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = notification.createdAt.take(16).replace("T", " "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}
