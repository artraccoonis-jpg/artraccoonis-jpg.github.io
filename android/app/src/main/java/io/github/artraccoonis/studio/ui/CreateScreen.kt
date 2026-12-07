package io.github.artraccoonis.studio.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import io.github.artraccoonis.studio.R
import io.github.artraccoonis.studio.data.BOT_USERNAME
import io.github.artraccoonis.studio.data.FREE_PER_DAY
import io.github.artraccoonis.studio.data.GenItem
import io.github.artraccoonis.studio.ui.theme.Card
import io.github.artraccoonis.studio.ui.theme.Card2
import io.github.artraccoonis.studio.ui.theme.Muted
import io.github.artraccoonis.studio.ui.theme.Violet
import io.github.artraccoonis.studio.ui.theme.accentBrush
import io.github.artraccoonis.studio.util.ArtActions
import io.github.artraccoonis.studio.util.WallpaperTarget
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

private const val MAX_PROMPT = 500

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateScreen(bottomPadding: PaddingValues, onMessage: (Int) -> Unit, vm: BotViewModel = viewModel()) {
    val context = LocalContext.current
    val prompt by vm.prompt.collectAsState()
    val quota by vm.quota.collectAsState()
    val sending by vm.sending.collectAsState()
    val history by vm.history.collectAsState()
    val lang = LocalConfiguration.current.locales[0].language
    val ideas = stringArrayResource(R.array.bot_ideas_list)
    val accent = MaterialTheme.colorScheme.primary
    val noFree = quota?.let { it.freeLeft <= 0 && it.credits <= 0 } == true
    val current = history.firstOrNull { it.status != "telegram" && (it.active || System.currentTimeMillis() - it.time < 30 * 60_000) }

    LazyColumn(
        Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding.calculateBottomPadding() + 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "head") {
            Column(
                Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 18.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.28f), Violet.copy(alpha = 0.22f), Card)))
                    .padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(58.dp).clip(CircleShape).background(Card2),
                        contentAlignment = Alignment.Center,
                    ) { Text("🦝", fontSize = 32.sp) }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            stringResource(R.string.bot_title),
                            style = MaterialTheme.typography.titleLarge.merge(TextStyle(brush = accentBrush(accent))),
                        )
                        Text(stringResource(R.string.bot_tagline), style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD8D2E4))
                    }
                }
                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("🎁 " + stringResource(R.string.bot_free))
                    Pill("⏳ " + stringResource(R.string.bot_queue))
                    Pill("💎 " + stringResource(R.string.bot_stars))
                }
                quota?.let { q ->
                    Spacer(Modifier.height(14.dp))
                    Text(stringResource(R.string.bot_quota, q.freeLeft, q.freeTotal), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { q.freeLeft / q.freeTotal.coerceAtLeast(1).toFloat() },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        trackColor = Card2,
                        drawStopIndicator = {},
                    )
                    if (q.credits > 0) {
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.bot_credits, q.credits), style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                }
            }
        }

        item(key = "input") {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { vm.prompt.value = it.take(MAX_PROMPT) },
                    placeholder = { Text(stringResource(R.string.bot_prompt_hint)) },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(18.dp),
                    supportingText = { Text("${prompt.length} / $MAX_PROMPT") },
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Card,
                        focusedContainerColor = Card,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text("💡 " + stringResource(R.string.bot_ideas).uppercase(), style = MaterialTheme.typography.labelSmall, color = Muted)
                Spacer(Modifier.height(6.dp))
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Spacer(Modifier.height(10.dp))
                if (noFree) {
                    Text(stringResource(R.string.bot_quota_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(10.dp))
                }
                Button(
                    onClick = { if (vm.submit(lang)) onMessage(R.string.bot_copied) },
                    enabled = prompt.isNotBlank() && !sending && !noFree,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    if (sending) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(if (vm.apiEnabled) Icons.Default.AutoAwesome else Icons.AutoMirrored.Filled.Send, null)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(if (vm.apiEnabled) R.string.bot_generate else R.string.bot_send_tg),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                if (!vm.apiEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.bot_tg_note), style = MaterialTheme.typography.bodySmall, color = Muted)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { ArtActions.openBot(context, BOT_USERNAME) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Icon(Icons.Default.Star, null, tint = Color(0xFFFFC83D), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.bot_buy))
                }
            }
        }

        if (vm.apiEnabled && current != null) {
            item(key = "current") { CurrentJob(current, onMessage, Modifier.widthIn(max = 720.dp).fillMaxWidth()) }
        }

        item(key = "hist-head") {
            Row(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.bot_history), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (history.isNotEmpty()) TextButton(onClick = { vm.clearHistory() }) { Text(stringResource(R.string.clear)) }
            }
        }
        if (history.isEmpty()) item(key = "hist-empty") {
            MutedText(stringResource(R.string.bot_history_empty), Modifier.widthIn(max = 720.dp).fillMaxWidth())
        }
        items(history, key = { it.id }) { h ->
            HistoryRow(h, onRepeat = { vm.prompt.value = h.prompt }, Modifier.widthIn(max = 720.dp).fillMaxWidth().animateItem())
        }
        item(key = "rules") {
            Text(
                "⚠️ " + stringResource(R.string.bot_rules),
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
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
private fun CurrentJob(item: GenItem, onMessage: (Int) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val pulse by rememberInfiniteTransition(label = "p").animateFloat(0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
    Column(
        modifier.clip(RoundedCornerShape(22.dp)).background(Card).padding(14.dp).animateContentSize(),
    ) {
        Text(item.prompt, style = MaterialTheme.typography.bodyMedium, color = Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        when (item.status) {
            "queued", "running" -> Box(
                Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), Violet.copy(alpha = 0.25f))))
                    .alpha(pulse),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🎨", fontSize = 48.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (item.status == "queued" && item.position != null) stringResource(R.string.bot_queued, item.position)
                        else stringResource(R.string.bot_drawing),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            "done" -> {
                AsyncImage(
                    model = item.image,
                    contentDescription = item.prompt,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)),
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.bot_done), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    val url = item.image.orEmpty()
                    fun run(block: suspend () -> Boolean, ok: Int) {
                        if (busy || url.isEmpty()) return
                        busy = true
                        scope.launch { val r = block(); busy = false; onMessage(if (r) ok else R.string.save_failed) }
                    }
                    FilledTonalIconButton(onClick = { run({ ArtActions.saveToGallery(context, url, "bot-" + item.id.take(8)) }, R.string.saved_to_gallery) }) {
                        Icon(Icons.Default.Download, stringResource(R.string.download))
                    }
                    FilledTonalIconButton(onClick = { run({ ArtActions.setWallpaper(context, url, WallpaperTarget.BOTH) }, R.string.wallpaper_done) }) {
                        Icon(Icons.Default.Wallpaper, stringResource(R.string.wallpaper))
                    }
                    FilledTonalIconButton(onClick = { run({ ArtActions.shareImage(context, url, "bot-" + item.id.take(8), "ArtRaccoon · @$BOT_USERNAME") }, 0) }) {
                        Icon(Icons.Default.Share, stringResource(R.string.share))
                    }
                }
            }
            else -> Text(stringResource(R.string.bot_failed, item.error ?: "?"), color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun HistoryRow(item: GenItem, onRepeat: () -> Unit, modifier: Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(Card).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(Card2), contentAlignment = Alignment.Center) {
            if (item.image != null) {
                AsyncImage(item.image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Text(
                    when (item.status) { "telegram" -> "✈️"; "failed" -> "⚠️"; "done" -> "🖼️"; else -> "⏳" },
                    fontSize = 24.sp,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.prompt, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val status = when (item.status) {
                "telegram" -> stringResource(R.string.bot_sent)
                "done" -> stringResource(R.string.bot_done)
                "failed" -> stringResource(R.string.bot_failed, item.error ?: "?")
                "running" -> stringResource(R.string.bot_drawing)
                else -> item.position?.let { stringResource(R.string.bot_queued, it) } ?: stringResource(R.string.loading)
            }
            Text(
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(item.time)) + " · " + status,
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        }
        FilledTonalIconButton(onClick = onRepeat, colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(containerColor = Card2)) {
            Icon(Icons.Default.Refresh, stringResource(R.string.bot_repeat))
        }
    }
}
