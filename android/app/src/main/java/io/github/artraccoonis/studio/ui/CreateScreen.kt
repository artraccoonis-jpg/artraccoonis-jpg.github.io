package io.github.artraccoonis.studio.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import io.github.artraccoonis.studio.R
import io.github.artraccoonis.studio.data.BOT_USERNAME
import io.github.artraccoonis.studio.data.BotArt
import io.github.artraccoonis.studio.data.GenItem
import io.github.artraccoonis.studio.data.Me
import io.github.artraccoonis.studio.ui.theme.Card
import io.github.artraccoonis.studio.ui.theme.Card2
import io.github.artraccoonis.studio.ui.theme.Muted
import io.github.artraccoonis.studio.ui.theme.Violet
import io.github.artraccoonis.studio.ui.theme.accentBrush
import io.github.artraccoonis.studio.util.ArtActions
import io.github.artraccoonis.studio.util.WallpaperTarget
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date

private const val MAX_PROMPT = 1500
private val W = Modifier.widthIn(max = 720.dp).fillMaxWidth()

@Composable
fun CreateScreen(bottomPadding: PaddingValues, onMessage: (Int) -> Unit, onText: (String) -> Unit = {}, vm: BotViewModel = viewModel()) {
    val mode by vm.mode.collectAsState()
    val prompt by vm.prompt.collectAsState()
    val me by vm.me.collectAsState()
    val style by vm.style.collectAsState()
    val size by vm.size.collectAsState()
    val current by vm.current.collectAsState()
    val arts by vm.arts.collectAsState()
    val images by vm.images.collectAsState()
    val sending by vm.sending.collectAsState()
    val linking by vm.linking.collectAsState()
    val name by vm.accountName.collectAsState()
    val tgHistory by vm.tgHistory.collectAsState()
    val msg by vm.message.collectAsState()
    val msgRes by vm.messageRes.collectAsState()
    val ideas = stringArrayResource(R.array.bot_ideas_list)
    var openArt by remember { mutableStateOf<BotArt?>(null) }
    val context = LocalContext.current

    LaunchedEffect(msg) { msg?.let { onText(it); vm.message.value = null } }
    LaunchedEffect(msgRes) { msgRes?.let { onMessage(it); vm.messageRes.value = null } }
    // вернулись из Telegram (оплата, вход) — обновить баланс
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (mode == BotMode.READY) vm.refresh() }

    val ready = mode == BotMode.READY
    val out = me?.wallet?.let { it.left <= 0 && it.bonus <= 0 && it.paid <= 0 } == true

    // новая генерация — прокрутить к карточке результата (она сразу под шапкой)
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(current?.job) { if (current != null && ready) list.animateScrollToItem(1) }

    LazyColumn(
        Modifier.fillMaxSize().imePadding(),
        state = list,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding.calculateBottomPadding() + 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "head") { Header(if (ready) me else null, name, onLogout = { vm.logout() }) }

        if (mode == BotMode.LOGIN) item(key = "login") {
            LoginCard(linking, onLogin = vm::login, onCancel = vm::cancelLogin)
        }

        current?.let { c ->
            if (ready) item(key = "current") {
                CurrentCard(c, onCancel = vm::cancelCurrent, onClose = vm::dismissCurrent, onMessage = onMessage, onOpen = { f -> openArt = BotArt(c.job, raw = c.prompt).also { vm.images.value = vm.images.value + (c.job to f) } })
            }
        }

        if (ready && me != null) item(key = "opts") {
            Options(me!!, style, size, onStyle = { vm.style.value = it }, onSize = { vm.size.value = it })
        }

        item(key = "input") {
            Column(W) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { vm.prompt.value = it.take(MAX_PROMPT) },
                    placeholder = { Text(stringResource(R.string.bot_prompt_hint)) },
                    minLines = 3,
                    maxLines = 7,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Card,
                        focusedContainerColor = Card,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    trailingIcon = if (prompt.isNotEmpty()) ({ IconButton(onClick = { vm.prompt.value = "" }) { Icon(Icons.Default.Close, null) } }) else null,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Text("💡 " + stringResource(R.string.bot_ideas).uppercase(), style = MaterialTheme.typography.labelSmall, color = Muted)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ideas.toList()) { idea ->
                        SuggestionChip(
                            onClick = { vm.prompt.value = idea },
                            label = { Text(idea, maxLines = 2, modifier = Modifier.widthIn(max = 220.dp).padding(vertical = 6.dp)) },
                            shape = RoundedCornerShape(50),
                            colors = SuggestionChipDefaults.suggestionChipColors(containerColor = Card),
                            border = null,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                val enabled = !sending && when (mode) {
                    BotMode.LOGIN -> !linking
                    BotMode.READY -> prompt.isNotBlank() && !out && current?.active != true
                    BotMode.TELEGRAM -> prompt.isNotBlank()
                    BotMode.LOADING -> false
                }
                GlowButton(
                    onClick = { if (mode == BotMode.LOGIN) vm.login() else vm.generate() },
                    accent = MaterialTheme.colorScheme.primary,
                    enabled = enabled,
                    busy = sending || current?.active == true,
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                ) {
                    if (sending || mode == BotMode.LOADING) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Color(0xFF120E18))
                    } else {
                        Icon(if (mode == BotMode.TELEGRAM) Icons.AutoMirrored.Filled.Send else Icons.Default.AutoAwesome, null)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(
                                when (mode) {
                                    BotMode.TELEGRAM -> R.string.bot_send_tg
                                    BotMode.LOGIN -> R.string.bot_login_btn
                                    else -> R.string.bot_generate
                                },
                            ),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                if (ready && me != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (out) stringResource(R.string.bot_out) else me!!.cost,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (out) MaterialTheme.colorScheme.primary else Muted,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
                if (mode == BotMode.TELEGRAM) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.bot_tg_note), style = MaterialTheme.typography.bodySmall, color = Muted)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { if (ready && me != null) vm.packsOpen.value = true else ArtActions.openBot(context, BOT_USERNAME) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Icon(Icons.Default.Star, null, tint = Color(0xFFFFC83D), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.bot_buy))
                }
            }
        }

        if (ready) {
            item(key = "arts-head") {
                Row(W.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.bot_my_arts), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.refresh() }) { Icon(Icons.Default.Refresh, null, tint = Muted) }
                }
            }
            if (arts.isEmpty()) item(key = "arts-empty") { MutedText(stringResource(R.string.bot_my_arts_empty), W) }
            items(arts.chunked(3), key = { row -> "r" + row.first().j }) { row ->
                Row(W, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { a ->
                        LaunchedEffect(a.j) { vm.loadImage(a.j) }
                        BotArtTile(images[a.j], Modifier.weight(1f).reveal()) { openArt = a }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        if (mode == BotMode.TELEGRAM) {
            item(key = "hist-head") {
                Row(W.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.bot_history), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    if (tgHistory.isNotEmpty()) TextButton(onClick = { vm.clearTgHistory() }) { Text(stringResource(R.string.clear)) }
                }
            }
            if (tgHistory.isEmpty()) item(key = "hist-empty") { MutedText(stringResource(R.string.bot_history_empty), W) }
            items(tgHistory, key = { it.id }) { h -> HistoryRow(h, onRepeat = { vm.prompt.value = h.prompt }, W.animateItem()) }
        }

        item(key = "rules") {
            Text("⚠️ " + stringResource(R.string.bot_rules), style = MaterialTheme.typography.bodySmall, color = Muted, modifier = W.padding(top = 8.dp))
        }
    }

    openArt?.let { a ->
        ArtDialog(a, images[a.j], onDismiss = { openArt = null }, onMessage = onMessage, onToPrompt = { vm.prompt.value = a.raw; openArt = null })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(me: Me?, name: String, onLogout: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        W
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 18.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.28f), Violet.copy(alpha = 0.22f), Card)))
            .padding(20.dp)
            .animateContentSize(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArtRaccoonLogo(Modifier.size(58.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.bot_title), style = MaterialTheme.typography.titleLarge.merge(TextStyle(brush = siteBrush(accent))))
                Text(stringResource(R.string.bot_tagline), style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD8D2E4))
            }
        }
        Spacer(Modifier.height(14.dp))
        if (me == null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("🎁 " + stringResource(R.string.bot_free))
                Pill("⏳ " + stringResource(R.string.bot_queue))
                Pill("💎 " + stringResource(R.string.bot_stars))
            }
        } else {
            val w = me.wallet
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("👤 " + (me.user.name.ifEmpty { name }), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton(onClick = onLogout) { Text(stringResource(R.string.bot_logout), color = Muted) }
            }
            Text(stringResource(R.string.bot_quota, w.left, w.daily), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { w.left / w.daily.coerceAtLeast(1).toFloat() },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                trackColor = Card2,
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (w.bonus > 0) Pill(stringResource(R.string.bot_bonus, w.bonus))
                if (w.paid > 0) Pill(stringResource(R.string.bot_paid, w.paid))
                w.sub?.let { Pill(stringResource(R.string.bot_sub, it.name, it.untilTxt)) }
                w.sale?.let { Pill(stringResource(R.string.bot_sale, it.pct, it.untilTxt)) }
            }
        }
    }
}

@Composable
private fun LoginCard(linking: Boolean, onLogin: () -> Unit, onCancel: () -> Unit) {
    Column(W.siteCard(RoundedCornerShape(22.dp)).padding(18.dp).animateContentSize()) {
        Text("✈️ " + stringResource(R.string.bot_login_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        MutedText(stringResource(R.string.bot_login_text))
        if (linking) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.bot_login_wait), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
            Row {
                TextButton(onClick = onLogin) { Text(stringResource(R.string.bot_login_again)) }
                TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel), color = Muted) }
            }
        }
    }
}

@Composable
private fun Options(me: Me, style: String?, size: String?, onStyle: (String) -> Unit, onSize: (String) -> Unit) {
    Column(W) {
        Text("🎨 " + stringResource(R.string.bot_style).uppercase(), style = MaterialTheme.typography.labelSmall, color = Muted)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(me.styles, key = { it.key }) { s -> Chip(s.name, s.key == style) { onStyle(s.key) } }
        }
        Spacer(Modifier.height(12.dp))
        Text("📐 " + stringResource(R.string.bot_size).uppercase(), style = MaterialTheme.typography.labelSmall, color = Muted)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(me.sizes, key = { it.key }) { s ->
                FilterChip(
                    selected = s.key == size,
                    onClick = { onSize(s.key) },
                    leadingIcon = {
                        val r = s.w.toFloat() / s.h
                        Box(Modifier.size(width = (16 * r.coerceAtMost(1f)).dp.coerceAtLeast(8.dp), height = (16 / r.coerceAtLeast(1f)).dp.coerceAtLeast(8.dp)).border(1.5.dp, if (s.key == size) MaterialTheme.colorScheme.onPrimary else Muted, RoundedCornerShape(2.dp)))
                    },
                    label = { Text(s.key) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Card,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    border = null,
                )
            }
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Card,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
        border = null,
    )
}

@Composable
private fun Pill(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0x33000000)).padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

@Composable
private fun CurrentCard(c: CurrentGen, onCancel: () -> Unit, onClose: () -> Unit, onMessage: (Int) -> Unit, onOpen: (File) -> Unit) {
    val pulse by rememberInfiniteTransition(label = "p").animateFloat(0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
    Column(W.siteCard(RoundedCornerShape(22.dp)).padding(14.dp).animateContentSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(c.prompt, style = MaterialTheme.typography.bodyMedium, color = Muted, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (!c.active) IconButton(onClick = onClose) { Icon(Icons.Default.Close, null, tint = Muted) }
        }
        Spacer(Modifier.height(10.dp))
        when {
            c.active -> Box(
                Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), Violet.copy(alpha = 0.25f))))
                    .background(shimmer()),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ArtRaccoonLogo(Modifier.size(84.dp).graphicsLayer { translationY = (pulse - 0.675f) * -36f; rotationZ = (pulse - 0.675f) * 14f })
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (c.status == "queued" && c.pos > 1) stringResource(R.string.bot_queued, c.pos) else stringResource(R.string.bot_drawing),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (c.status == "queued") {
                        Spacer(Modifier.height(10.dp))
                        FilledTonalButton(onClick = onCancel) { Text(stringResource(R.string.bot_cancel_job)) }
                    }
                }
            }
            c.status == "done" && c.file != null -> {
                AsyncImage(
                    model = c.file,
                    contentDescription = c.prompt,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable { onOpen(c.file) },
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.bot_done), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.bot_in_tg_too), style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                    ArtFileActions(c.file, "bot-${c.job}", onMessage)
                }
            }
            c.status == "done" -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.loading))
            }
            else -> Text(c.error ?: "", color = MaterialTheme.colorScheme.error)
        }
    }
}

/** Блик, который бежит по карточке, пока арт рисуется. */
@Composable
private fun shimmer(): Brush {
    val x by rememberInfiniteTransition(label = "sh").animateFloat(-1f, 2f, infiniteRepeatable(tween(1600, easing = androidx.compose.animation.core.LinearEasing)), label = "x")
    val w = 900f
    return Brush.linearGradient(
        0f to Color.Transparent, 0.45f to Color.Transparent, 0.5f to Color.White.copy(alpha = 0.10f), 0.55f to Color.Transparent, 1f to Color.Transparent,
        start = Offset(w * x - w, 0f), end = Offset(w * x, w),
    )
}

@Composable
private fun ArtFileActions(file: File, name: String, onMessage: (Int) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    fun run(block: suspend () -> Boolean, ok: Int) {
        if (busy) return
        busy = true
        scope.launch { val r = block(); busy = false; onMessage(if (r) ok else R.string.save_failed) }
    }
    Row {
        FilledTonalIconButton(onClick = { run({ ArtActions.saveFile(context, file, name) }, R.string.saved_to_gallery) }) {
            Icon(Icons.Default.Download, stringResource(R.string.download))
        }
        FilledTonalIconButton(onClick = { run({ ArtActions.setWallpaperFile(context, file, WallpaperTarget.BOTH) }, R.string.wallpaper_done) }) {
            Icon(Icons.Default.Wallpaper, stringResource(R.string.wallpaper))
        }
        FilledTonalIconButton(onClick = { run({ ArtActions.shareFile(context, file, name, "ArtRaccoon · @$BOT_USERNAME") }, 0) }) {
            Icon(Icons.Default.Share, stringResource(R.string.share))
        }
    }
}

@Composable
private fun BotArtTile(file: File?, modifier: Modifier, onClick: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "t").animateFloat(0.4f, 0.9f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
    Box(modifier.aspectRatio(0.7f).siteCard(RoundedCornerShape(14.dp)).clickable(onClick = onClick)) {
        if (file != null) AsyncImage(file, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Box(Modifier.fillMaxSize().background(Card2.copy(alpha = pulse)))
    }
}

@Composable
private fun ArtDialog(art: BotArt, file: File?, onDismiss: () -> Unit, onMessage: (Int) -> Unit, onToPrompt: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xF00B0A10))) {
            if (file != null) {
                ZoomableFile(file, Modifier.fillMaxSize())
            } else {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.statusBars).padding(8.dp),
                colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0x66000000)),
            ) { Icon(Icons.Default.Close, null, tint = Color.White) }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE000000))))
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 30.dp, bottom = 12.dp),
            ) {
                Text(art.raw, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 4, overflow = TextOverflow.Ellipsis)
                if (art.at > 0) Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(art.at)) + (art.wh?.let { " · $it" } ?: ""), style = MaterialTheme.typography.bodySmall, color = Muted)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(onClick = onToPrompt) {
                        Icon(Icons.Default.EditNote, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.bot_to_prompt))
                    }
                    Spacer(Modifier.weight(1f))
                    if (file != null) ArtFileActions(file, "bot-${art.j}", onMessage)
                }
            }
        }
    }
}

@Composable
private fun ZoomableFile(file: File, modifier: Modifier) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val state = rememberTransformableState { z, p, _ ->
        scale = (scale * z).coerceIn(1f, 5f)
        offset = if (scale > 1f) offset + p else Offset.Zero
    }
    AsyncImage(
        file, null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .transformable(state)
            .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PacksSheet(me: Me, onDismiss: () -> Unit, onBuy: (Int?, String?) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Card) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text("⭐ " + stringResource(R.string.bot_packs_title), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            MutedText(stringResource(R.string.bot_packs_note))
            Spacer(Modifier.height(14.dp))
            me.wallet.packs.forEach { p ->
                PriceRow("🍪 " + stringResource(R.string.bot_pack_item, p.g), null, p.stars, p.full) { onBuy(p.g, null) }
            }
            if (me.wallet.subs.isNotEmpty()) Spacer(Modifier.height(8.dp))
            me.wallet.subs.forEach { s ->
                PriceRow("👑 " + s.name, stringResource(R.string.bot_sub_daily, s.daily), s.stars, 0.0) { onBuy(null, s.key) }
            }
        }
    }
}

@Composable
private fun PriceRow(title: String, sub: String?, stars: Double, full: Double, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(Card2).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        if (full > stars + 0.01) {
            Text(fmtStars(full), style = MaterialTheme.typography.bodySmall.copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough), color = Muted)
            Spacer(Modifier.width(8.dp))
        }
        Text(fmtStars(stars) + " ⭐", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}

private fun fmtStars(v: Double) = if (v % 1.0 == 0.0) v.toLong().toString() else "%.1f".format(v)

@Composable
private fun HistoryRow(item: GenItem, onRepeat: () -> Unit, modifier: Modifier) {
    Row(modifier.siteCard(RoundedCornerShape(16.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Card2), contentAlignment = Alignment.Center) { Text("✈️", fontSize = 22.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.prompt, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(item.time)) + " · " + stringResource(R.string.bot_sent),
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        }
        FilledTonalIconButton(onClick = onRepeat, colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Card2)) {
            Icon(Icons.Default.Refresh, stringResource(R.string.bot_repeat))
        }
    }
}
