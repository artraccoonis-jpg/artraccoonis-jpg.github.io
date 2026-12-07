package io.github.artraccoonis.studio.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.artraccoonis.studio.app
import io.github.artraccoonis.studio.data.Art
import io.github.artraccoonis.studio.data.ArtOfDay
import io.github.artraccoonis.studio.data.Category
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Что открыто в полноэкранном просмотре: список артов и с какого начать. */
data class ViewerRequest(val arts: List<Art>, val start: Int, val slideshow: Boolean = false)

sealed interface UiEvent {
    data class Message(val res: Int, val arg: Int? = null) : UiEvent
    data class Text(val text: String) : UiEvent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application.app

    val arts: StateFlow<List<Art>> = app.arts.arts
    val favorites = app.prefs.favorites.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val accent = app.prefs.accent.stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val slideSeconds = app.prefs.slideSeconds.stateIn(viewModelScope, SharingStarted.Eagerly, 4)
    val uiScale = app.prefs.uiScale.stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val notify = app.prefs.notify.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val category = MutableStateFlow<Category?>(null)
    val query = MutableStateFlow("")

    val filtered: StateFlow<List<Art>> = combine(arts, category, query) { list, cat, q ->
        val needle = q.trim().lowercase()
        list.filter { a ->
            (cat == null || a.category == cat) &&
                (needle.isEmpty() || a.t.lowercase().contains(needle) || a.c.contains(needle))
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, arts.value)

    val favoriteArts: StateFlow<List<Art>> = combine(arts, favorites) { list, fav ->
        list.filter { it.f in fav }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val artOfDay: StateFlow<Art?> = arts.map { ArtOfDay.pick(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ArtOfDay.pick(arts.value))

    val viewer = MutableStateFlow<ViewerRequest?>(null)
    val refreshing = MutableStateFlow(false)
    val offline = MutableStateFlow(false)
    val events = MutableStateFlow<UiEvent?>(null)

    init { refresh(silent = true) }

    fun refresh(silent: Boolean = false) {
        if (refreshing.value) return
        viewModelScope.launch {
            if (!silent) refreshing.value = true
            val fresh = app.arts.refresh()
            offline.value = fresh == null
            if (!silent && fresh != null && fresh.isNotEmpty()) {
                events.value = UiEvent.Message(io.github.artraccoonis.studio.R.string.new_arts_loaded, fresh.size)
            }
            arts.value.maxOfOrNull { it.m }?.let { app.prefs.setSeenMax(maxOf(it, app.prefs.seenMax())) }
            refreshing.value = false
        }
    }

    fun toggleFavorite(art: Art) = viewModelScope.launch {
        val added = app.prefs.toggleFavorite(art.f)
        events.value = UiEvent.Message(
            if (added) io.github.artraccoonis.studio.R.string.fav_added else io.github.artraccoonis.studio.R.string.fav_removed,
        )
    }

    fun open(list: List<Art>, art: Art, slideshow: Boolean = false) {
        val i = list.indexOf(art).coerceAtLeast(0)
        viewer.value = ViewerRequest(list.ifEmpty { listOf(art) }, i, slideshow)
    }

    fun openById(id: String) {
        val list = arts.value
        list.firstOrNull { it.id == id || it.f == id }?.let { open(list, it) }
    }

    fun random() {
        val list = filtered.value.ifEmpty { arts.value }
        if (list.isNotEmpty()) open(list, list.random())
    }

    fun slideshow() {
        val list = filtered.value.ifEmpty { arts.value }
        if (list.isNotEmpty()) open(list, list.first(), slideshow = true)
    }

    fun closeViewer() { viewer.value = null }
    fun setAccent(i: Int) = viewModelScope.launch { app.prefs.setAccent(i) }
    fun setUiScale(i: Int) = viewModelScope.launch { app.prefs.setUiScale(i) }
    fun setSlideSeconds(s: Int) = viewModelScope.launch { app.prefs.setSlideSeconds(s) }
    fun setNotify(on: Boolean) = viewModelScope.launch { app.prefs.setNotify(on) }
    fun consumeEvent() { events.value = null }
}
