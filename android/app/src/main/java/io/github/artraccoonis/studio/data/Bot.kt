package io.github.artraccoonis.studio.data

import android.content.Context
import io.github.artraccoonis.studio.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.CacheControl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

const val BOT_USERNAME = "RaccoonasBot"

// ---------- ответы бота (те же поля, что получает Mini App) ----------

@Serializable data class MeUser(val id: Long = 0, val name: String = "", val banned: Boolean = false)
@Serializable data class SubInfo(val key: String = "", val name: String = "", val untilTxt: String = "", val daily: Int = 0)
@Serializable data class Sale(val pct: Int = 0, val untilTxt: String = "")
@Serializable data class Pack(val g: Int, val full: Double = 0.0, val stars: Double = 0.0)
@Serializable data class SubTier(val key: String, val name: String = "", val stars: Double = 0.0, val daily: Int = 0, val noCooldown: Boolean = false)
@Serializable
data class Wallet(
    val bonus: Int = 0,
    val paid: Int = 0,
    val dcount: Int = 0,
    val daily: Int = 5,
    val total: Int = 0,
    val left: Int = 0,
    val sub: SubInfo? = null,
    val sale: Sale? = null,
    val packs: List<Pack> = emptyList(),
    val subs: List<SubTier> = emptyList(),
)
@Serializable data class StyleItem(val key: String, val name: String)
@Serializable data class SizeItem(val key: String, val w: Int = 832, val h: Int = 1216)
@Serializable data class BotSettings(val style: String = "anime", val size: String = "2:3")
@Serializable data class QItem(val id: Long, val pos: Int = 0)
@Serializable
data class Me(
    val user: MeUser = MeUser(),
    val s: BotSettings = BotSettings(),
    val draft: String = "",
    val wallet: Wallet = Wallet(),
    val cost: String = "",
    val styles: List<StyleItem> = emptyList(),
    val sizes: List<SizeItem> = emptyList(),
    val queued: List<QItem> = emptyList(),
)
@Serializable data class GenResp(val job: Long? = null, val pos: Int? = null, val error: String? = null)
@Serializable data class JobArt(val j: Long = 0, val raw: String = "", val wh: String? = null, val nsfw: Boolean = false)
@Serializable data class JobResp(val id: Long = 0, val status: String = "gone", val pos: Int = 0, val art: JobArt? = null, val hasImg: Boolean = false)
@Serializable data class BotArt(val j: Long, val at: Long = 0, val raw: String = "", val wh: String? = null, val style: String? = null, val seed: Long? = null)
@Serializable private data class ArtsResp(val arts: List<BotArt> = emptyList())
@Serializable private data class ImgResp(val n: Int, val c: Int = 0, val data: String)
@Serializable private data class InvoiceResp(val link: String? = null)
@Serializable data class LinkStart(val code: String, val url: String)
@Serializable data class LinkCheck(val pending: Boolean = false, val token: String? = null, val name: String? = null, val username: String? = null)
@Serializable private data class ErrBody(val error: String = "", val message: String = "")
@Serializable private data class SiteConfig(val bot_api: String = "")

/** Запись о запросе, отправленном боту в Telegram (режим без посредника). */
@Serializable
data class GenItem(
    val id: String = UUID.randomUUID().toString(),
    val prompt: String,
    val time: Long = System.currentTimeMillis(),
    val status: String = "telegram",
)

class BotException(val code: String, message: String, val http: Int = 0) : Exception(message)

/**
 * Генерация через бота @RaccoonasBot. Приложение ходит к посреднику студии (apprelay в репозитории
 * бота), а тот вызывает код бота — поэтому баланс, бесплатные в день, очередь, «Мои арты» и оплата
 * общие с Telegram. Адрес посредника лежит на сайте (app/api.json) и может меняться без новой сборки.
 * Пока адреса нет, описание отправляется боту в Telegram.
 */
class BotRepository(
    private val context: Context,
    http: OkHttpClient,
    private val prefs: Prefs,
    private val configUrl: String = BuildConfig.SITE_URL + "app/api.json",
) {
    private val http = http.newBuilder().readTimeout(100, TimeUnit.SECONDS).callTimeout(120, TimeUnit.SECONDS).build()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = false }
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val imgDir = File(context.filesDir, "bot").apply { mkdirs() }
    private val imgLock = Mutex()

    val relayUrl: Flow<String> = prefs.relayUrl
    val token: Flow<String> = prefs.botToken
    val accountName: Flow<String> = prefs.botName

    // ---------- адрес посредника ----------
    suspend fun refreshConfig(): String {
        val fixed = BuildConfig.BOT_API_URL
        if (fixed.isNotBlank()) { prefs.setRelayUrl(fixed); return fixed }
        val fresh = withContext(Dispatchers.IO) {
            runCatching {
                http.newCall(Request.Builder().url(configUrl).cacheControl(CacheControl.FORCE_NETWORK).build()).execute().use { r ->
                    if (!r.isSuccessful) error("HTTP ${r.code}")
                    json.decodeFromString<SiteConfig>(r.body!!.string()).bot_api.trim()
                }
            }.getOrNull()
        }
        if (fresh != null) prefs.setRelayUrl(fresh)
        return fresh ?: prefs.relayUrl.first()
    }

    private suspend fun base(): String = prefs.relayUrl.first().trimEnd('/').ifEmpty { throw BotException("NO_RELAY", "no relay") }

    private suspend fun post(path: String, body: JsonObject, auth: Boolean): String {
        val url = base() + path
        val tok = if (auth) prefs.botToken.first() else ""
        return withContext(Dispatchers.IO) {
            val req = Request.Builder()
                .url(url)
                .post(body.toString().toRequestBody(jsonType))
                .header("User-Agent", "ArtRaccoon-Android/${BuildConfig.VERSION_NAME}")
                .apply { if (tok.isNotEmpty()) header("Authorization", "Bearer $tok") }
                .build()
            val resp = try { http.newCall(req).execute() } catch (e: Exception) { throw BotException("NETWORK", e.message ?: "network") }
            resp.use {
                val text = it.body?.string().orEmpty()
                if (!it.isSuccessful) {
                    val e = runCatching { json.decodeFromString<ErrBody>(text) }.getOrNull()
                    throw BotException(e?.error?.ifEmpty { null } ?: "HTTP_${it.code}", e?.message ?: "HTTP ${it.code}", it.code)
                }
                text
            }
        }
    }

    private suspend fun call(op: String, extra: JsonObject = JsonObject(emptyMap())): String {
        try {
            return post("/v1/call", JsonObject(extra + ("op" to JsonPrimitive(op))), auth = true)
        } catch (e: BotException) {
            if (e.http == 401) logoutLocal()
            throw e
        }
    }

    // ---------- вход через Telegram ----------
    suspend fun linkStart(): LinkStart = json.decodeFromString(post("/v1/link/start", JsonObject(emptyMap()), auth = false))

    suspend fun linkCheck(code: String): LinkCheck {
        val r = json.decodeFromString<LinkCheck>(post("/v1/link/check", buildJsonObject { put("code", code) }, auth = false))
        if (r.token != null) { prefs.setBotToken(r.token); prefs.setBotName(r.name.orEmpty()) }
        return r
    }

    suspend fun logout() {
        runCatching { post("/v1/logout", JsonObject(emptyMap()), auth = true) }
        logoutLocal()
    }

    private suspend fun logoutLocal() { prefs.setBotToken(""); prefs.setBotName("") }

    // ---------- операции бота ----------
    suspend fun me(): Me = json.decodeFromString<Me>(call("me")).also { if (it.user.name.isNotEmpty()) prefs.setBotName(it.user.name) }

    suspend fun gen(prompt: String, style: String?, size: String?): GenResp = json.decodeFromString(
        call("gen", buildJsonObject {
            put("prompt", prompt)
            put("s", buildJsonObject { style?.let { put("style", it) }; size?.let { put("size", it) } })
        }),
    )

    suspend fun job(id: Long): JobResp = json.decodeFromString(call("job", buildJsonObject { put("id", id) }))
    suspend fun cancel(id: Long) { call("cancel", buildJsonObject { put("id", id) }) }
    suspend fun arts(): List<BotArt> = json.decodeFromString<ArtsResp>(call("arts")).arts

    suspend fun invoice(pack: Int? = null, tier: String? = null): String? = json.decodeFromString<InvoiceResp>(
        call("invoice", buildJsonObject {
            if (tier != null) { put("kind", "sub"); put("tier", tier) } else { put("kind", "gens"); put("g", pack ?: 0) }
        }),
    ).link

    /** Картинка арта: из кэша на устройстве или кусками через бота. */
    suspend fun image(jobId: Long): File? = imgLock.withLock {
        val f = File(imgDir, "$jobId.png")
        if (f.exists() && f.length() > 0) return f
        runCatching {
            val out = java.io.ByteArrayOutputStream()
            var c = 0
            var n: Int
            do {
                val r = json.decodeFromString<ImgResp>(call("img", buildJsonObject { put("id", jobId); put("c", c) }))
                out.write(android.util.Base64.decode(r.data, android.util.Base64.DEFAULT))
                n = r.n
                c++
            } while (c < n)
            withContext(Dispatchers.IO) {
                val tmp = File(imgDir, "$jobId.tmp")
                tmp.writeBytes(out.toByteArray())
                tmp.renameTo(f)
            }
            f
        }.getOrNull()
    }

    // ---------- режим без посредника: история отправленных в Telegram описаний ----------
    val tgHistory: Flow<List<GenItem>> = prefs.history.map {
        runCatching { json.decodeFromString<List<GenItem>>(it) }.getOrDefault(emptyList())
    }

    suspend fun recordTelegram(prompt: String) {
        val cur = tgHistory.first()
        prefs.setHistory(json.encodeToString(kotlinx.serialization.builtins.ListSerializer(GenItem.serializer()), (listOf(GenItem(prompt = prompt)) + cur).take(50)))
    }

    suspend fun clearTgHistory() = prefs.setHistory("[]")
}

private operator fun JsonObject.plus(p: Pair<String, JsonPrimitive>): Map<String, kotlinx.serialization.json.JsonElement> = this.toMutableMap().apply { put(p.first, p.second) }
