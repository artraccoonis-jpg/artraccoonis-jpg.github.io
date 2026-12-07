package io.github.artraccoonis.studio.data

import android.content.Context
import io.github.artraccoonis.studio.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

/**
 * Галерея берётся с сайта (arts.json), поэтому новые арты появляются в приложении
 * сразу после публикации на сайте. Последний удачный ответ сохраняется на устройстве,
 * а копия из APK позволяет открыть галерею даже при первом запуске без сети.
 */
class ArtRepository(private val context: Context, private val http: OkHttpClient) {

    private val json = Json { ignoreUnknownKeys = true }
    private val cacheFile = File(context.filesDir, "arts.json")

    private val _arts = MutableStateFlow(loadLocal())
    val arts: StateFlow<List<Art>> = _arts.asStateFlow()

    private fun loadLocal(): List<Art> {
        runCatching { if (cacheFile.exists()) return parse(cacheFile.readText()) }
        return runCatching {
            context.assets.open("arts.json").bufferedReader().use { parse(it.readText()) }
        }.getOrDefault(emptyList())
    }

    private fun parse(text: String): List<Art> =
        json.decodeFromString<List<Art>>(text).sortedWith(compareByDescending<Art> { it.m }.thenBy { it.f })

    /** Обновляет список с сайта. Возвращает новые арты или null, если сети нет. */
    suspend fun refresh(): List<Art>? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(BuildConfig.SITE_URL + "arts.json")
                .cacheControl(CacheControl.FORCE_NETWORK)
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body!!.string()
                val list = parse(body)
                if (list.isEmpty()) error("empty")
                val old = _arts.value.map { it.f }.toSet()
                cacheFile.writeText(body)
                _arts.value = list
                list.filter { it.f !in old }
            }
        }.getOrNull()
    }
}
