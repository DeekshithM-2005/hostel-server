package com.hostelcare.presentation.common.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.StatusChipShape
import com.hostelcare.presentation.common.theme.customColors

@Composable
fun StatusChip(
    status: ComplaintStatus,
    modifier: Modifier = Modifier
) {
    val customColors = MaterialTheme.customColors
    val color: Color = when (status) {
        ComplaintStatus.OPEN -> customColors.statusOpen
        ComplaintStatus.ASSIGNED -> customColors.statusAssigned
        ComplaintStatus.IN_PROGRESS -> customColors.statusInProgress
        ComplaintStatus.RESOLVED -> customColors.statusResolved
        ComplaintStatus.REOPENED -> customColors.statusReopened
        ComplaintStatus.CLOSED -> customColors.statusClosed
        ComplaintStatus.ESCALATED -> customColors.statusEscalated
    }

    val cdText = stringResource(R.string.cd_status_badge, status.displayName)

    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) { contentDescription = cdText }
            .clip(StatusChipShape)
            .background(color.copy(alpha = 0.12f))
            .heightIn(min = Dimens.ChipHeight)
            .padding(horizontal = Dimens.SpacingSmall + 2.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
        Text(
            text = status.displayName,
            color = color,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
