package com.hostelcare.presentation.mess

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Reviews
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.sp
import com.hostelcare.domain.model.AggregatedRatings
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.MealType
import com.hostelcare.domain.model.Menu
import com.hostelcare.presentation.common.components.EmptyState
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcButtonVariant
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.HcTopAppBar
import com.hostelcare.presentation.common.components.PriorityBadge
import com.hostelcare.presentation.common.components.StatusChip
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.StatusEscalated
import com.hostelcare.presentation.common.theme.StatusInProgress
import com.hostelcare.presentation.common.theme.StatusResolved
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessManagerDashboardScreen(
    viewModel: MessManagerViewModel,
    onNavigateToNotifications: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToComplaintDetail: (String) -> Unit,
    unreadNotificationCount: Int = 0
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var resolvingComplaint by remember { mutableStateOf<Complaint?>(null) }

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
                title = "Mess Manager",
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Tab Row: Manage Menu, Feedback & Ratings, Food Complaints
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Daily Menu", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Outlined.RestaurantMenu, contentDescription = null) }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("Ratings", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Outlined.Reviews, contentDescription = null) }
                )
                Tab(
                    selected = selectedTabIndex == 2,
                    onClick = { selectedTabIndex = 2 },
                    text = { Text("Complaints (${uiState.messComplaints.size})", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Outlined.Warning, contentDescription = null) }
                )
            }

            when (selectedTabIndex) {
                0 -> ManageMenuTab(
                    uiState = uiState,
                    onSelectDate = { viewModel.selectDate(it) },
                    onSelectMealType = { viewModel.selectMealType(it) },
                    onOpenAddEditDialog = { viewModel.showDialog(true) }
                )
                1 -> RatingsFeedbackTab(
                    uiState = uiState,
                    aggregatedRatings = uiState.aggregatedRatings
                )
                2 -> MessComplaintsTab(
                    complaints = uiState.messComplaints,
                    onComplaintClick = onNavigateToComplaintDetail,
                    onResolveClick = { resolvingComplaint = it }
                )
            }
        }
    }

    // Add / Edit Menu Dialog
    if (uiState.showAddEditMenuDialog) {
        AddEditMenuDialog(
            mealType = uiState.selectedMealType,
            date = uiState.selectedDate,
            initialItems = uiState.currentMenu?.items ?: emptyList(),
            isSaving = uiState.isSavingMenu,
            onDismiss = { viewModel.showDialog(false) },
            onSave = { items -> viewModel.saveMenu(items) }
        )
    }

    // Resolve Mess Complaint Dialog
    resolvingComplaint?.let { complaint ->
        ResolveMessComplaintDialog(
            complaint = complaint,
            onDismiss = { resolvingComplaint = null },
            onConfirm = { notes ->
                viewModel.resolveMessComplaint(complaint.id, notes)
                resolvingComplaint = null
            }
        )
    }
}

@Composable
fun ManageMenuTab(
    uiState: MessManagerUiState,
    onSelectDate: (String) -> Unit,
    onSelectMealType: (MealType) -> Unit,
    onOpenAddEditDialog: () -> Unit
) {
    val dateSdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val displaySdf = remember { SimpleDateFormat("EEE, dd MMM", Locale.getDefault()) }
    val calendar = remember { Calendar.getInstance() }

    // Quick Date Options: Yesterday, Today, Tomorrow
    val dates = remember {
        val list = mutableListOf<Pair<String, String>>()
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        list.add("Yesterday" to dateSdf.format(cal.time))
        cal.add(Calendar.DAY_OF_YEAR, 1)
        list.add("Today" to dateSdf.format(cal.time))
        cal.add(Calendar.DAY_OF_YEAR, 1)
        list.add("Tomorrow" to dateSdf.format(cal.time))
        list
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(Dimens.SpacingMedium),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium)
    ) {
        // Date Selector Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
            ) {
                dates.forEach { (label, dateStr) ->
                    FilterChip(
                        selected = uiState.selectedDate == dateStr,
                        onClick = { onSelectDate(dateStr) },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Meal Type Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
            ) {
                MealType.entries.forEach { meal ->
                    FilterChip(
                        selected = uiState.selectedMealType == meal,
                        onClick = { onSelectMealType(meal) },
                        label = { Text(meal.displayName) }
                    )
                }
            }
        }

        // Current Menu Card
        item {
            val menu = uiState.currentMenu
            HcGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(Dimens.SpacingMedium)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${uiState.selectedMealType.displayName} Menu",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Date: ${uiState.selectedDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HcButton(
                            text = if (menu != null) "Edit Dishes" else "Add Menu",
                            onClick = onOpenAddEditDialog,
                            height = 36.dp
                        )
                    }

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    if (menu == null || menu.items.isEmpty()) {
                        EmptyState(
                            title = "No Menu Published",
                            description = "Publish ${uiState.selectedMealType.displayName} dishes so students can view today's meal.",
                            isFullScreen = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "Dishes (${menu.items.size}):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

                        menu.items.forEachIndexed { index, dish ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryBlue)
                                )
                                Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                                Text(
                                    text = dish,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RatingsFeedbackTab(
    uiState: MessManagerUiState,
    aggregatedRatings: AggregatedRatings?
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(Dimens.SpacingMedium),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium)
    ) {
        item {
            Text(
                text = "${uiState.selectedMealType.displayName} Rating Overview",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (aggregatedRatings == null || aggregatedRatings.totalRatings == 0) {
            item {
                EmptyState(
                    title = "No Ratings Submitted",
                    description = "Students have not submitted ratings for this meal yet.",
                    isFullScreen = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            item {
                HcGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.SpacingLarge),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(end = Dimens.SpacingLarge)
                        ) {
                            Text(
                                text = String.format(Locale.getDefault(), "%.1f", aggregatedRatings.averageRating),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue
                            )
                            Row {
                                repeat(5) { i ->
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = if (i < aggregatedRatings.averageRating.toInt()) Color(0xFFFFB800) else Color.LightGray,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${aggregatedRatings.totalRatings} reviews",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Breakdown bars (5 to 1 star)
                        Column(modifier = Modifier.weight(1f)) {
                            (5 downTo 1).forEach { star ->
                                val count = aggregatedRatings.starDistribution[star] ?: 0
                                val progress = if (aggregatedRatings.totalRatings > 0) count.toFloat() / aggregatedRatings.totalRatings else 0f

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${star}★",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.width(24.dp)
                                    )
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = Color(0xFFFFB800),
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                        }
                    }
                }
            }

            // Student comments
            item {
                Text(
                    text = "Student Reviews & Comments",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            val commentsWithText = aggregatedRatings.recentComments.filter { it.comment.isNotBlank() }
            if (commentsWithText.isEmpty()) {
                item {
                    Text(
                        text = "No written feedback comments for this meal.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(commentsWithText) { ratingItem ->
                    HcGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Dimens.SpacingMedium)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    repeat(ratingItem.rating) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFFFB800),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = ratingItem.comment ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MessComplaintsTab(
    complaints: List<Complaint>,
    onComplaintClick: (String) -> Unit,
    onResolveClick: (Complaint) -> Unit
) {
    if (complaints.isEmpty()) {
        EmptyState(
            title = "No Mess Complaints",
            description = "Great job! There are currently no unresolved food complaints.",
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimens.SpacingExtraLarge)
        )
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimens.SpacingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium)
        ) {
            items(complaints, key = { it.id }) { complaint ->
                HcGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onComplaintClick(complaint.id) }
                ) {
                    Column(modifier = Modifier.padding(Dimens.SpacingMedium)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = StatusEscalated.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = complaint.category,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusEscalated,
                                    fontWeight = FontWeight.Bold
                                )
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

                        Text(
                            text = complaint.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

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
                                    imageVector = Icons.Default.ThumbUp,
                                    contentDescription = "Upvotes",
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${complaint.upvotesCount} upvotes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrimaryBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (complaint.status != ComplaintStatus.RESOLVED && complaint.status != ComplaintStatus.CLOSED) {
                                HcButton(
                                    text = "Resolve Issue",
                                    onClick = { onResolveClick(complaint) },
                                    height = 36.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddEditMenuDialog(
    mealType: MealType,
    date: String,
    initialItems: List<String>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val items = remember { mutableStateListOf<String>().apply { addAll(if (initialItems.isNotEmpty()) initialItems else listOf("")) } }
    var newItemText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${mealType.displayName} Menu ($date)",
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
                    text = "Dishes & Items:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                items.forEachIndexed { index, dishName ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = dishName,
                            onValueChange = { items[index] = it },
                            placeholder = { Text("e.g. Paneer Butter Masala, Roti, Rice") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        IconButton(onClick = { items.removeAt(index) }) {
                            Icon(Icons.Default.Close, contentDescription = "Remove")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newItemText,
                        onValueChange = { newItemText = it },
                        placeholder = { Text("Add new dish...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    IconButton(
                        onClick = {
                            if (newItemText.isNotBlank()) {
                                items.add(newItemText.trim())
                                newItemText = ""
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add dish")
                    }
                }
            }
        },
        confirmButton = {
            HcButton(
                text = "Save Menu",
                onClick = {
                    val validItems = items.map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(validItems)
                },
                isLoading = isSaving,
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

@Composable
fun ResolveMessComplaintDialog(
    complaint: Complaint,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var resolutionNotes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Resolve Food Issue", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
            ) {
                Text(
                    text = complaint.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Provide resolution explanation (e.g. food batch discarded, kitchen sanitized, menu modified):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = resolutionNotes,
                    onValueChange = { resolutionNotes = it },
                    placeholder = { Text("Resolution notes...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
        },
        confirmButton = {
            HcButton(
                text = "Resolve",
                onClick = { onConfirm(resolutionNotes.ifBlank { "Resolved by mess manager" }) },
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
