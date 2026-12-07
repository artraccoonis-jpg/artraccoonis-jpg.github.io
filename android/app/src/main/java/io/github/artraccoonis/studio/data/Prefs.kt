package io.github.artraccoonis.studio.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.store by preferencesDataStore("settings")

class Prefs(private val context: Context) {
    private object K {
        val FAV = stringSetPreferencesKey("fav")
        val ACCENT = intPreferencesKey("accent")
        val SLIDE = intPreferencesKey("slide_sec")
        val NOTIFY = booleanPreferencesKey("notify")
        val SEEN = intPreferencesKey("seen_max")
        val DEVICE = stringPreferencesKey("device_id")
        val HISTORY = stringPreferencesKey("bot_history")
        val RELAY = stringPreferencesKey("relay_url")
        val TOKEN = stringPreferencesKey("bot_token")
        val BOTNAME = stringPreferencesKey("bot_name")
        val UISCALE = intPreferencesKey("ui_scale")
    }

    val favorites: Flow<Set<String>> = context.store.data.map { it[K.FAV] ?: emptySet() }
    val accent: Flow<Int> = context.store.data.map { it[K.ACCENT] ?: 0 }
    val slideSeconds: Flow<Int> = context.store.data.map { it[K.SLIDE] ?: 4 }
    val notify: Flow<Boolean> = context.store.data.map { it[K.NOTIFY] ?: false }
    val history: Flow<String> = context.store.data.map { it[K.HISTORY] ?: "[]" }
    val relayUrl: Flow<String> = context.store.data.map { it[K.RELAY] ?: "" }
    val botToken: Flow<String> = context.store.data.map { it[K.TOKEN] ?: "" }
    val botName: Flow<String> = context.store.data.map { it[K.BOTNAME] ?: "" }
    val uiScale: Flow<Int> = context.store.data.map { it[K.UISCALE] ?: 0 }
    suspend fun setUiScale(v: Int) = context.store.edit { it[K.UISCALE] = v }

    suspend fun setRelayUrl(v: String) = context.store.edit { it[K.RELAY] = v }
    suspend fun setBotToken(v: String) = context.store.edit { it[K.TOKEN] = v }
    suspend fun setBotName(v: String) = context.store.edit { it[K.BOTNAME] = v }

    suspend fun toggleFavorite(file: String): Boolean {
        var added = false
        context.store.edit {
            val cur = it[K.FAV] ?: emptySet()
            added = file !in cur
            it[K.FAV] = if (added) cur + file else cur - file
        }
        return added
    }

    suspend fun setAccent(i: Int) = context.store.edit { it[K.ACCENT] = i }
    suspend fun setSlideSeconds(s: Int) = context.store.edit { it[K.SLIDE] = s }
    suspend fun setNotify(on: Boolean) = context.store.edit { it[K.NOTIFY] = on }
    suspend fun setHistory(v: String) = context.store.edit { it[K.HISTORY] = v }

    suspend fun seenMax(): Int = context.store.data.first()[K.SEEN] ?: 0
    suspend fun setSeenMax(v: Int) = context.store.edit { it[K.SEEN] = v }
    suspend fun notifyEnabled(): Boolean = notify.first()

    /** Анонимный идентификатор установки — нужен боту для дневного лимита. */
    suspend fun deviceId(): String {
        context.store.data.first()[K.DEVICE]?.let { return it }
        val id = UUID.randomUUID().toString()
        context.store.edit { it[K.DEVICE] = id }
        return id
    }
}
