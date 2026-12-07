package io.github.artraccoonis.studio.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import io.github.artraccoonis.studio.R
import io.github.artraccoonis.studio.data.Art
import io.github.artraccoonis.studio.data.Category
import io.github.artraccoonis.studio.ui.theme.Bg
import io.github.artraccoonis.studio.ui.theme.Card
import io.github.artraccoonis.studio.ui.theme.Muted
import io.github.artraccoonis.studio.ui.theme.accentBrush
import io.github.artraccoonis.studio.util.ArtActions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(vm: MainViewModel, gridState: LazyStaggeredGridState, bottomPadding: PaddingValues) {
    val all by vm.arts.collectAsState()
    val arts by vm.filtered.collectAsState()
    val fav by vm.favorites.collectAsState()
    val aod by vm.artOfDay.collectAsState()
    val cat by vm.category.collectAsState()
    val q by vm.query.collectAsState()
    val refreshing by vm.refreshing.collectAsState()
    val offline by vm.offline.collectAsState()
    val context = LocalContext.current

    PullToRefreshBox(isRefreshing = refreshing, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(158.dp),
            state = gridState,
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = bottomPadding.calculateBottomPadding() + 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalItemSpacing = 10.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = StaggeredGridItemSpan.FullLine, key = "hero") {
                Hero(all, onRandom = vm::random, onSlideshow = vm::slideshow)
            }
            if (offline) item(span = StaggeredGridItemSpan.FullLine, key = "offline") {
                Row(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(Card).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.CloudOff, null, tint = Muted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    MutedText(stringResource(R.string.offline_note))
                }
            }
            aod?.let { a ->
                item(span = StaggeredGridItemSpan.FullLine, key = "aod") {
                    ArtOfDayCard(a, onOpen = { vm.open(all, a) }, onPost = { ArtActions.openUrl(context, a.u) })
                }
            }
            item(span = StaggeredGridItemSpan.FullLine, key = "filters") {
                Filters(all, cat, q, onCat = { vm.category.value = it }, onQuery = { vm.query.value = it })
            }
            items(arts, key = { it.f }) { a ->
                ArtTile(
                    a, a.f in fav,
                    onClick = { vm.open(arts, a) },
                    onFav = { vm.toggleFavorite(a) },
                    modifier = Modifier.animateItem(),
                )
            }
            if (arts.isEmpty()) item(span = StaggeredGridItemSpan.FullLine, key = "empty") {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    MutedText("🦝  " + stringResource(R.string.nothing_found))
                }
            }
        }
    }
}

@Composable
private fun Hero(arts: List<Art>, onRandom: () -> Unit, onSlideshow: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth().padding(horizontal = 0.dp)) {
        // Коллаж из свежих артов на фоне
        Row(
            Modifier.matchParentSize().padding(top = 0.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            arts.take(3).forEachIndexed { i, a ->
                ArtThumb(
                    a,
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .graphicsLayer { alpha = 0.5f; translationY = if (i == 1) -30f else 0f }
                        .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)),
                )
            }
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Bg.copy(alpha = 0.35f), 0.55f to Bg.copy(alpha = 0.75f), 1f to Bg)))
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 64.dp, bottom = 18.dp, start = 4.dp, end = 4.dp),
        ) {
            Text("🦝  " + stringResource(R.string.hero_kicker).uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.hero_title),
                style = MaterialTheme.typography.displaySmall.merge(TextStyle(brush = accentBrush(accent))),
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.hero_text), style = MaterialTheme.typography.bodyLarge, color = Color(0xFFD8D2E4))
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.arts_count, arts.size), style = MaterialTheme.typography.labelLarge, color = Muted)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onSlideshow) {
                    Icon(Icons.Default.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.slideshow))
                }
                FilledTonalButton(onClick = onRandom) {
                    Icon(Icons.Default.Casino, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.random_art))
                }
            }
        }
    }
}

@Composable
private fun ArtOfDayCard(art: Art, onOpen: () -> Unit, onPost: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), Card, Card)))
            .clickable(onClick = onOpen)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtThumb(art, Modifier.width(124.dp).aspectRatioSafe(art.ratio).clip(RoundedCornerShape(16.dp)))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("✨ " + stringResource(R.string.art_of_day).uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(art.displayTitle(), style = MaterialTheme.typography.titleLarge)
            Text(art.category.emoji + " " + stringResource(art.category.label), style = MaterialTheme.typography.bodyMedium, color = Muted)
            Spacer(Modifier.height(2.dp))
            Text(stringResource(R.string.art_of_day_hint), style = MaterialTheme.typography.bodySmall, color = Muted)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onOpen, contentPadding = PaddingValues(horizontal = 14.dp)) { Text(stringResource(R.string.open)) }
                OutlinedButton(onClick = onPost, contentPadding = PaddingValues(horizontal = 12.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun Filters(all: List<Art>, cat: Category?, q: String, onCat: (Category?) -> Unit, onQuery: (String) -> Unit) {
    val focus = LocalFocusManager.current
    Column(Modifier.padding(top = 4.dp)) {
        OutlinedTextField(
            value = q,
            onValueChange = onQuery,
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                AnimatedVisibility(q.isNotEmpty()) {
                    IconButton(onClick = { onQuery(""); focus.clearFocus() }) { Icon(Icons.Default.Close, null) }
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Card,
                focusedContainerColor = Card,
                unfocusedBorderColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Chip(stringResource(R.string.cat_all) + "  " + all.size, cat == null) { onCat(null) }
            }
            items(Category.entries.toList()) { c ->
                val n = all.count { it.category == c }
                if (n > 0) Chip("${c.emoji} ${stringResource(c.label)}  $n", cat == c) { onCat(if (cat == c) null else c) }
            }
        }
        Spacer(Modifier.height(4.dp))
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
