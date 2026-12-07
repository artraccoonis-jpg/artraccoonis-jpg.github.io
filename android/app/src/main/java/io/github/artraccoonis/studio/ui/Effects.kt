package io.github.artraccoonis.studio.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.artraccoonis.studio.data.Art
import io.github.artraccoonis.studio.ui.theme.Cyan
import io.github.artraccoonis.studio.ui.theme.Violet
import kotlin.math.sin
import kotlin.random.Random

// ---------------------------------------------------------------- масштаб интерфейса

/** Размер интерфейса: 0 — авто, 1 — мельче, 2 — обычный, 3 — крупнее. */
fun uiScaleFactor(setting: Int, widthDp: Int): Float = when (setting) {
    1 -> 0.86f
    2 -> 1f
    3 -> 1.12f
    // авто: на обычных телефонах (≈360–430 dp) интерфейс чуть компактнее, на планшетах как есть
    else -> if (widthDp >= 600) 1f else (widthDp / 440f).coerceIn(0.84f, 0.95f)
}

/**
 * Масштабирует всё приложение (отступы, шрифты, иконки) и не даёт системному «крупному шрифту»
 * ломать вёрстку: текст растёт не больше чем в 1,25 раза.
 */
@Composable
fun ScaledUi(setting: Int, content: @Composable () -> Unit) {
    val d = LocalDensity.current
    val w = LocalConfiguration.current.screenWidthDp
    val f = uiScaleFactor(setting, w)
    CompositionLocalProvider(LocalDensity provides Density(d.density * f, d.fontScale.coerceAtMost(1.25f)), content = content)
}

// ---------------------------------------------------------------- как на сайте

/** Переливающийся градиент заголовков — как h1 на сайте (оранжевый → золото → фиолет → голубой). */
@Composable
fun siteBrush(accent: Color, periodMs: Int = 5000): Brush {
    val x by rememberInfiniteTransition(label = "site").animateFloat(0f, 1f, infiniteRepeatable(tween(periodMs, easing = LinearEasing)), label = "x")
    val period = 1800f
    val colors = listOf(accent, Color(0xFFFFD36E), Violet, Cyan, accent)
    return Brush.linearGradient(colors, start = Offset(-period * x, 0f), end = Offset(period - period * x, 0f), tileMode = androidx.compose.ui.graphics.TileMode.Repeated)
}

/** Плывущая мозаика из артов на фоне (как фон шапки сайта). */
@Composable
fun DriftingMosaic(arts: List<Art>, modifier: Modifier = Modifier, columns: Int = 4, rows: Int = 2, alpha: Float = 0.38f) {
    if (arts.isEmpty()) return
    val t = rememberInfiniteTransition(label = "drift")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(16000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
    val sat = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.25f) }) }
    Column(modifier.graphicsLayer { this.alpha = alpha }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(rows) { r ->
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(columns) { c ->
                    val i = r * columns + c
                    val a = arts[i % arts.size]
                    val k = if (i % 2 == 0) p else 1f - p
                    Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(10.dp))) {
                        AsyncImage(
                            model = a.previewAsset, contentDescription = null, contentScale = ContentScale.Crop, colorFilter = sat,
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                val s = 1.03f + 0.07f * k
                                scaleX = s; scaleY = s
                                translationY = size.height * (0.04f - 0.08f * k)
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Плавное появление при прокрутке (как .rv на сайте): снизу на 24 dp и из прозрачности. */
fun Modifier.reveal(delayMs: Int = 0): Modifier = composed {
    var done by rememberSaveable { mutableStateOf(false) }
    val a = remember { Animatable(if (done) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!done) { kotlinx.coroutines.delay(delayMs.toLong()); a.animateTo(1f, tween(700, easing = FastOutSlowInEasing)); done = true }
    }
    graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 24.dp.toPx() }
}

/** Карточка как на сайте: градиент 160° и тонкая светлая рамка. */
fun Modifier.siteCard(shape: Shape = RoundedCornerShape(20.dp)): Modifier = this
    .clip(shape)
    .background(Brush.linearGradient(listOf(Color(0xFF1C1828), Color(0xFF120F19)), start = Offset(0f, 0f), end = Offset(400f, 1100f)))
    .border(1.dp, Color(0x14FFFFFF), shape)

/** Главная кнопка как на сайте: градиент, цветное свечение, приподнимается при нажатии. */
@Composable
fun GlowButton(
    onClick: () -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val lift by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 600f), label = "lift")
    val glow by rememberInfiniteTransition(label = "glow").animateFloat(0.25f, 0.55f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "g")
    val shape = RoundedCornerShape(18.dp)
    val on = enabled || busy
    Row(
        modifier
            .graphicsLayer { translationY = -3.dp.toPx() * lift; scaleX = 1f - 0.02f * lift; scaleY = 1f - 0.02f * lift }
            .then(if (on) Modifier.shadow(if (busy) 22.dp else 14.dp, shape, ambientColor = accent.copy(alpha = if (busy) glow else 0.35f), spotColor = accent.copy(alpha = if (busy) glow else 0.35f)) else Modifier)
            .clip(shape)
            .background(if (on) Brush.linearGradient(listOf(accent, Color(0xFFFFC46B))) else Brush.linearGradient(listOf(Color(0xFF2A2536), Color(0xFF2A2536))))
            .clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), enabled = enabled, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides if (on) Color(0xFF120E18) else Color(0xFF7D7690)) { content() }
    }
}

/** Тихие искорки, которые медленно поднимаются на фоне всего приложения. */
@Composable
fun Sparkles(modifier: Modifier = Modifier, count: Int = 34) {
    val stars = remember { List(count) { Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat()) } }
    val t by rememberInfiniteTransition(label = "sp").animateFloat(0f, 1f, infiniteRepeatable(tween(60000, easing = LinearEasing)), label = "t")
    val colors = listOf(Color.White, Color(0xFFFFD36E), Violet, Cyan)
    Canvas(modifier) {
        stars.forEachIndexed { i, (x, y, s) ->
            val yy = ((y - t * (0.6f + s)) % 1f + 1f) % 1f
            val tw = 0.5f + 0.5f * sin((t * 60f + i) * (1.2f + s))
            val r = (0.8f + 1.8f * s) * density
            drawCircle(colors[i % colors.size].copy(alpha = 0.10f + 0.30f * tw * s), r, Offset(x * size.width, yy * size.height))
        }
    }
}
