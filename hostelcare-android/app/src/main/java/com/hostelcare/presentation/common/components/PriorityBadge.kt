package com.hostelcare.presentation.common.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hostelcare.R
import com.hostelcare.domain.model.Priority
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.Shapes
import com.hostelcare.presentation.common.theme.customColors

@Composable
fun PriorityBadge(
    priority: Priority,
    modifier: Modifier = Modifier
) {
    val customColors = MaterialTheme.customColors
    val color: Color = when (priority) {
        Priority.LOW -> customColors.priorityLow
        Priority.MEDIUM -> customColors.priorityMedium
        Priority.HIGH -> customColors.priorityHigh
        Priority.CRITICAL -> customColors.priorityCritical
    }

    val cdText = stringResource(R.string.cd_priority_badge, priority.displayName)

    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) { contentDescription = cdText }
            .clip(Shapes.extraSmall)
            .background(color.copy(alpha = 0.14f))
            .heightIn(min = 24.dp)
            .padding(horizontal = Dimens.SpacingSmall, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (priority == Priority.CRITICAL) Icons.Filled.Warning else Icons.Outlined.Flag,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(Dimens.SpacingExtraSmall))
        Text(
            text = priority.displayName.uppercase(),
            color = color,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
