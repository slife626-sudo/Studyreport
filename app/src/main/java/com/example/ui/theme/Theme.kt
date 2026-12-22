package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimaryTeal,
    onPrimary = DarkOnPrimaryTeal,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondaryAmber,
    onSecondary = DarkOnSecondaryAmber,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiaryIndigo,
    onTertiary = DarkOnTertiaryIndigo,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorBrick,
    onError = OnErrorBrick,
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryTeal,
    onPrimary = OnPrimaryTeal,
    primaryContainer = PrimaryContainerMint,
    onPrimaryContainer = OnPrimaryContainerMint,
    secondary = SecondaryAmber,
    onSecondary = OnSecondaryAmber,
    secondaryContainer = SecondaryContainerCream,
    onSecondaryContainer = OnSecondaryContainerCream,
    tertiary = TertiaryIndigo,
    onTertiary = OnTertiaryIndigo,
    tertiaryContainer = TertiaryContainerMist,
    onTertiaryContainer = OnTertiaryContainerMist,
    error = ErrorBrick,
    onError = OnErrorBrick,
    errorContainer = ErrorContainerBlush,
    onErrorContainer = OnErrorContainerBlush,
    background = BackgroundIvory,
    onBackground = OnBackgroundInk,
    surface = SurfaceWhite,
    onSurface = OnSurfaceInk,
    surfaceVariant = SurfaceVariantSand,
    onSurfaceVariant = OnSurfaceVariantSlate,
    outline = OutlineStone,
    outlineVariant = OutlineVariantSoft,
)

val ProstutiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ProstutiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = ProstutiShapes,
        content = content,
    )
}
