package io.github.artraccoonis.studio.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artraccoonis.studio.BuildConfig
import io.github.artraccoonis.studio.R
import io.github.artraccoonis.studio.data.BOT_USERNAME
import io.github.artraccoonis.studio.data.Wallet
import io.github.artraccoonis.studio.ui.theme.Accents
import io.github.artraccoonis.studio.ui.theme.Bg
import io.github.artraccoonis.studio.ui.theme.Card
import io.github.artraccoonis.studio.ui.theme.Card2
import io.github.artraccoonis.studio.ui.theme.Muted
import io.github.artraccoonis.studio.ui.theme.Violet
import io.github.artraccoonis.studio.util.ArtActions

/** Сколько генераций можно сделать прямо сейчас. */
val Wallet.available get() = left.coerceAtLeast(0) + bonus.coerceAtLeast(0) + paid.coerceAtLeast(0)

// ---------------------------------------------------------------- верхняя строка

/** Верхняя строка: меню, живой логотип и «батарейка» генераций (открывает панель баланса). */
@Composable
fun StatusBar(bot: BotViewModel, onMenu: () -> Unit, onWallet: () -> Unit, showMenu: Boolean = true) {
    val mode by bot.mode.collectAsState()
    val me by bot.me.collectAsState()
    val current by bot.current.collectAsState()
    val brush = animatedBrush()
    Column(Modifier.fillMaxWidth().background(Bg.copy(alpha = 0.94f)).windowInsetsPadding(WindowInsets.statusBars)) {
        Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (showMenu) IconButton(onClick = onMenu) { Icon(Icons.Default.Menu, stringResource(R.string.menu)) } else Spacer(Modifier.width(10.dp))
            ArtRaccoonLogo(Modifier.size(32.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge.withBrush(siteBrush(MaterialTheme.colorScheme.primary)),
                fontWeight = FontWeight.Black,
                modifier = Modifier.weight(1f),
            )
            BalanceChip(mode, me?.wallet, current, onWallet)
            Spacer(Modifier.width(8.dp))
        }
        // тонкая переливающаяся линия под строкой
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(brush).graphicsLayer { alpha = 0.55f })
    }
}

@Composable
private fun BalanceChip(mode: BotMode, wallet: Wallet?, current: CurrentGen?, onClick: () -> Unit) {
    val active = current?.active == true
    val t = rememberInfiniteTransition(label = "chip")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "spin")
    val glow by t.animateFloat(0.25f, 0.7f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "glow")
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) Brush.horizontalGradient(listOf(accent.copy(alpha = glow), Violet.copy(alpha = glow))) else Brush.linearGradient(listOf(Card2, Card2)))
            .clickable(onClick = onClick)
            .testTag("wallet-chip")
            .padding(start = 10.dp, end = 12.dp, top = 7.dp, bottom = 7.dp)
            .animateContentSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            mode == BotMode.READY && active -> {
                Icon(Icons.Default.AutoAwesome, null, Modifier.size(16.dp).graphicsLayer { rotationZ = spin }, tint = Color.White)
                Spacer(Modifier.width(6.dp))
                Text(
                    if (current!!.status == "queued" && current.pos > 1) stringResource(R.string.status_queue_short, current.pos) else stringResource(R.string.status_drawing_short),
                    style = MaterialTheme.typography.labelLarge, color = Color.White,
                )
            }
            mode == BotMode.READY && wallet != null -> {
                Icon(Icons.Default.Bolt, null, Modifier.size(18.dp), tint = if (wallet.available > 0) Color(0xFFFFC83D) else Muted)
                Spacer(Modifier.width(2.dp))
                RollingNumber(wallet.available)
                Spacer(Modifier.width(8.dp))
                FreeDots(wallet.left, wallet.daily)
            }
            mode == BotMode.LOGIN -> Text("✈️ " + stringResource(R.string.status_login), style = MaterialTheme.typography.labelLarge)
            else -> Text("🦝 @$BOT_USERNAME", style = MaterialTheme.typography.labelMedium, color = Muted)
        }
    }
}

/** Число, которое «прокручивается» вверх/вниз при изменении. */
@Composable
fun RollingNumber(value: Int, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            val up = targetState > initialState
            (slideInVertically(tween(320)) { if (up) it else -it } + fadeIn(tween(320))) togetherWith
                (slideOutVertically(tween(260)) { if (up) -it else it } + fadeOut(tween(200)))
        },
        label = "num",
    ) { v -> Text(v.toString(), style = style, fontWeight = FontWeight.Bold) }
}

/** Точки бесплатных генераций на сегодня: заполненные — осталось. */
@Composable
private fun FreeDots(left: Int, daily: Int) {
    val accent = MaterialTheme.colorScheme.primary
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(daily.coerceIn(0, 10)) { i ->
            val on = i < left
            val s by animateFloatAsState(if (on) 1f else 0.7f, spring(dampingRatio = 0.4f), label = "dot")
            Box(Modifier.size(6.dp).graphicsLayer { scaleX = s; scaleY = s }.clip(CircleShape).background(if (on) accent else Color(0xFF3A3448)))
        }
    }
}

// ---------------------------------------------------------------- левая панель (меню)

private data class MenuItem(val label: Int, val icon: ImageVector)

private val menuTabs = listOf(
    MenuItem(R.string.tab_gallery, Icons.Default.Collections),
    MenuItem(R.string.tab_create, Icons.Default.AutoAwesome),
    MenuItem(R.string.tab_favorites, Icons.Default.Favorite),
    MenuItem(R.string.tab_studio, Icons.Default.Info),
)

@Composable
fun MenuPanel(bot: BotViewModel, arts: List<io.github.artraccoonis.studio.data.Art>, open: Boolean, tab: Int, onTab: (Int) -> Unit, onWallet: () -> Unit, onClose: () -> Unit) {
    val mode by bot.mode.collectAsState()
    val me by bot.me.collectAsState()
    val name by bot.accountName.collectAsState()
    val context = LocalContext.current
    val brush = animatedBrush(6000)
    Column(Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars)) {
        // шапка с переливающимся фоном
        Box(Modifier.fillMaxWidth().background(brush)) {
            DriftingMosaic(arts.take(8), Modifier.matchParentSize(), columns = 4, rows = 2, alpha = 0.45f)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color(0x55000000), Card))))
            Column(Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(20.dp)) {
                ArtRaccoonLogo(Modifier.size(140.dp).align(Alignment.CenterHorizontally), emblem = true)
                Spacer(Modifier.height(14.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium.withBrush(siteBrush(MaterialTheme.colorScheme.primary)), fontWeight = FontWeight.Black)
                Text(stringResource(R.string.drawer_tagline), style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE6E0F0))
                if (mode == BotMode.READY) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(Color(0x55000000)).clickable { onWallet() }.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("👤 " + (me?.user?.name?.ifEmpty { null } ?: name), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        me?.wallet?.let { w ->
                            Spacer(Modifier.width(10.dp))
                            Icon(Icons.Default.Bolt, null, Modifier.size(16.dp), tint = Color(0xFFFFC83D))
                            Text(w.available.toString(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val items = buildList<Pair<MenuItem, () -> Unit>> {
            menuTabs.forEachIndexed { i, m -> add(m to { onTab(i) }) }
            add(MenuItem(R.string.menu_wallet, Icons.Outlined.AccountBalanceWallet) to onWallet)
            add(MenuItem(R.string.menu_bot, Icons.AutoMirrored.Filled.Send) to { onClose(); ArtActions.openBot(context, BOT_USERNAME) })
            add(MenuItem(R.string.set_site, Icons.Default.Language) to { onClose(); ArtActions.openUrl(context, BuildConfig.SITE_URL) })
            if (mode == BotMode.READY) add(MenuItem(R.string.bot_logout, Icons.Default.Logout) to { onClose(); bot.logout() })
        }
        items.forEachIndexed { i, (m, action) ->
            if (i == menuTabs.size) HorizontalDivider(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), color = Color(0xFF2A2536))
            Staggered(open, i) {
                NavigationDrawerItem(
                    label = { Text(stringResource(m.label), style = MaterialTheme.typography.titleMedium) },
                    icon = { Icon(m.icon, null) },
                    selected = i < menuTabs.size && i == tab,
                    onClick = action,
                    colors = NavigationDrawerItemDefaults.colors(
                        unselectedContainerColor = Color.Transparent,
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("v" + BuildConfig.VERSION_NAME, style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp))
    }
}

/** Пункты выезжают по очереди, когда панель открывается. */
@Composable
private fun Staggered(open: Boolean, index: Int, content: @Composable () -> Unit) {
    val a = remember { Animatable(if (open) 1f else 0f) }
    LaunchedEffect(open) {
        if (open) { a.snapTo(0f); kotlinx.coroutines.delay(40L * index); a.animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
    }
    Box(Modifier.graphicsLayer { alpha = a.value; translationX = (1f - a.value) * -60f }) { content() }
}

// ---------------------------------------------------------------- правая панель (баланс)

@Composable
fun WalletPanel(bot: BotViewModel, open: Boolean, onClose: () -> Unit) {
    val mode by bot.mode.collectAsState()
    val me by bot.me.collectAsState()
    val current by bot.current.collectAsState()
    val linking by bot.linking.collectAsState()
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    LaunchedEffect(open) { if (open && mode == BotMode.READY) bot.refresh() }

    Column(
        Modifier.fillMaxHeight().verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars)
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.wallet_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            if (mode == BotMode.READY) IconButton(onClick = { bot.refresh() }) { Icon(Icons.Default.Refresh, null, tint = Muted) }
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, null, tint = Muted) }
        }
        Spacer(Modifier.height(12.dp))
        val w = me?.wallet
        when {
            mode == BotMode.READY && w != null -> {
                // кольцо бесплатных на сегодня + большое число доступных
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FreeRing(w.left, w.daily, open, Modifier.size(118.dp))
                    Spacer(Modifier.width(18.dp))
                    Column {
                        val shown by animateIntAsState(if (open) w.available else 0, tween(900, easing = FastOutSlowInEasing), label = "total")
                        Text(shown.toString(), fontSize = 52.sp, fontWeight = FontWeight.Black, style = MaterialTheme.typography.displaySmall.withBrush(animatedBrush()))
                        Text(stringResource(R.string.wallet_available), style = MaterialTheme.typography.bodyMedium, color = Muted)
                    }
                }
                Spacer(Modifier.height(18.dp))
                WalletRow("🎁", stringResource(R.string.wallet_free_today), "${w.left} / ${w.daily}")
                WalletRow("🎀", stringResource(R.string.wallet_bonus), w.bonus.toString())
                WalletRow("🍪", stringResource(R.string.wallet_paid), w.paid.toString())
                w.sub?.let { WalletRow("👑", it.name, stringResource(R.string.wallet_until, it.untilTxt)) }
                w.sale?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.bot_sale, it.pct, it.untilTxt), style = MaterialTheme.typography.labelLarge, color = accent)
                }
                current?.let { c ->
                    if (c.active) {
                        Spacer(Modifier.height(18.dp))
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card2).padding(14.dp)) {
                            Text(stringResource(R.string.wallet_now), style = MaterialTheme.typography.labelSmall, color = accent)
                            Spacer(Modifier.height(4.dp))
                            Text(c.prompt, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)), trackColor = Card)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (c.status == "queued" && c.pos > 1) stringResource(R.string.bot_queued, c.pos) else stringResource(R.string.bot_drawing),
                                style = MaterialTheme.typography.bodySmall, color = Muted,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                GlowButton(onClick = { bot.packsOpen.value = true }, accent = accent, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Star, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.bot_buy), style = MaterialTheme.typography.titleMedium)
                }
            }
            mode == BotMode.READY -> LinearProgressIndicator(Modifier.fillMaxWidth())
            mode == BotMode.LOGIN -> {
                Text("✈️ " + stringResource(R.string.bot_login_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                MutedText(stringResource(if (linking) R.string.bot_login_wait else R.string.bot_login_text))
                Spacer(Modifier.height(14.dp))
                Button(onClick = { bot.login() }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                    Text(stringResource(if (linking) R.string.bot_login_again else R.string.bot_login_btn), style = MaterialTheme.typography.titleMedium)
                }
            }
            else -> {
                MutedText(stringResource(R.string.wallet_tg))
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = { ArtActions.openBot(context, BOT_USERNAME) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Text(stringResource(R.string.bot_open))
                }
            }
        }
    }
}

@Composable
private fun WalletRow(icon: String, label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).siteCard(RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Text(icon, fontSize = 18.sp) }
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

/** Кольцо бесплатных генераций: дорисовывается при открытии панели. */
@Composable
private fun FreeRing(left: Int, daily: Int, open: Boolean, modifier: Modifier) {
    val target = if (open) left / daily.coerceAtLeast(1).toFloat() else 0f
    val p by animateFloatAsState(target, tween(1000, easing = FastOutSlowInEasing), label = "ring")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val sw = size.minDimension * 0.1f
            val tl = Offset(sw / 2, sw / 2)
            val sz = Size(size.width - sw, size.height - sw)
            drawArc(Color(0xFF2A2536), 0f, 360f, false, tl, sz, style = Stroke(sw))
            drawArc(
                Brush.sweepGradient(Accents + Accents.first(), center = center), -90f, 360f * p, false, tl, sz,
                style = Stroke(sw, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$left", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Text(stringResource(R.string.wallet_today), style = MaterialTheme.typography.labelSmall, color = Muted)
        }
    }
}
