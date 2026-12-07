package io.github.artraccoonis.studio.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.artraccoonis.studio.R
import io.github.artraccoonis.studio.app
import io.github.artraccoonis.studio.data.BOT_USERNAME
import io.github.artraccoonis.studio.data.BotArt
import io.github.artraccoonis.studio.data.BotException
import io.github.artraccoonis.studio.data.BotRepository
import io.github.artraccoonis.studio.data.GenItem
import io.github.artraccoonis.studio.data.Me
import io.github.artraccoonis.studio.util.ArtActions
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

enum class BotMode { LOADING, TELEGRAM, LOGIN, READY }

/** Текущая генерация: очередь → рисую → готово (файл) / ошибка. */
data class CurrentGen(
    val job: Long,
    val prompt: String,
    val status: String = "queued",
    val pos: Int = 0,
    val file: File? = null,
    val error: String? = null,
) {
    val active get() = status == "queued" || status == "running"
}

class BotViewModel @JvmOverloads constructor(
    application: Application,
    private val repo: BotRepository = application.app.bot,
) : AndroidViewModel(application) {

    val prompt = MutableStateFlow("")
    val me = MutableStateFlow<Me?>(null)
    val style = MutableStateFlow<String?>(null)
    val size = MutableStateFlow<String?>(null)
    val current = MutableStateFlow<CurrentGen?>(null)
    val arts = MutableStateFlow<List<BotArt>>(emptyList())
    val images = MutableStateFlow<Map<Long, File>>(emptyMap())
    val sending = MutableStateFlow(false)
    /** Окно «Пакеты и подписки» (открывается с экрана «Создать» и из панели баланса). */
    val packsOpen = MutableStateFlow(false)
    val linking = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)
    val messageRes = MutableStateFlow<Int?>(null)
    val tgHistory: StateFlow<List<GenItem>> = repo.tgHistory.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val relay = repo.relayUrl.stateIn(viewModelScope, SharingStarted.Eagerly, "")
    private val token = repo.token.stateIn(viewModelScope, SharingStarted.Eagerly, "")
    private val configLoaded = MutableStateFlow(false)
    val accountName = repo.accountName.stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val mode: StateFlow<BotMode> = combine(relay, token, configLoaded) { r, t, loaded ->
        when {
            r.isBlank() -> if (loaded) BotMode.TELEGRAM else BotMode.LOADING
            t.isBlank() -> BotMode.LOGIN
            else -> BotMode.READY
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BotMode.LOADING)

    private var linkJob: Job? = null
    private var pollJob: Job? = null
    private var linkCode: String? = null

    init {
        viewModelScope.launch {
            repo.refreshConfig()
            configLoaded.value = true
            if (repo.token.first().isNotBlank()) refresh()
        }
    }

    private fun report(e: Throwable) {
        val b = e as? BotException
        when {
            b == null -> messageRes.value = R.string.bot_unreachable
            b.code == "NETWORK" || b.code == "UPSTREAM" || b.code == "BUSY" || b.http >= 500 -> messageRes.value = R.string.bot_unreachable
            b.http == 401 -> messageRes.value = R.string.bot_relogin
            else -> message.value = b.message
        }
    }

    /** Обновить баланс, стили и «Мои арты» (при входе на экран и после оплаты). */
    fun refresh() = viewModelScope.launch {
        if (token.value.isBlank() && repo.token.first().isBlank()) return@launch
        try {
            val m = repo.me()
            me.value = m
            if (style.value == null) style.value = m.s.style
            if (size.value == null) size.value = m.s.size
            if (prompt.value.isBlank() && m.draft.isNotBlank()) prompt.value = m.draft
            // продолжить следить за генерацией, которая уже стоит в очереди
            val q = m.queued.lastOrNull()
            if (q != null && current.value?.job != q.id) {
                current.value = CurrentGen(q.id, m.draft, pos = q.pos)
                watch(q.id)
            }
            arts.value = repo.arts()
        } catch (e: Exception) { report(e) }
    }

    fun loadImage(id: Long) {
        if (images.value.containsKey(id)) return
        viewModelScope.launch {
            repo.image(id)?.let { f -> images.value = images.value + (id to f) }
        }
    }

    // ---------- вход через Telegram ----------
    fun login() {
        if (linking.value) { linkCode?.let { openLink(it) }; return }
        linking.value = true
        linkJob = viewModelScope.launch {
            try {
                val s = repo.linkStart()
                linkCode = s.code
                ArtActions.openUrl(getApplication(), s.url)
                val until = System.currentTimeMillis() + 10 * 60_000
                while (isActive && System.currentTimeMillis() < until) {
                    delay(2_500)
                    val r = try { repo.linkCheck(s.code) } catch (e: BotException) { if (e.http == 410 || e.http == 403) { report(e); break } else continue }
                    if (r.token != null) {
                        messageRes.value = R.string.bot_linked
                        refresh()
                        break
                    }
                }
            } catch (e: Exception) { report(e) }
            linking.value = false
            linkCode = null
        }
    }

    private fun openLink(code: String) = ArtActions.openUrl(getApplication(), "https://t.me/$BOT_USERNAME?start=app_$code")

    fun cancelLogin() { linkJob?.cancel(); linking.value = false; linkCode = null }

    fun logout() = viewModelScope.launch {
        pollJob?.cancel()
        repo.logout()
        me.value = null; arts.value = emptyList(); current.value = null; images.value = emptyMap()
    }

    // ---------- генерация ----------
    fun generate() {
        val text = prompt.value.trim()
        if (text.isEmpty() || sending.value) return
        if (mode.value != BotMode.READY) { sendToTelegram(); return }
        sending.value = true
        viewModelScope.launch {
            try {
                val r = repo.gen(text, style.value, size.value)
                if (r.job != null) {
                    current.value = CurrentGen(r.job, text, pos = r.pos ?: 0)
                    watch(r.job)
                } else {
                    message.value = r.error
                }
                me.value = runCatching { repo.me() }.getOrDefault(me.value)
            } catch (e: Exception) { report(e) }
            sending.value = false
        }
    }

    private fun watch(id: Long) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            var misses = 0
            while (isActive) {
                delay(if (current.value?.status == "running") 2_500 else 4_000)
                val r = try { repo.job(id) } catch (e: Exception) { if (++misses > 5) { report(e); break } else continue }
                misses = 0
                val cur = current.value?.takeIf { it.job == id } ?: break
                when (r.status) {
                    "queued", "running" -> current.value = cur.copy(status = r.status, pos = r.pos)
                    "done" -> {
                        current.value = cur.copy(status = "done", pos = 0)
                        val f = if (r.hasImg && r.art?.nsfw != true) repo.image(id) else null
                        current.value = current.value?.copy(file = f)
                        if (f != null) images.value = images.value + (id to f)
                        arts.value = runCatching { repo.arts() }.getOrDefault(arts.value)
                        me.value = runCatching { repo.me() }.getOrDefault(me.value)
                        break
                    }
                    else -> {
                        val err = getApplication<Application>().getString(
                            if (r.status == "cancelled" || r.status == "gone") R.string.bot_cancelled else R.string.bot_failed_refund,
                        )
                        current.value = cur.copy(status = "failed", error = err)
                        me.value = runCatching { repo.me() }.getOrDefault(me.value)
                        break
                    }
                }
            }
        }
    }

    fun cancelCurrent() {
        val c = current.value ?: return
        viewModelScope.launch {
            try { repo.cancel(c.job) } catch (e: Exception) { report(e) }
        }
    }

    fun dismissCurrent() { if (current.value?.active != true) current.value = null }

    // ---------- оплата ⭐ (только в Telegram, как в боте) ----------
    fun buy(pack: Int? = null, tier: String? = null) = viewModelScope.launch {
        try {
            val link = repo.invoice(pack, tier)
            if (link != null) ArtActions.openUrl(getApplication(), link) else ArtActions.openBot(getApplication(), BOT_USERNAME)
        } catch (e: Exception) { report(e) }
    }

    // ---------- режим без посредника ----------
    private fun sendToTelegram() {
        val text = prompt.value.trim()
        val ctx = getApplication<Application>()
        ArtActions.copy(ctx, text)
        ArtActions.openBot(ctx, BOT_USERNAME, text)
        viewModelScope.launch { repo.recordTelegram(text) }
        messageRes.value = R.string.bot_copied
    }

    fun clearTgHistory() = viewModelScope.launch { repo.clearTgHistory() }
}
