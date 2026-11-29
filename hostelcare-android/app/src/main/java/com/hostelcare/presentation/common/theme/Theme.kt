package com.hostelcare.presentation.common.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.hostelcare.data.local.preferences.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = PrimaryDark,
    secondary = SecondaryTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = SecondaryDark,
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    error = ErrorLight,
    onError = Color.White,
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0)
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryLight,
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = PrimaryDark,
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = SecondaryLight,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = SecondaryDark,
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF082F49),
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    error = ErrorDark,
    onError = Color.White,
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF334155)
)

/**
 * Custom Design Tokens for Glassmorphism & Status indicators
 */
@Immutable
data class HostelCareCustomColors(
    val glassSurface: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val statusOpen: Color,
    val statusAssigned: Color,
    val statusInProgress: Color,
    val statusResolved: Color,
    val statusReopened: Color,
    val statusClosed: Color,
    val statusEscalated: Color,
    val priorityLow: Color,
    val priorityMedium: Color,
    val priorityHigh: Color,
    val priorityCritical: Color
)

val LocalHostelCareCustomColors = staticCompositionLocalOf {
    HostelCareCustomColors(
        glassSurface = GlassSurfaceLight,
        glassBorder = GlassBorderLight,
        glassHighlight = GlassHighlightLight,
        textPrimary = TextPrimaryLight,
        textSecondary = TextSecondaryLight,
        textMuted = TextMutedLight,
        statusOpen = StatusOpen,
        statusAssigned = StatusAssigned,
        statusInProgress = StatusInProgress,
        statusResolved = StatusResolved,
        statusReopened = StatusReopened,
        statusClosed = StatusClosed,
        statusEscalated = StatusEscalated,
        priorityLow = PriorityLow,
        priorityMedium = PriorityMedium,
        priorityHigh = PriorityHigh,
        priorityCritical = PriorityCritical
    )
}

@Composable
fun HostelCareTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    fontScaleMultiplier: Float = 1.0f,
    darkTheme: Boolean = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    },
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val customColors = if (darkTheme) {
        HostelCareCustomColors(
            glassSurface = GlassSurfaceDark,
            glassBorder = GlassBorderDark,
            glassHighlight = GlassHighlightDark,
            textPrimary = TextPrimaryDark,
            textSecondary = TextSecondaryDark,
            textMuted = TextMutedDark,
            statusOpen = StatusOpen,
            statusAssigned = StatusAssigned,
            statusInProgress = StatusInProgress,
            statusResolved = StatusResolved,
            statusReopened = StatusReopened,
            statusClosed = StatusClosed,
            statusEscalated = StatusEscalated,
            priorityLow = PriorityLow,
            priorityMedium = PriorityMedium,
            priorityHigh = PriorityHigh,
            priorityCritical = PriorityCritical
        )
    } else {
        HostelCareCustomColors(
            glassSurface = GlassSurfaceLight,
            glassBorder = GlassBorderLight,
            glassHighlight = GlassHighlightLight,
            textPrimary = TextPrimaryLight,
            textSecondary = TextSecondaryLight,
            textMuted = TextMutedLight,
            statusOpen = StatusOpen,
            statusAssigned = StatusAssigned,
            statusInProgress = StatusInProgress,
            statusResolved = StatusResolved,
            statusReopened = StatusReopened,
            statusClosed = StatusClosed,
            statusEscalated = StatusEscalated,
            priorityLow = PriorityLow,
            priorityMedium = PriorityMedium,
            priorityHigh = PriorityHigh,
            priorityCritical = PriorityCritical
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * fontScaleMultiplier).coerceIn(0.75f, 2.0f)
    )

    CompositionLocalProvider(
        LocalHostelCareCustomColors provides customColors,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = Shapes,
            typography = Typography,
            content = content
        )
    }
}

// Access helper for custom colors
val MaterialTheme.customColors: HostelCareCustomColors
    @Composable
    get() = LocalHostelCareCustomColors.current
