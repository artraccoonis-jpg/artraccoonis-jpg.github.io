package io.github.artraccoonis.studio.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import io.github.artraccoonis.studio.R
import io.github.artraccoonis.studio.data.Art
import io.github.artraccoonis.studio.ui.theme.Muted
import io.github.artraccoonis.studio.util.ArtActions
import io.github.artraccoonis.studio.util.WallpaperTarget
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ViewerScreen(
    request: ViewerRequest,
    favorites: Set<String>,
    slideSeconds: Int,
    onFav: (Art) -> Unit,
    onMessage: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val arts = request.arts
    val pager = rememberPagerState(initialPage = request.start) { arts.size }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var chrome by remember { mutableStateOf(true) }
    var playing by remember { mutableStateOf(request.slideshow) }
    var zoomed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var askWallpaper by remember { mutableStateOf(false) }
    val art = arts[pager.currentPage.coerceIn(0, arts.lastIndex)]

    BackHandler(onBack = onClose)

    // Фон подстраивается под цвета текущего арта
    var tint by remember { mutableStateOf(Color(0xFF0B0A10)) }
    val bg by animateColorAsState(tint, tween(700), label = "bg")
    LaunchedEffect(art.f) {
        val res = context.imageLoader.execute(
            ImageRequest.Builder(context).data(art.thumbUrl).allowHardware(false).size(96).build(),
        )
        val bmp = (res as? SuccessResult)?.image?.toBitmap() ?: return@LaunchedEffect
        val p = Palette.from(bmp).generate()
        val sw = p.darkMutedSwatch ?: p.darkVibrantSwatch ?: p.dominantSwatch ?: return@LaunchedEffect
        val c = Color(sw.rgb)
        tint = Color(c.red * 0.35f, c.green * 0.35f, c.blue * 0.35f)
    }

    // Слайдшоу
    val progress = remember { Animatable(0f) }
    LaunchedEffect(playing, pager.currentPage, slideSeconds) {
        progress.snapTo(0f)
        if (!playing) return@LaunchedEffect
        progress.animateTo(1f, tween(slideSeconds * 1000, easing = LinearEasing))
        pager.animateScrollToPage((pager.currentPage + 1) % arts.size, animationSpec = tween(700))
    }
    LaunchedEffect(playing) { if (playing) chrome = false }

    // Полноэкранный режим, пока интерфейс скрыт; экран не гаснет во время слайдшоу
    val view = LocalView.current
    DisposableEffect(chrome, playing) {
        val window = (view.context as? Activity)?.window
        val ctl = window?.let { WindowCompat.getInsetsController(it, view) }
        if (!chrome) {
            ctl?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            ctl?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            ctl?.show(WindowInsetsCompat.Type.systemBars())
        }
        view.keepScreenOn = playing
        onDispose {
            ctl?.show(WindowInsetsCompat.Type.systemBars())
            view.keepScreenOn = false
        }
    }

    fun act(block: suspend () -> Boolean, ok: Int, fail: Int) {
        if (busy) return
        busy = true
        scope.launch {
            val r = block()
            busy = false
            onMessage(if (r) ok else fail)
        }
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(bg, Color.Black)))) {
        HorizontalPager(
            state = pager,
            beyondViewportPageCount = 1,
            userScrollEnabled = !zoomed,
            key = { arts[it].f },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            ZoomableArt(
                arts[page],
                isCurrent = page == pager.currentPage,
                onZoom = { if (page == pager.currentPage) zoomed = it },
                onTap = { chrome = !chrome; if (chrome) playing = false },
            )
        }

        // Верхняя панель
        AnimatedVisibility(
            chrome,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent)))
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White) }
                Column(Modifier.weight(1f)) {
                    Text(art.displayTitle(), style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(art.category.emoji + " " + stringResource(art.category.label), style = MaterialTheme.typography.bodySmall, color = Muted)
                }
                Text(
                    "${pager.currentPage + 1} / ${arts.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0x55000000)).padding(horizontal = 12.dp, vertical = 6.dp),
                )
                Spacer(Modifier.width(10.dp))
            }
        }

        // Полоса прогресса слайдшоу
        if (playing) {
            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier.fillMaxWidth().height(3.dp).align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.statusBars),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.Transparent,
                drawStopIndicator = {},
            )
        }

        // Нижняя панель действий
        AnimatedVisibility(
            chrome,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            val isFav = art.f in favorites
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD000000))))
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(top = 28.dp, bottom = 10.dp, start = 6.dp, end = 6.dp),
            ) {
                Action(
                    if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    stringResource(R.string.tab_favorites),
                    tint = if (isFav) Color(0xFFFF4D8D) else Color.White,
                ) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onFav(art) }
                Action(Icons.Default.Download, stringResource(R.string.download)) {
                    act({ ArtActions.saveToGallery(context, art.fullUrl, art.id) }, R.string.saved_to_gallery, R.string.save_failed)
                }
                Action(Icons.Default.Wallpaper, stringResource(R.string.wallpaper)) { askWallpaper = true }
                val shareText = stringResource(R.string.share_text, art.displayTitle()) + "\n" + art.u
                Action(Icons.Default.Share, stringResource(R.string.share)) {
                    act({ ArtActions.shareImage(context, art.fullUrl, art.id, shareText) }, 0, R.string.save_failed)
                }
                Action(Icons.AutoMirrored.Filled.Send, stringResource(R.string.telegram)) { ArtActions.openUrl(context, art.u) }
                Action(
                    if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    stringResource(if (playing) R.string.pause else R.string.slideshow),
                ) { playing = !playing }
            }
        }

        if (busy) {
            Box(Modifier.align(Alignment.Center).clip(RoundedCornerShape(20.dp)).background(Color(0xAA000000)).padding(22.dp)) {
                CircularProgressIndicator()
            }
        }
    }

    if (askWallpaper) {
        AlertDialog(
            onDismissRequest = { askWallpaper = false },
            title = { Text(stringResource(R.string.wallpaper_title)) },
            text = {
                Column {
                    listOf(
                        WallpaperTarget.HOME to R.string.wallpaper_home,
                        WallpaperTarget.LOCK to R.string.wallpaper_lock,
                        WallpaperTarget.BOTH to R.string.wallpaper_both,
                    ).forEach { (t, label) ->
                        Text(
                            stringResource(label),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    askWallpaper = false
                                    act({ ArtActions.setWallpaper(context, art.fullUrl, t) }, R.string.wallpaper_done, R.string.wallpaper_failed)
                                }
                                .padding(vertical = 14.dp, horizontal = 8.dp),
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { askWallpaper = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Action(icon: ImageVector, label: String, tint: Color = Color.White, onClick: () -> Unit) {
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp, fontSize = 11.sp),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Арт с зумом щипком и двойным тапом; при обычном масштабе свайп листает дальше. */
@Composable
private fun ZoomableArt(art: Art, isCurrent: Boolean, onZoom: (Boolean) -> Unit, onTap: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val animScale by animateFloatAsState(scale, tween(160), label = "z")

    fun clamp(o: Offset, s: Float): Offset {
        val mx = size.width * (s - 1f) / 2f
        val my = size.height * (s - 1f) / 2f
        return Offset(o.x.coerceIn(-mx, mx), o.y.coerceIn(-my, my))
    }

    LaunchedEffect(isCurrent) { if (!isCurrent) { scale = 1f; offset = Offset.Zero } }
    LaunchedEffect(scale) { onZoom(scale > 1.01f) }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { size = it }
            .pointerInput(art.f) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { pos ->
                        if (scale > 1.01f) {
                            scale = 1f; offset = Offset.Zero
                        } else {
                            scale = 2.5f
                            val c = Offset(size.width / 2f, size.height / 2f)
                            offset = clamp((c - pos) * 1.5f, 2.5f)
                        }
                    },
                )
            }
            .pointerInput(art.f) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val fingers = event.changes.count { it.pressed }
                        if (fingers > 1 || scale > 1.01f) {
                            val ns = (scale * event.calculateZoom()).coerceIn(1f, 5f)
                            offset = clamp(offset + event.calculatePan(), ns)
                            scale = ns
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                    if (scale < 1.05f) { scale = 1f; offset = Offset.Zero }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        ArtThumb(
            art,
            full = true,
            contentScale = ContentScale.Fit,
            bg = Color.Transparent,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = animScale; scaleY = animScale
                    translationX = offset.x; translationY = offset.y
                },
        )
    }
}
