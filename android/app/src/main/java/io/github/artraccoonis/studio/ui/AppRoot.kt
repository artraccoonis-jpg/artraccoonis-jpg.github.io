package io.github.artraccoonis.studio.ui

import androidx.compose.animation.AnimatedContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.artraccoonis.studio.R
import io.github.artraccoonis.studio.ui.theme.Bg
import io.github.artraccoonis.studio.ui.theme.Card
import kotlinx.coroutines.launch

private data class Tab(val label: Int, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab(R.string.tab_gallery, Icons.Outlined.Collections, Icons.Filled.Collections),
    Tab(R.string.tab_create, Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome),
    Tab(R.string.tab_favorites, Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite),
    Tab(R.string.tab_studio, Icons.Outlined.Info, Icons.Filled.Info),
)

@Composable
fun AppRoot(vm: MainViewModel, bot: BotViewModel = viewModel()) {
    val uiScale by vm.uiScale.collectAsState()
    ScaledUi(uiScale) { AppRootContent(vm, bot) }
}

@Composable
private fun AppRootContent(vm: MainViewModel, bot: BotViewModel) {
    val allArts by vm.arts.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val viewer by vm.viewer.collectAsState()
    val favorites by vm.favorites.collectAsState()
    val slide by vm.slideSeconds.collectAsState()
    val event by vm.events.collectAsState()
    val packsOpen by bot.packsOpen.collectAsState()
    val me by bot.me.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyStaggeredGridState()
    val holder = rememberSaveableStateHolder()
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val menu = rememberDrawerState(DrawerValue.Closed)
    val wallet = rememberDrawerState(DrawerValue.Closed)

    LaunchedEffect(event) {
        val e = event ?: return@LaunchedEffect
        vm.consumeEvent()
        snackbar.currentSnackbarData?.dismiss()
        snackbar.showSnackbar(
            when (e) {
                is UiEvent.Text -> e.text
                is UiEvent.Message -> if (e.arg != null) context.getString(e.res, e.arg) else context.getString(e.res)
            },
        )
    }
    val message: (Int) -> Unit = { if (it != 0) vm.events.value = UiEvent.Message(it) }

    fun select(i: Int) {
        if (i == tab && i == 0) scope.launch { gridState.animateScrollToItem(0) }
        tab = i
    }
    val openMenu: () -> Unit = { scope.launch { wallet.close(); menu.open() } }
    val openWallet: () -> Unit = { scope.launch { menu.close(); wallet.open() } }
    BackHandler(menu.isOpen || wallet.isOpen) { scope.launch { menu.close(); wallet.close() } }

    val content: @Composable (PaddingValues) -> Unit = { pad ->
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { it / 5 * dir } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 5 * dir } + fadeOut(tween(180)))
            },
            label = "tabs",
        ) { t ->
            holder.SaveableStateProvider(t) {
                when (t) {
                    0 -> GalleryScreen(vm, gridState, pad)
                    1 -> CreateScreen(pad, message, onText = { vm.events.value = UiEvent.Text(it) }, vm = bot)
                    2 -> FavoritesScreen(vm, pad) { tab = 0 }
                    else -> StudioScreen(vm, pad)
                }
            }
        }
    }

    // содержимое под верхней строкой: экраны сами отступают от статус-бара, здесь он уже учтён
    val body: @Composable (PaddingValues) -> Unit = { pad ->
        Box(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).consumeWindowInsets(WindowInsets.statusBars)) { content(pad) }
    }

    Box(Modifier.fillMaxSize().background(Bg)) {
        Sparkles(Modifier.fillMaxSize())
        // правая панель — баланс (трюк с направлением письма, чтобы выезжала справа)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ModalNavigationDrawer(
                drawerState = wallet,
                gesturesEnabled = wallet.isOpen,
                scrimColor = Color(0x99000000),
                drawerContent = {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        ModalDrawerSheet(drawerContainerColor = Card, drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp), modifier = Modifier.width(330.dp)) {
                            if (wallet.targetValue == DrawerValue.Open || wallet.currentValue == DrawerValue.Open) {
                                WalletPanel(bot, wallet.targetValue == DrawerValue.Open) { scope.launch { wallet.close() } }
                            }
                        }
                    }
                },
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    // левая панель — меню
                    ModalNavigationDrawer(
                        drawerState = menu,
                        gesturesEnabled = menu.isOpen,
                        scrimColor = Color(0x99000000),
                        drawerContent = {
                            ModalDrawerSheet(drawerContainerColor = Card, drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp), modifier = Modifier.width(310.dp)) {
                                if (menu.targetValue == DrawerValue.Open || menu.currentValue == DrawerValue.Open) {
                                    MenuPanel(
                                        bot, allArts, menu.targetValue == DrawerValue.Open, tab,
                                        onTab = { select(it); scope.launch { menu.close() } },
                                        onWallet = openWallet,
                                        onClose = { scope.launch { menu.close() } },
                                    )
                                }
                            }
                        },
                    ) {
                        if (wide) {
                            Scaffold(
                                containerColor = Color.Transparent,
                contentColor = io.github.artraccoonis.studio.ui.theme.Txt,
                                contentWindowInsets = WindowInsets(0),
                                snackbarHost = { SnackbarHost(snackbar) },
                            ) { _ ->
                                Row(Modifier.fillMaxSize()) {
                                    NavigationRail(containerColor = Card, modifier = Modifier.padding(0.dp)) {
                                        Box(Modifier.padding(vertical = 18.dp).clickable { openMenu() }) { ArtRaccoonLogo(Modifier.size(44.dp)) }
                                        tabs.forEachIndexed { i, t ->
                                            NavigationRailItem(
                                                selected = tab == i,
                                                onClick = { select(i) },
                                                icon = { TabIcon(t, tab == i) },
                                                label = { Text(stringResource(t.label)) },
                                            )
                                        }
                                    }
                                    Column(Modifier.weight(1f)) {
                                        StatusBar(bot, onMenu = openMenu, onWallet = openWallet, showMenu = false)
                                        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.statusBars)) { content(WindowInsets.navigationBars.asPaddingValues()) }
                                    }
                                }
                            }
                        } else {
                            Scaffold(
                                containerColor = Color.Transparent,
                contentColor = io.github.artraccoonis.studio.ui.theme.Txt,
                                contentWindowInsets = WindowInsets(0),
                                snackbarHost = { SnackbarHost(snackbar) },
                                topBar = { StatusBar(bot, onMenu = openMenu, onWallet = openWallet) },
                                bottomBar = {
                                    NavigationBar(containerColor = Card.copy(alpha = 0.97f)) {
                                        tabs.forEachIndexed { i, t ->
                                            NavigationBarItem(
                                                selected = tab == i,
                                                onClick = { select(i) },
                                                icon = { TabIcon(t, tab == i) },
                                                label = { Text(stringResource(t.label)) },
                                            )
                                        }
                                    }
                                },
                            ) { pad -> body(pad) }
                        }
                    }
                }
            }
        }

        if (packsOpen) me?.let { m -> PacksSheet(m, onDismiss = { bot.packsOpen.value = false }) { pack, tier -> bot.packsOpen.value = false; bot.buy(pack, tier) } }

        // Полноэкранный просмотр поверх всего
        var last by remember { mutableStateOf(viewer) }
        if (viewer != null) last = viewer
        AnimatedVisibility(
            visible = viewer != null,
            enter = fadeIn(tween(220)) + scaleIn(tween(260), initialScale = 0.92f),
            exit = fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.94f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            last?.let { req ->
                Box(Modifier.fillMaxSize()) {
                    ViewerScreen(
                        request = req,
                        favorites = favorites,
                        slideSeconds = slide,
                        onFav = { vm.toggleFavorite(it) },
                        onMessage = message,
                        onClose = vm::closeViewer,
                    )
                    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 110.dp))
                }
            }
        }
    }
}

/** Иконка вкладки: при выборе подпрыгивает. */
@Composable
private fun TabIcon(t: Tab, selected: Boolean) {
    val s by animateFloatAsState(if (selected) 1.18f else 1f, spring(dampingRatio = 0.35f, stiffness = 420f), label = "tab")
    Icon(if (selected) t.selectedIcon else t.icon, null, Modifier.graphicsLayer { scaleX = s; scaleY = s })
}
