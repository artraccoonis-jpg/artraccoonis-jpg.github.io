package io.github.artraccoonis.studio.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import io.github.artraccoonis.studio.R
import io.github.artraccoonis.studio.ui.theme.Accents

/**
 * Логотип ArtRaccoon — енотодевочка.
 * [emblem] = true — полная эмблема с лентой «ARTRACCOON» (меню), иначе круглый портрет
 * с переливающимся кольцом (строка сверху, шапки). [animated] — кольцо крутится, эмблема «дышит».
 */
@Composable
fun ArtRaccoonLogo(modifier: Modifier = Modifier, emblem: Boolean = false, animated: Boolean = true) {
    val t = rememberInfiniteTransition(label = "logo")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "spin")
    val breathe by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "br")
    if (emblem) {
        Box(modifier.drawBehind {
            // мягкое розовое свечение за эмблемой, как неон рамки
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFF6FB5).copy(alpha = 0.18f + 0.14f * breathe), Color.Transparent), center = center, radius = size.minDimension * 0.6f))
        }) {
            Image(
                painterResource(R.drawable.logo_emblem), null,
                Modifier.fillMaxSize().graphicsLayer { val s = 1f + (if (animated) 0.025f * breathe else 0f); scaleX = s; scaleY = s },
            )
        }
    } else {
        Box(
            modifier.drawBehind {
                val sw = size.minDimension * 0.07f
                rotate(if (animated) spin else 30f) {
                    drawCircle(Brush.sweepGradient(Accents + Accents.first(), center = center), radius = size.minDimension / 2 - sw / 2, style = Stroke(sw))
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painterResource(R.drawable.logo_face), null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 0.86f; scaleY = 0.86f }.clip(CircleShape),
            )
        }
    }
}

/** Переливающийся градиент (используется в линии под верхней строкой). */
@Composable
fun animatedBrush(speedMs: Int = 4000): Brush {
    val t = rememberInfiniteTransition(label = "brush")
    val x by t.animateFloat(0f, 1f, infiniteRepeatable(tween(speedMs, easing = LinearEasing), RepeatMode.Reverse), label = "x")
    val w = 600f
    return Brush.linearGradient(Accents + Accents.first(), start = Offset(-w * x, 0f), end = Offset(w * (1.6f - x), 60f))
}

fun TextStyle.withBrush(b: Brush) = merge(TextStyle(brush = b))
