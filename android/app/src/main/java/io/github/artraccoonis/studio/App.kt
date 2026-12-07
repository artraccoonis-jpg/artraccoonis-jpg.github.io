package io.github.artraccoonis.studio

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import io.github.artraccoonis.studio.data.ArtRepository
import io.github.artraccoonis.studio.data.BotRepository
import io.github.artraccoonis.studio.data.Prefs
import io.github.artraccoonis.studio.work.RefreshWorker
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class App : Application(), SingletonImageLoader.Factory {

    val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }
    val prefs by lazy { Prefs(this) }
    val arts by lazy { ArtRepository(this, http) }
    val bot by lazy { BotRepository(this, http, prefs) }

    override fun onCreate() {
        super.onCreate()
        runCatching { RefreshWorker.schedule(this) }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { http })) }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("images"))
                    .maxSizeBytes(300L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .build()
}

val android.content.Context.app: App get() = applicationContext as App
