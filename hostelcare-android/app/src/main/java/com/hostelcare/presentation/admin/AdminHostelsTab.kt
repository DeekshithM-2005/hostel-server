package com.hostelcare.presentation.admin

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hostelcare.R
import com.hostelcare.domain.model.AdminUser
import com.hostelcare.domain.model.HostelBlockDetail
import com.hostelcare.domain.model.HostelItem
import com.hostelcare.presentation.common.components.EmptyState
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcButtonVariant
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.InlineLoading
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.SecondaryTeal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHostelsTab(
    uiState: AdminUiState,
    onRefreshHostels: () -> Unit,
    onSelectHostel: (HostelItem?) -> Unit,
    onCreateHostel: (String, String, String?) -> Unit,
    onCreateBlock: (String, String, String) -> Unit,
    onSelectBlockForRooms: (HostelBlockDetail?) -> Unit,
    onCreateRoom: (String, String, Int, Int) -> Unit,
    onAssignWarden: (String, String) -> Unit,
    onAssignMessManager: (String, String) -> Unit
) {
    var showCreateHostelDialog by remember { mutableStateOf(false) }
    var showCreateBlockDialog by remember { mutableStateOf(false) }
    var showCreateRoomDialog by remember { mutableStateOf(false) }
    var assignWardenTargetBlock by remember { mutableStateOf<HostelBlockDetail?>(null) }
    var assignMessTargetBlock by remember { mutableStateOf<HostelBlockDetail?>(null) }

    val selectedHostel = uiState.selectedHostel
    val selectedBlock = uiState.selectedBlock

    PullToRefreshBox(
        isRefreshing = uiState.isLoadingHostels || uiState.isLoadingBlocks || uiState.isLoadingRooms,
        onRefresh = {
            when {
                selectedBlock != null -> onSelectBlockForRooms(selectedBlock)
                selectedHostel != null -> onSelectHostel(selectedHostel)
                else -> onRefreshHostels()
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        when {
            selectedBlock != null -> {
                // Level 3: Rooms inside selected Block
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = Dimens.SpacingMedium),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                ) {
                    item {
                        Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
                        DrillDownHeader(
                            title = "${selectedBlock.name} Rooms",
                            subtitle = "${selectedHostel?.name ?: ""} • ${selectedBlock.code}",
                            actionLabel = stringResource(R.string.admin_rooms_add),
                            onBack = { onSelectBlockForRooms(null) },
                            onAction = { showCreateRoomDialog = true }
                        )
                    }

                    if (uiState.isLoadingRooms) {
                        item { InlineLoading(message = "Loading rooms...") }
                    } else if (uiState.rooms.isEmpty()) {
                        item {
                            EmptyState(
                                title = "No Rooms Found",
                                description = "Add rooms to ${selectedBlock.name} so students can be allocated.",
                                isFullScreen = false
                            )
                        }
                    } else {
                        items(uiState.rooms, key = { it.id }) { room ->
                            HcGlassCard(modifier = Modifier.animateItem()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.MeetingRoom,
                                            contentDescription = null,
                                            tint = PrimaryBlue,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                                        Column {
                                            Text(
                                                text = "Room ${room.number}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Floor ${room.floor} • Occupancy ${room.occupants.size}/${room.capacity}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = PrimaryBlue.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = "${room.occupants.size}/${room.capacity}",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PrimaryBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (room.occupants.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Residents: " + room.occupants.joinToString(", ") { it.fullName },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(Dimens.SpacingLarge)) }
                }
            }

            selectedHostel != null -> {
                // Level 2: Blocks inside selected Hostel
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = Dimens.SpacingMedium),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium)
                ) {
                    item {
                        Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
                        DrillDownHeader(
                            title = selectedHostel.name,
                            subtitle = "Code: ${selectedHostel.code}",
                            actionLabel = stringResource(R.string.admin_blocks_add),
                            onBack = { onSelectHostel(null) },
                            onAction = { showCreateBlockDialog = true }
                        )
                    }

                    if (uiState.isLoadingBlocks) {
                        item { InlineLoading(message = "Loading blocks...") }
                    } else if (uiState.blocks.isEmpty()) {
                        item {
                            EmptyState(
                                title = "No Blocks Configured",
                                description = "Create blocks within ${selectedHostel.name} and assign Wardens.",
                                isFullScreen = false
                            )
                        }
                    } else {
                        items(uiState.blocks, key = { it.id }) { block ->
                            HcGlassCard(
                                modifier = Modifier.animateItem(),
                                onClick = { onSelectBlockForRooms(block) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Domain,
                                            contentDescription = null,
                                            tint = PrimaryBlue,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                                        Column {
                                            Text(
                                                text = "${block.name} (${block.code})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${block.roomsCount} rooms • ${block.complaintsCount} tickets",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Rooms →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PrimaryBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

                                Text(
                                    text = "Warden: ${block.warden?.fullName ?: "Unassigned"}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Mess Manager: ${block.messManager?.fullName ?: "Unassigned"}",
                                    style = MaterialTheme.typography.bodySmall
                                )

                                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                                ) {
                                    HcButton(
                                        text = stringResource(R.string.admin_assign_warden),
                                        onClick = { assignWardenTargetBlock = block },
                                        variant = HcButtonVariant.OUTLINED,
                                        leadingIcon = {
                                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                        },
                                        modifier = Modifier.weight(1f),
                                        height = 38.dp
                                    )
                                    HcButton(
                                        text = stringResource(R.string.admin_assign_mess_manager),
                                        onClick = { assignMessTargetBlock = block },
                                        variant = HcButtonVariant.OUTLINED,
                                        leadingIcon = {
                                            Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(15.dp))
                                        },
                                        modifier = Modifier.weight(1f),
                                        height = 38.dp
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(Dimens.SpacingLarge)) }
                }
            }

            else -> {
                // Level 1: Hostels List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = Dimens.SpacingMedium),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium)
                ) {
                    item {
                        Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Hostels (${uiState.hostels.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            HcButton(
                                text = stringResource(R.string.admin_hostels_add),
                                onClick = { showCreateHostelDialog = true },
                                leadingIcon = {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.width(148.dp),
                                height = 38.dp
                            )
                        }
                    }

                    if (uiState.hostels.isEmpty() && !uiState.isLoadingHostels) {
                        item {
                            EmptyState(
                                title = "No Hostels",
                                description = stringResource(R.string.admin_hostels_empty),
                                isFullScreen = false
                            )
                        }
                    } else {
                        items(uiState.hostels, key = { it.id }) { hostel ->
                            HcGlassCard(
                                modifier = Modifier.animateItem(),
                                onClick = { onSelectHostel(hostel) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(SecondaryTeal.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Apartment,
                                            contentDescription = null,
                                            tint = SecondaryTeal
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(Dimens.SpacingMedium))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = hostel.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Code: ${hostel.code} • ${hostel.blocks.size} block(s)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        hostel.address?.takeIf { it.isNotBlank() }?.let { addr ->
                                            Text(
                                                text = addr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.outline
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Manage →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PrimaryBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(Dimens.SpacingLarge)) }
                }
            }
        }
    }

    if (showCreateHostelDialog) {
        CreateHostelDialog(
            isSaving = uiState.isActionLoading,
            onDismiss = { showCreateHostelDialog = false },
            onCreate = { name, code, address ->
                onCreateHostel(name, code, address)
                showCreateHostelDialog = false
            }
        )
    }

    if (showCreateBlockDialog && selectedHostel != null) {
        CreateBlockDialog(
            hostelName = selectedHostel.name,
            isSaving = uiState.isActionLoading,
            onDismiss = { showCreateBlockDialog = false },
            onCreate = { name, code ->
                onCreateBlock(selectedHostel.id, name, code)
                showCreateBlockDialog = false
            }
        )
    }

    if (showCreateRoomDialog && selectedBlock != null) {
        CreateRoomDialog(
            blockName = selectedBlock.name,
            isSaving = uiState.isActionLoading,
            onDismiss = { showCreateRoomDialog = false },
            onCreate = { number, floor, capacity ->
                onCreateRoom(selectedBlock.id, number, floor, capacity)
                showCreateRoomDialog = false
            }
        )
    }

    assignWardenTargetBlock?.let { block ->
        StaffCandidatePickerDialog(
            title = "Assign Warden to ${block.name}",
            candidates = uiState.wardensList,
            emptyHint = "No active WARDEN accounts found.",
            onDismiss = { assignWardenTargetBlock = null },
            onSelect = { user ->
                onAssignWarden(block.id, user.id)
                assignWardenTargetBlock = null
            }
        )
    }

    assignMessTargetBlock?.let { block ->
        StaffCandidatePickerDialog(
            title = "Assign Mess Manager to ${block.name}",
            candidates = uiState.messManagersList,
            emptyHint = "No active MESS_MANAGER accounts found.",
            onDismiss = { assignMessTargetBlock = null },
            onSelect = { user ->
                onAssignMessManager(block.id, user.id)
                assignMessTargetBlock = null
            }
        )
    }
}

@Composable
private fun DrillDownHeader(
    title: String,
    subtitle: String,
    actionLabel: String,
    onBack: () -> Unit,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HcButton(
            text = actionLabel,
            onClick = onAction,
            modifier = Modifier.width(128.dp),
            height = 36.dp
        )
    }
}

@Composable
private fun CreateHostelDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, String, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.admin_hostels_add), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Hostel Name") },
                    placeholder = { Text("e.g. Himalaya Hostel") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    label = { Text("Code") },
                    placeholder = { Text("e.g. HIM") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Campus Location (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            HcButton(
                text = stringResource(R.string.action_save),
                onClick = { onCreate(name, code, address) },
                enabled = name.isNotBlank() && code.isNotBlank(),
                isLoading = isSaving,
                height = 38.dp
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun CreateBlockDialog(
    hostelName: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Block to $hostelName", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Block Name") },
                    placeholder = { Text("e.g. Block A") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    label = { Text("Block Code") },
                    placeholder = { Text("e.g. BLK-A") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            HcButton(
                text = stringResource(R.string.action_save),
                onClick = { onCreate(name, code) },
                enabled = name.isNotBlank() && code.isNotBlank(),
                isLoading = isSaving,
                height = 38.dp
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun CreateRoomDialog(
    blockName: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, Int, Int) -> Unit
) {
    var number by remember { mutableStateOf("") }
    var floor by remember { mutableStateOf("1") }
    var capacity by remember { mutableStateOf("2") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Room to $blockName", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)) {
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Room Number") },
                    placeholder = { Text("e.g. 204") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = floor,
                    onValueChange = { floor = it.filter(Char::isDigit) },
                    label = { Text("Floor") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = capacity,
                    onValueChange = { capacity = it.filter(Char::isDigit) },
                    label = { Text("Capacity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            HcButton(
                text = stringResource(R.string.action_save),
                onClick = {
                    onCreate(
                        number,
                        floor.toIntOrNull() ?: 0,
                        (capacity.toIntOrNull() ?: 2).coerceAtLeast(1)
                    )
                },
                enabled = number.isNotBlank(),
                isLoading = isSaving,
                height = 38.dp
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun StaffCandidatePickerDialog(
    title: String,
    candidates: List<AdminUser>,
    emptyHint: String,
    onDismiss: () -> Unit,
    onSelect: (AdminUser) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            if (candidates.isEmpty()) {
                Text(emptyHint, style = MaterialTheme.typography.bodyMedium)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidates.forEach { user ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelect(user) },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(user.fullName, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = user.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}
