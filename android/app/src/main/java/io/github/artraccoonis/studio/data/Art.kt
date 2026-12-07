package io.github.artraccoonis.studio.data

import androidx.annotation.StringRes
import io.github.artraccoonis.studio.BuildConfig
import io.github.artraccoonis.studio.R
import kotlinx.serialization.Serializable
import java.util.Locale

/** Один арт галереи — формат совпадает с arts.json сайта. */
@Serializable
data class Art(
    val f: String,
    val c: String,
    val t: String,
    val u: String,
    val m: Int,
    val w: Int,
    val h: Int,
    val tw: Int = 0,
    val th: Int = 0,
) {
    val id: String get() = f.substringBeforeLast('.')
    val thumbUrl: String get() = BuildConfig.SITE_URL + "img/thumb/" + f
    val fullUrl: String get() = BuildConfig.SITE_URL + "img/full/" + f
    val previewAsset: String get() = "file:///android_asset/preview/$f"
    val siteUrl: String get() = BuildConfig.SITE_URL + "#art-" + id
    val ratio: Float get() = if (h > 0) w.toFloat() / h else 0.7f
    val category: Category get() = Category.of(c)

    /** Название: на русском как на сайте, на других языках — «Категория #N». */
    fun title(locale: Locale, categoryName: String): String {
        if (locale.language == "ru") return t
        val n = t.substringAfterLast('#', "").trim()
        return if (n.isNotEmpty()) "$categoryName #$n" else categoryName
    }
}

enum class Category(val key: String, @StringRes val label: Int, val emoji: String) {
    NEKO("neko", R.string.cat_neko, "🐱"),
    HW("hw", R.string.cat_hw, "🎃"),
    FANTASY("fantasy", R.string.cat_fantasy, "🗡️"),
    CITY("city", R.string.cat_city, "🌃"),
    HEROES("heroes", R.string.cat_heroes, "⚔️"),
    GIRLS("girls", R.string.cat_girls, "🌸");

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key } ?: GIRLS
    }
}

/** «Арт дня» выбирается так же, как на сайте: по номеру суток из списка безопасных артов. */
object ArtOfDay {
    private val SAFE = listOf(
        "g3079_02", "g3067_10", "g3019_56", "g3023_52",
        "g3020_55", "g3028_48", "g3021_54", "g3026_50",
    )

    fun pick(arts: List<Art>, now: Long = System.currentTimeMillis()): Art? {
        if (arts.isEmpty()) return null
        val day = (now / 86_400_000L).toInt()
        val pool = SAFE.mapNotNull { id -> arts.firstOrNull { it.id == id } }.ifEmpty { arts }
        return pool[day % pool.size]
    }
}
