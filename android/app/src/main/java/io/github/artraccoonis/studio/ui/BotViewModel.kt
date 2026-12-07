package io.github.artraccoonis.studio.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.artraccoonis.studio.app
import io.github.artraccoonis.studio.data.BOT_USERNAME
import io.github.artraccoonis.studio.data.GenItem
import io.github.artraccoonis.studio.data.Quota
import io.github.artraccoonis.studio.util.ArtActions
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class BotViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = application.app.bot
    val apiEnabled = repo.apiEnabled

    val prompt = MutableStateFlow("")
    val quota = MutableStateFlow<Quota?>(null)
    val sending = MutableStateFlow(false)
    val history: StateFlow<List<GenItem>> = repo.history.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    private val polls = mutableMapOf<String, Job>()

    init {
        refreshQuota()
        viewModelScope.launch {
            // Продолжаем следить за запросами, которые были в очереди до закрытия приложения
            repo.history.first().filter { it.active }.forEach { watch(it) }
        }
    }

    fun refreshQuota() = viewModelScope.launch { quota.value = repo.quota() }

    /** Возвращает true, если описание ушло в Telegram (а не рисуется внутри приложения). */
    fun submit(lang: String): Boolean {
        val text = prompt.value.trim()
        if (text.isEmpty() || sending.value) return false
        val ctx = getApplication<Application>()
        if (!apiEnabled) {
            ArtActions.copy(ctx, text)
            ArtActions.openBot(ctx, BOT_USERNAME, text)
            viewModelScope.launch { repo.recordTelegram(text) }
            return true
        }
        sending.value = true
        viewModelScope.launch {
            val item = repo.submit(text, lang)
            sending.value = false
            if (item.active) {
                prompt.value = ""
                watch(item)
            }
            quota.value = repo.quota()
        }
        return false
    }

    private fun watch(item: GenItem) {
        if (polls[item.id]?.isActive == true) return
        polls[item.id] = viewModelScope.launch {
            var cur = item
            while (isActive && cur.active) {
                delay(if (cur.status == "running") 2_000 else 4_000)
                cur = repo.poll(cur)
            }
            quota.value = repo.quota()
        }
    }

    fun clearHistory() = viewModelScope.launch { repo.clearHistory() }
}
