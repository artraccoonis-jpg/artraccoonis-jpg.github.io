package io.github.artraccoonis.studio.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Bg = Color(0xFF0B0A10)
val Card = Color(0xFF16131F)
val Card2 = Color(0xFF1E1A2A)
val Txt = Color(0xFFECE8F4)
val Muted = Color(0xFFA9A2BA)
val Violet = Color(0xFFC04DFF)
val Cyan = Color(0xFF3DE0FF)

/** Те же четыре акцента, что на сайте. */
val Accents = listOf(Color(0xFFFF8A3D), Color(0xFFC04DFF), Color(0xFF3DE0FF), Color(0xFFFF4D8D))

fun accentBrush(accent: Color) = Brush.linearGradient(listOf(accent, Violet))

private val base = Typography()
private val AppTypography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun ArtRaccoonTheme(accentIndex: Int, content: @Composable () -> Unit) {
    val accent by animateColorAsState(Accents[accentIndex.coerceIn(0, Accents.lastIndex)], tween(500), label = "accent")
    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = Color(0xFF120E18),
        primaryContainer = accent.copy(alpha = 0.22f).compositeOver(Card),
        onPrimaryContainer = Txt,
        secondary = Violet,
        onSecondary = Color.White,
        secondaryContainer = Card2,
        onSecondaryContainer = Txt,
        tertiary = Cyan,
        background = Bg,
        onBackground = Txt,
        surface = Bg,
        onSurface = Txt,
        surfaceVariant = Card,
        onSurfaceVariant = Muted,
        surfaceContainerLowest = Bg,
        surfaceContainerLow = Card,
        surfaceContainer = Card,
        surfaceContainerHigh = Card2,
        surfaceContainerHighest = Color(0xFF282338),
        outline = Color(0xFF3A3448),
        outlineVariant = Color(0xFF2A2536),
    )
    MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
}

private fun Color.compositeOver(bg: Color): Color {
    val a = alpha
    return Color(red * a + bg.red * (1 - a), green * a + bg.green * (1 - a), blue * a + bg.blue * (1 - a), 1f)
}
