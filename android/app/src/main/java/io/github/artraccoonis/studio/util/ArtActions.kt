package io.github.artraccoonis.studio.util

import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import io.github.artraccoonis.studio.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File

enum class WallpaperTarget { HOME, LOCK, BOTH }

object ArtActions {

    private suspend fun bytes(context: Context, url: String): ByteArray = withContext(Dispatchers.IO) {
        context.app.http.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) error("HTTP ${r.code}")
            r.body!!.bytes()
        }
    }

    private fun mime(data: ByteArray) = if (data.size > 4 && data[1] == 'P'.code.toByte() && data[2] == 'N'.code.toByte()) "png" else "jpg"

    /** Сохраняет оригинал в «Галерея → Pictures/ArtRaccoon». */
    suspend fun saveToGallery(context: Context, url: String, name: String): Boolean =
        runCatching { saveBytes(context, bytes(context, url), name) }.getOrDefault(false)

    suspend fun saveFile(context: Context, file: File, name: String): Boolean =
        runCatching { saveBytes(context, withContext(Dispatchers.IO) { file.readBytes() }, name) }.getOrDefault(false)

    private suspend fun saveBytes(context: Context, data: ByteArray, name: String): Boolean = runCatching {
        val ext = mime(data)
        withContext(Dispatchers.IO) {
            val file = "ArtRaccoon-$name.$ext"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, file)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/$ext".replace("jpg", "jpeg"))
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ArtRaccoon")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)!!
                resolver.openOutputStream(uri)!!.use { it.write(data) }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "ArtRaccoon")
                dir.mkdirs()
                val out = File(dir, file)
                out.writeBytes(data)
                android.media.MediaScannerConnection.scanFile(context, arrayOf(out.path), null, null)
            }
        }
        true
    }.getOrDefault(false)

    suspend fun setWallpaper(context: Context, url: String, target: WallpaperTarget): Boolean =
        runCatching { wallpaperBytes(context, bytes(context, url), target) }.getOrDefault(false)

    suspend fun setWallpaperFile(context: Context, file: File, target: WallpaperTarget): Boolean =
        runCatching { wallpaperBytes(context, withContext(Dispatchers.IO) { file.readBytes() }, target) }.getOrDefault(false)

    private suspend fun wallpaperBytes(context: Context, data: ByteArray, target: WallpaperTarget): Boolean = runCatching {
        withContext(Dispatchers.IO) {
            val bmp = BitmapFactory.decodeByteArray(data, 0, data.size)!!
            val wm = WallpaperManager.getInstance(context)
            val flags = when (target) {
                WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            wm.setBitmap(bmp, null, true, flags)
        }
        true
    }.getOrDefault(false)

    /** Делится самой картинкой (а не только ссылкой) — с подписью и ссылкой на пост. */
    suspend fun shareImage(context: Context, url: String, name: String, text: String): Boolean =
        runCatching { shareBytes(context, bytes(context, url), name, text) }.getOrDefault(false)

    suspend fun shareFile(context: Context, file: File, name: String, text: String): Boolean =
        runCatching { shareBytes(context, withContext(Dispatchers.IO) { file.readBytes() }, name, text) }.getOrDefault(false)

    private suspend fun shareBytes(context: Context, data: ByteArray, name: String, text: String): Boolean = runCatching {
        val ext = mime(data)
        val uri = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            val f = File(dir, "ArtRaccoon-$name.$ext")
            f.writeBytes(data)
            FileProvider.getUriForFile(context, context.packageName + ".files", f)
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = if (ext == "png") "image/png" else "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)

    fun openUrl(context: Context, url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
        }
    }

    /** Открывает бота в Telegram, по возможности сразу с подставленным текстом. */
    fun openBot(context: Context, username: String, text: String? = null) {
        val q = if (text.isNullOrBlank()) "" else "?text=" + Uri.encode(text)
        val tg = Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=$username" + q.replace("?", "&")))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(tg)
        } catch (_: ActivityNotFoundException) {
            openUrl(context, "https://t.me/$username$q")
        }
    }

    fun copy(context: Context, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("prompt", text))
    }
}
