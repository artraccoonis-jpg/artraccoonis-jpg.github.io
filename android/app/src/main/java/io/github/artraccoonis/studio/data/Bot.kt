package io.github.artraccoonis.studio.data

import android.content.Context
import io.github.artraccoonis.studio.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID

const val BOT_USERNAME = "RaccoonasBot"
const val FREE_PER_DAY = 5

@Serializable
data class Quota(
    @SerialName("free_left") val freeLeft: Int,
    @SerialName("free_total") val freeTotal: Int = FREE_PER_DAY,
    val credits: Int = 0,
)

@Serializable
data class GenItem(
    val id: String = UUID.randomUUID().toString(),
    val prompt: String,
    val time: Long = System.currentTimeMillis(),
    val job: String? = null,
    /** queued · running · done · failed · telegram */
    val status: String,
    val position: Int? = null,
    val image: String? = null,
    val error: String? = null,
) {
    val active get() = status == "queued" || status == "running"
}

@Serializable
private data class SubmitBody(val device: String, val prompt: String, val lang: String)

@Serializable
private data class SubmitResp(val job: String, val position: Int? = null)

@Serializable
private data class JobResp(
    val status: String,
    val position: Int? = null,
    val image: String? = null,
    val error: String? = null,
)

@Serializable
private data class ErrResp(val error: String = "", val message: String? = null)

class BotException(val code: String, message: String) : Exception(message)

/**
 * Генерация артов тем же ботом, что и в Telegram (@RaccoonasBot).
 *
 * Если при сборке задан BOT_API_URL, приложение рисует прямо внутри себя через HTTP-API бота
 * (контракт — android/BOT_API.md): та же очередь, тот же лимит 5 бесплатных в день.
 * Если адрес не задан, описание отправляется боту в Telegram.
 */
class BotRepository(
    private val context: Context,
    private val http: OkHttpClient,
    private val prefs: Prefs,
) {
    val apiEnabled: Boolean = BuildConfig.BOT_API_URL.isNotBlank()
    private val base = BuildConfig.BOT_API_URL.trimEnd('/')
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    val history: Flow<List<GenItem>> = prefs.history.map {
        runCatching { json.decodeFromString<List<GenItem>>(it) }.getOrDefault(emptyList())
    }

    private suspend fun save(transform: (List<GenItem>) -> List<GenItem>) {
        val cur = history.first()
        prefs.setHistory(json.encodeToString(transform(cur).take(100)))
    }

    suspend fun upsert(item: GenItem) = save { list ->
        if (list.any { it.id == item.id }) list.map { if (it.id == item.id) item else it }
        else listOf(item) + list
    }

    suspend fun clearHistory() = prefs.setHistory("[]")

    suspend fun recordTelegram(prompt: String) = upsert(GenItem(prompt = prompt, status = "telegram"))

    private fun Request.Builder.withDevice(device: String) =
        header("X-Device-Id", device).header("User-Agent", "ArtRaccoon-Android/${BuildConfig.VERSION_NAME}")

    private fun <T> call(req: Request, parse: (String) -> T): T {
        http.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val err = runCatching { json.decodeFromString<ErrResp>(body) }.getOrNull()
                throw BotException(err?.error ?: "http_${resp.code}", err?.message ?: "HTTP ${resp.code}")
            }
            return parse(body)
        }
    }

    suspend fun quota(): Quota? {
        if (!apiEnabled) return null
        val device = prefs.deviceId()
        return withContext(Dispatchers.IO) {
            runCatching {
                call(Request.Builder().url("$base/v1/quota?device=$device").withDevice(device).build()) {
                    json.decodeFromString<Quota>(it)
                }
            }.getOrNull()
        }
    }

    suspend fun submit(prompt: String, lang: String): GenItem {
        val device = prefs.deviceId()
        val item = withContext(Dispatchers.IO) {
            try {
                val body = json.encodeToString(SubmitBody(device, prompt, lang)).toRequestBody(jsonType)
                val r = call(Request.Builder().url("$base/v1/generate").withDevice(device).post(body).build()) {
                    json.decodeFromString<SubmitResp>(it)
                }
                GenItem(prompt = prompt, job = r.job, status = "queued", position = r.position)
            } catch (e: BotException) {
                GenItem(prompt = prompt, status = "failed", error = e.code)
            } catch (e: Exception) {
                GenItem(prompt = prompt, status = "failed", error = "network")
            }
        }
        upsert(item)
        return item
    }

    suspend fun poll(item: GenItem): GenItem {
        val job = item.job ?: return item
        val device = prefs.deviceId()
        val upd = withContext(Dispatchers.IO) {
            runCatching {
                call(Request.Builder().url("$base/v1/jobs/$job").withDevice(device).build()) {
                    json.decodeFromString<JobResp>(it)
                }
            }.getOrNull()
        } ?: return item
        val next = item.copy(status = upd.status, position = upd.position, image = upd.image, error = upd.error)
        if (next != item) upsert(next)
        return next
    }
}
