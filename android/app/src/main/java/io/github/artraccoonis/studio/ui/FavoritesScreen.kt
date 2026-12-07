package io.github.artraccoonis.studio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artraccoonis.studio.R

@Composable
fun FavoritesScreen(vm: MainViewModel, bottomPadding: PaddingValues, onGoGallery: () -> Unit) {
    val arts by vm.favoriteArts.collectAsState()
    val fav by vm.favorites.collectAsState()

    if (arts.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(bottomPadding), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 360.dp).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("♡", fontSize = 72.sp, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.fav_empty_title), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.fav_empty_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = onGoGallery) { Text(stringResource(R.string.go_to_gallery)) }
            }
        }
        return
    }
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(158.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = bottomPadding.calculateBottomPadding() + 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalItemSpacing = 10.dp,
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = StaggeredGridItemSpan.FullLine) {
            Row(
                Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(top = 22.dp, bottom = 6.dp, start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("♥ " + stringResource(R.string.tab_favorites), style = MaterialTheme.typography.headlineMedium)
                    MutedText(stringResource(R.string.arts_count, arts.size))
                }
                FilledTonalButton(onClick = { vm.open(arts, arts.first(), slideshow = true) }) {
                    Icon(Icons.Default.PlayArrow, null)
                    Text(stringResource(R.string.slideshow))
                }
            }
        }
        items(arts, key = { it.f }) { a ->
            ArtTile(a, a.f in fav, onClick = { vm.open(arts, a) }, onFav = { vm.toggleFavorite(a) }, modifier = Modifier.animateItem())
        }
    }
}
