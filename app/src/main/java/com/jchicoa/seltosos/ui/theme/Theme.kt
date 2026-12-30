package com.jchicoa.seltosos.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.jchicoa.seltosos.model.AccentColor
import com.jchicoa.seltosos.model.CabinTheme

private val SeltosShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Tema de cabina SeltosOs Pro: 7 temas (Redline, HUD, Pulse, Aurora, Cobalt,
 * Faro, Carbon) combinables con 10 colores de acento.
 */
@Composable
fun SeltosOsProTheme(
    cabinTheme: CabinTheme = CabinTheme.CARBON,
    accent: AccentColor = AccentColor.ELECTRIC_BLUE,
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = accent.color,
        onPrimary = Color(0xFF05070A),
        primaryContainer = cabinTheme.elevated,
        onPrimaryContainer = accent.color,
        secondary = cabinTheme.primary,
        onSecondary = TelemetryWhite,
        secondaryContainer = cabinTheme.surface,
        onSecondaryContainer = TelemetryWhite,
        tertiary = PemexGold,
        onTertiary = Color(0xFF05070A),
        background = cabinTheme.background,
        onBackground = TelemetryWhite,
        surface = cabinTheme.surface,
        onSurface = TelemetryWhite,
        surfaceVariant = cabinTheme.elevated,
        onSurfaceVariant = SlateLabel,
        outline = cabinTheme.border,
        outlineVariant = cabinTheme.border,
        error = PemexRed,
        onError = TelemetryWhite
    )
    MaterialTheme(
        colorScheme = scheme,
        typography = SeltosTypography,
        shapes = SeltosShapes,
        content = content
    )
}

/** Alias histórico (Android Auto / previews). */
@Composable
fun SeltosMateTheme(content: @Composable () -> Unit) = SeltosOsProTheme(content = content)
