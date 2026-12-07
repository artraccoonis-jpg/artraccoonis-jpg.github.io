package io.github.artraccoonis.studio.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import io.github.artraccoonis.studio.MainActivity
import io.github.artraccoonis.studio.R
import io.github.artraccoonis.studio.app
import io.github.artraccoonis.studio.widget.ArtOfDayWidget
import java.util.concurrent.TimeUnit

/** Раз в несколько часов: обновляет галерею, виджет «Арт дня» и сообщает о новых артах. */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext.app
        app.arts.refresh()
        val arts = app.arts.arts.value
        val seen = app.prefs.seenMax()
        val fresh = arts.filter { it.m > seen }
        if (seen > 0 && fresh.isNotEmpty() && app.prefs.notifyEnabled()) notifyNew(fresh.size, fresh.first())
        arts.maxOfOrNull { it.m }?.let { if (it > seen) app.prefs.setSeenMax(it) }
        runCatching { ArtOfDayWidget().updateAll(applicationContext) }
        return Result.success()
    }

    private suspend fun notifyNew(count: Int, art: io.github.artraccoonis.studio.data.Art) {
        val ctx = applicationContext
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, ctx.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_DEFAULT))
        }
        val intent = Intent(ctx, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(MainActivity.EXTRA_ART, art.id)
        val pi = PendingIntent.getActivity(ctx, 1, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val bmp = (ctx.imageLoader.execute(ImageRequest.Builder(ctx).data(art.thumbUrl).allowHardware(false).build()) as? SuccessResult)
            ?.image?.toBitmap()
        val title = if (count == 1) ctx.getString(R.string.notif_title) else ctx.getString(R.string.notif_title_many, count)
        val text = art.title(ctx.resources.configuration.locales[0], ctx.getString(art.category.label))
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_raccoon)
            .setColor(0xFFFF8A3D.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .apply { if (bmp != null) setLargeIcon(bmp).setStyle(NotificationCompat.BigPictureStyle().bigPicture(bmp).bigLargeIcon(null as android.graphics.Bitmap?)) }
            .build()
        NotificationManagerCompat.from(ctx).notify(1, n)
    }

    companion object {
        private const val CHANNEL = "new_arts"
        private const val NAME = "refresh"

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<RefreshWorker>(6, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
