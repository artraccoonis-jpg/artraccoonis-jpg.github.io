package io.github.artraccoonis.studio.ui

import androidx.compose.animation.AnimatedContent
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
fun AppRoot(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val viewer by vm.viewer.collectAsState()
    val favorites by vm.favorites.collectAsState()
    val slide by vm.slideSeconds.collectAsState()
    val event by vm.events.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyStaggeredGridState()
    val holder = rememberSaveableStateHolder()
    val wide = LocalConfiguration.current.screenWidthDp >= 600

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

    val content: @Composable (PaddingValues) -> Unit = { pad ->
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "tabs",
        ) { t ->
            holder.SaveableStateProvider(t) {
                when (t) {
                    0 -> GalleryScreen(vm, gridState, pad)
                    1 -> CreateScreen(pad, message, onText = { vm.events.value = UiEvent.Text(it) })
                    2 -> FavoritesScreen(vm, pad) { tab = 0 }
                    else -> StudioScreen(vm, pad)
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (wide) {
            Scaffold(
                containerColor = Bg,
                contentWindowInsets = WindowInsets(0),
                snackbarHost = { SnackbarHost(snackbar) },
            ) { _ ->
                Row(Modifier.fillMaxSize()) {
                    NavigationRail(containerColor = Card, modifier = Modifier.padding(0.dp)) {
                        Box(Modifier.padding(vertical = 18.dp)) { Text("🦝", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium) }
                        tabs.forEachIndexed { i, t ->
                            NavigationRailItem(
                                selected = tab == i,
                                onClick = { select(i) },
                                icon = { Icon(if (tab == i) t.selectedIcon else t.icon, null) },
                                label = { Text(stringResource(t.label)) },
                            )
                        }
                    }
                    Box(Modifier.weight(1f)) { content(WindowInsets.navigationBars.asPaddingValues()) }
                }
            }
        } else {
            Scaffold(
                containerColor = Bg,
                contentWindowInsets = WindowInsets(0),
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    NavigationBar(containerColor = Card.copy(alpha = 0.97f)) {
                        tabs.forEachIndexed { i, t ->
                            NavigationBarItem(
                                selected = tab == i,
                                onClick = { select(i) },
                                icon = { Icon(if (tab == i) t.selectedIcon else t.icon, null) },
                                label = { Text(stringResource(t.label)) },
                            )
                        }
                    }
                },
            ) { pad -> content(pad) }
        }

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
