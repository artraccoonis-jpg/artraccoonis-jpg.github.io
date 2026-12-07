package io.github.artraccoonis.studio.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.artraccoonis.studio.data.Art
import io.github.artraccoonis.studio.ui.theme.Card
import io.github.artraccoonis.studio.ui.theme.Muted

/** Название арта с учётом языка устройства. */
@Composable
fun Art.displayTitle(): String {
    val locale = LocalConfiguration.current.locales[0]
    return title(locale, stringResource(category.label))
}

/** Картинка арта: сначала встроенное превью (мгновенно и офлайн), поверх — с сайта. */
@Composable
fun ArtThumb(
    art: Art,
    modifier: Modifier = Modifier,
    full: Boolean = false,
    contentScale: ContentScale = ContentScale.Crop,
    bg: Color = Card,
) {
    Box(modifier.background(bg)) {
        AsyncImage(
            model = art.previewAsset,
            contentDescription = null,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
        )
        AsyncImage(
            model = if (full) art.fullUrl else art.thumbUrl,
            contentDescription = art.t,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun ArtTile(art: Art, isFav: Boolean, onClick: () -> Unit, onFav: () -> Unit, modifier: Modifier = Modifier) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = 0.6f), label = "press")
    val haptic = LocalHapticFeedback.current
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = src, indication = null, onClick = onClick),
    ) {
        ArtThumb(art, Modifier.fillMaxWidth().aspectRatioSafe(art.ratio).graphicsLayer { val z = 1f + (1f - scale) * 1.25f; scaleX = z; scaleY = z })
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(0.62f to Color.Transparent, 1f to Color(0xCC000000))),
        )
        Text(
            art.displayTitle(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, end = 44.dp, bottom = 10.dp),
        )
        FavButton(isFav, Modifier.align(Alignment.BottomEnd).padding(6.dp)) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onFav()
        }
    }
}

@Composable
fun FavButton(isFav: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val s by animateFloatAsState(if (isFav) 1.15f else 1f, spring(dampingRatio = 0.35f, stiffness = 500f), label = "fav")
    Box(
        modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(0x66000000))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = null,
            tint = if (isFav) Color(0xFFFF4D8D) else Color.White,
            modifier = Modifier.size(19.dp).graphicsLayer { scaleX = s; scaleY = s },
        )
    }
}

fun Modifier.aspectRatioSafe(r: Float) = this.aspectRatio(r.coerceIn(0.5f, 1.4f))

@Composable
fun SectionHeader(kicker: String, title: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Text(kicker.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun MutedText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = Muted, modifier = modifier)
}
