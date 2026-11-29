package com.hostelcare.presentation.auth.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.Shapes

@Composable
fun RateLimitCountdownBanner(
    secondsRemaining: Int,
    modifier: Modifier = Modifier,
    totalSeconds: Int = 60
) {
    AnimatedVisibility(
        visible = secondsRemaining > 0,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        val warningColor = MaterialTheme.colorScheme.error

        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(Shapes.medium)
                .background(warningColor.copy(alpha = 0.1f))
                .border(1.dp, warningColor.copy(alpha = 0.3f), Shapes.medium)
                .padding(Dimens.SpacingMedium)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.HourglassTop,
                        contentDescription = null,
                        tint = warningColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                    Text(
                        text = "Rate Limit Active",
                        style = MaterialTheme.typography.titleSmall,
                        color = warningColor
                    )
                }
                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
                Text(
                    text = "Too many attempts. For your security, please wait ${secondsRemaining}s before trying again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
                val progress = (secondsRemaining.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(Shapes.extraSmall),
                    color = warningColor,
                    trackColor = warningColor.copy(alpha = 0.2f),
                )
            }
        }
    }
}
