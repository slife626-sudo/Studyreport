package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Light Palette — Warm Academic Editorial
val PrimaryTeal = Color(0xFF0E5A52)
val OnPrimaryTeal = Color(0xFFFFFFFF)
val PrimaryContainerMint = Color(0xFFD4EEE9)
val OnPrimaryContainerMint = Color(0xFF072B27)

val SecondaryAmber = Color(0xFFC27514)
val OnSecondaryAmber = Color(0xFFFFFFFF)
val SecondaryContainerCream = Color(0xFFFFECCC)
val OnSecondaryContainerCream = Color(0xFF3E2200)

val TertiaryIndigo = Color(0xFF2D4C7E)
val OnTertiaryIndigo = Color(0xFFFFFFFF)
val TertiaryContainerMist = Color(0xFFDCE6F7)
val OnTertiaryContainerMist = Color(0xFF102447)

val ErrorBrick = Color(0xFFBA342B)
val OnErrorBrick = Color(0xFFFFFFFF)
val ErrorContainerBlush = Color(0xFFFFDFDC)
val OnErrorContainerBlush = Color(0xFF440B07)

val BackgroundIvory = Color(0xFFF6F5EF)
val OnBackgroundInk = Color(0xFF1B2321)
val SurfaceWhite = Color(0xFFFFFFFF)
val OnSurfaceInk = Color(0xFF1B2321)
val SurfaceVariantSand = Color(0xFFECEAE1)
val OnSurfaceVariantSlate = Color(0xFF515C59)
val OutlineStone = Color(0xFFD8D4C9)
val OutlineVariantSoft = Color(0xFFE6E3D9)

// Dark Palette — Serene Night Study
val DarkPrimaryTeal = Color(0xFF6CD6C8)
val DarkOnPrimaryTeal = Color(0xFF003731)
val DarkPrimaryContainer = Color(0xFF0C4841)
val DarkOnPrimaryContainer = Color(0xFFC8F5ED)

val DarkSecondaryAmber = Color(0xFFF5BD67)
val DarkOnSecondaryAmber = Color(0xFF442800)
val DarkSecondaryContainer = Color(0xFF5D3A03)
val DarkOnSecondaryContainer = Color(0xFFFFE4B5)

val DarkTertiaryIndigo = Color(0xFF9EBDF0)
val DarkOnTertiaryIndigo = Color(0xFF132D57)
val DarkTertiaryContainer = Color(0xFF233D67)
val DarkOnTertiaryContainer = Color(0xFFDCE7FA)

val DarkBackground = Color(0xFF0F1716)
val DarkOnBackground = Color(0xFFE5EAE8)
val DarkSurface = Color(0xFF16211F)
val DarkOnSurface = Color(0xFFE5EAE8)
val DarkSurfaceVariant = Color(0xFF22302D)
val DarkOnSurfaceVariant = Color(0xFFB3C0BC)
val DarkOutline = Color(0xFF364743)
val DarkOutlineVariant = Color(0xFF263632)

// Subject Accent Swatches
val AccentTeal = Color(0xFF0E5A52)
val AccentAmber = Color(0xFFC87A19)
val AccentIndigo = Color(0xFF2E4A7D)
val AccentCoral = Color(0xFFC04E3C)
val AccentSage = Color(0xFF3D7A52)
val AccentPlum = Color(0xFF7B436E)

fun subjectAccentColor(colorKey: String): Color = when (colorKey) {
    "amber" -> AccentAmber
    "indigo" -> AccentIndigo
    "coral" -> AccentCoral
    "sage" -> AccentSage
    "plum" -> AccentPlum
    else -> AccentTeal
}
