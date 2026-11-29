package com.hostelcare.presentation.common.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.GlassCardShape
import com.hostelcare.presentation.common.theme.customColors

/**
 * Light Glassmorphism Card
 * Features a semi-translucent surface, subtle specular gradient border,
 * and soft elevation shadow.
 */
@Composable
fun HcGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = GlassCardShape,
    elevation: Dp = Dimens.GlassCardElevation,
    borderWidth: Dp = Dimens.GlassBorderWidth,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val customColors = MaterialTheme.customColors
    val surfaceColor = customColors.glassSurface
    val borderColor = customColors.glassBorder
    val highlightColor = customColors.glassHighlight

    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            highlightColor,
            borderColor,
            borderColor.copy(alpha = 0.2f)
        )
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = surfaceColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = elevation
        ),
        border = BorderStroke(borderWidth, borderBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.GlassCardPadding),
            content = content
        )
    }
}

/**
 * Simple container variant without card elevation, useful for nested sections
 */
@Composable
fun HcGlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = GlassCardShape,
    content: @Composable () -> Unit
) {
    val customColors = MaterialTheme.customColors
    Box(
        modifier = modifier
            .clip(shape)
            .background(customColors.glassSurface)
            .padding(Dimens.SpacingMedium)
    ) {
        content()
    }
}
