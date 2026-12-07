package io.github.artraccoonis.studio.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import io.github.artraccoonis.studio.ui.theme.Accents

/** Варианты логотипа (показываются на выбор; основной — [LogoStyle.FACE]). */
enum class LogoStyle { FACE, MASK, RING }

/** Пути мордочки енота в координатах 100×100 (те же, что в иконке приложения). */
object RaccoonPaths {
    const val EAR_L = "M21,44 L23,17 Q24,10 31,13 L46,29 Z"
    const val EAR_R = "M79,44 L77,17 Q76,10 69,13 L54,29 Z"
    const val EAR_IN_L = "M26,34 L27,20 Q28,17 31,19 L39,28 Z"
    const val EAR_IN_R = "M74,34 L73,20 Q72,17 69,19 L61,28 Z"
    const val HEAD = "M50,24 C71,24 86,36 88,53 C90,70 72,85 50,85 C28,85 10,70 12,53 C14,36 29,24 50,24 Z"
    const val STRIPE = "M45,25 Q50,40 50,46 Q50,40 55,25 Z"
    const val MASK = "M13,52 C19,40 36,38 50,47 C64,38 81,40 87,52 C83,64 68,67 57,60 C53,58 47,58 43,60 C32,67 17,64 13,52 Z"
    const val NOSE = "M44,65 Q50,61 56,65 Q53,71 50,71 Q47,71 44,65 Z"
    const val MOUTH = "M50,71 L50,74 M50,74 Q46,78 42,75 M50,74 Q54,78 58,75"
    const val SPARKLE = "M0,-10 Q1.6,-1.6 10,0 Q1.6,1.6 0,10 Q-1.6,1.6 -10,0 Q-1.6,-1.6 0,-10 Z"
}

private val Ink = Color(0xFF17121F)
private val Fur = Color(0xFFF6F1FA)
private val FurShade = Color(0xFFD9D0E6)

private fun p(d: String): Path = PathParser().parsePathString(d).toPath()

private class FacePaths {
    val earL = p(RaccoonPaths.EAR_L); val earR = p(RaccoonPaths.EAR_R)
    val earInL = p(RaccoonPaths.EAR_IN_L); val earInR = p(RaccoonPaths.EAR_IN_R)
    val head = p(RaccoonPaths.HEAD); val stripe = p(RaccoonPaths.STRIPE); val mask = p(RaccoonPaths.MASK)
    val nose = p(RaccoonPaths.NOSE); val mouth = p(RaccoonPaths.MOUTH); val sparkle = p(RaccoonPaths.SPARKLE)
}

/**
 * Логотип ArtRaccoon: мордочка енота на «живом» градиенте.
 * [animated] — градиент медленно переливается, искорка мерцает, енот иногда моргает.
 */
@Composable
fun ArtRaccoonLogo(modifier: Modifier = Modifier, style: LogoStyle = LogoStyle.FACE, animated: Boolean = true) {
    val paths = remember { FacePaths() }
    val t = rememberInfiniteTransition(label = "logo")
    val spin by if (animated) t.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "spin") else remember { mutableFloat(25f) }
    val twinkle by if (animated) t.animateFloat(0.55f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "tw") else remember { mutableFloat(1f) }
    // моргание: большую часть цикла глаза открыты, на ~150 мс закрываются
    val blinkPhase by if (animated) t.animateFloat(0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "blink") else remember { mutableFloat(0f) }
    val blink = if (blinkPhase in 0.93f..0.97f) 0.12f else 1f

    Canvas(modifier) {
        val s = size.minDimension / 100f
        when (style) {
            LogoStyle.FACE -> {
                squircle(spin)
                scale(s * 0.86f, pivot = Offset.Zero) { translate(8.1f, 9f) { face(paths, blink) } }
                sparkle(paths, s, Offset(84f, 17f), 0.55f * twinkle)
            }
            LogoStyle.MASK -> {
                squircle(spin)
                scale(s, pivot = Offset.Zero) {
                    translate(0f, -2f) {
                        scale(1.12f, pivot = Offset(50f, 52f)) {
                            drawPath(paths.mask, Fur)
                            eyes(blink, pupil = Ink, white = Color.Transparent, holes = true, spin = spin)
                        }
                    }
                }
                sparkle(paths, s, Offset(80f, 22f), 0.7f * twinkle)
                sparkle(paths, s, Offset(22f, 78f), 0.38f * (1.55f - twinkle))
            }
            LogoStyle.RING -> {
                drawCircle(Ink)
                val r = size.minDimension / 2f
                rotate(spin / 2f) {
                    val n = 12
                    for (i in 0 until n) {
                        drawArc(
                            color = if (i % 2 == 0) Accents[(i / 2) % Accents.size] else Color(0xFF2A2338),
                            startAngle = i * 360f / n + 2f, sweepAngle = 360f / n - 4f, useCenter = false,
                            topLeft = Offset(r * 0.09f, r * 0.09f), size = Size(r * 1.82f, r * 1.82f),
                            style = Stroke(width = r * 0.13f),
                        )
                    }
                }
                scale(s * 0.62f, pivot = Offset.Zero) { translate(30.6f, 33f) { face(paths, blink) } }
            }
        }
    }
}

private fun mutableFloat(v: Float) = androidx.compose.runtime.mutableFloatStateOf(v)

private fun DrawScope.squircle(spin: Float) {
    val r = size.minDimension * 0.3f
    drawRoundRect(
        brush = Brush.sweepGradient(Accents + Accents.first(), center = center),
        cornerRadius = CornerRadius(r, r),
    )
    // поворот градиента — рисуем поверх второй слой с повёрнутой «подсветкой»
    rotate(spin) {
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), center = Offset(size.width * 0.3f, size.height * 0.25f), radius = size.minDimension * 0.6f),
        )
    }
    drawRoundRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0x33000000))), cornerRadius = CornerRadius(r, r))
}

private fun DrawScope.face(paths: FacePaths, blink: Float) {
    drawPath(paths.earL, Fur); drawPath(paths.earR, Fur)
    drawPath(paths.earInL, Ink); drawPath(paths.earInR, Ink)
    drawPath(paths.head, Fur)
    // светлая «щека» снизу, чуть темнее лба — объём
    drawOval(FurShade.copy(alpha = 0.55f), topLeft = Offset(30f, 62f), size = Size(40f, 22f))
    drawPath(paths.stripe, Ink.copy(alpha = 0.85f))
    drawPath(paths.mask, Ink)
    eyes(blink, pupil = Ink, white = Fur, holes = false, spin = 0f)
    drawPath(paths.nose, Ink)
    drawPath(paths.mouth, Ink, style = Stroke(width = 2.2f))
}

private fun DrawScope.eyes(blink: Float, pupil: Color, white: Color, holes: Boolean, spin: Float) {
    for (x in listOf(33.5f, 66.5f)) {
        val c = Offset(x, 51.5f)
        scale(1f, blink, pivot = c) {
            if (holes) {
                drawCircle(Brush.sweepGradient(Accents + Accents.first(), center = c), radius = 6.2f, center = c)
                drawCircle(Ink, radius = 3.2f, center = c + Offset(0.6f, 0.4f))
            } else {
                drawCircle(white, radius = 5.6f, center = c)
                drawCircle(pupil, radius = 3.3f, center = c + Offset(0.7f, 0.5f))
            }
            drawCircle(Color.White, radius = 1.3f, center = c + Offset(-1.2f, -1.6f))
        }
    }
}

private fun DrawScope.sparkle(paths: FacePaths, s: Float, at: Offset, k: Float) {
    translate(at.x * s, at.y * s) { scale(s * k, pivot = Offset.Zero) { drawPath(paths.sparkle, Color.White) } }
}

/** Надпись «ArtRaccoon» с переливающимся градиентом. */
@Composable
fun animatedBrush(speedMs: Int = 4000): Brush {
    val t = rememberInfiniteTransition(label = "brush")
    val x by t.animateFloat(0f, 1f, infiniteRepeatable(tween(speedMs, easing = LinearEasing), RepeatMode.Reverse), label = "x")
    val w = 600f
    return Brush.linearGradient(Accents + Accents.first(), start = Offset(-w * x, 0f), end = Offset(w * (1.6f - x), 60f))
}

fun TextStyle.withBrush(b: Brush) = merge(TextStyle(brush = b))
