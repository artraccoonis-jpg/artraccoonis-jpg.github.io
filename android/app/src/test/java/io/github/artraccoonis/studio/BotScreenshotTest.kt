package io.github.artraccoonis.studio

import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.ImageLoader
import coil3.SingletonImageLoader
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.artraccoonis.studio.data.BotRepository
import io.github.artraccoonis.studio.ui.AppRoot
import io.github.artraccoonis.studio.ui.BotViewModel
import io.github.artraccoonis.studio.ui.CurrentGen
import io.github.artraccoonis.studio.ui.MainViewModel
import io.github.artraccoonis.studio.ui.theme.ArtRaccoonTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Экран «Создать» с поддельным посредником бота: те же ответы, что отдаёт бот. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ru-w411dp-h891dp-xxhdpi")
class BotScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val server = MockWebServer()
    private val repoRoot = File("../..").canonicalFile
    private val thumbs = File(repoRoot, "img/thumb").listFiles()!!.sorted()

    private val me = """
        {"user":{"id":42,"name":"Аня"},"s":{"style":"waifu","size":"2:3"},"draft":"",
         "wallet":{"bonus":2,"paid":15,"dcount":2,"daily":5,"total":120,"left":3,
           "packs":[{"g":10,"full":20,"stars":18},{"g":50,"full":100,"stars":85},{"g":200,"full":400,"stars":300}],
           "subs":[{"key":"enotik","name":"🦝 Енотик","stars":250,"daily":20},{"key":"enotishe","name":"👑 Енотище","stars":600,"daily":60}]},
         "cost":"бесплатно сегодня · осталось 3 · потом 🎁 2 · 🍪 15",
         "styles":[{"key":"anime","name":"Аниме"},{"key":"waifu","name":"Мимими ✨"},{"key":"semi","name":"Полуреализм"},{"key":"paint","name":"Живопись"},{"key":"water","name":"Акварель"},{"key":"retro","name":"Ретро 90-е"},{"key":"chibi","name":"Скетч"},{"key":"newyear","name":"🎄 Новый год"},{"key":"none","name":"Без стиля"}],
         "sizes":[{"key":"2:3","w":832,"h":1216},{"key":"3:2","w":1216,"h":832},{"key":"1:1","w":1024,"h":1024},{"key":"9:16","w":768,"h":1344},{"key":"16:9","w":1344,"h":768}],
         "queued":[]}
    """.trimIndent()

    private fun start(token: String) {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val body = request.body.readUtf8()
                val op = Regex("\"op\":\"(\\w+)\"").find(body)?.groupValues?.get(1)
                val json = when {
                    request.path == "/app/api.json" -> """{"bot_api":"${server.url("/")}"}"""
                    op == "me" -> me
                    op == "arts" -> """{"arts":[${(0 until 6).joinToString(",") { """{"j":${100 + it},"at":1765000000000,"raw":"арт $it","wh":"832×1216"}""" }}]}"""
                    op == "img" -> {
                        val id = Regex("\"id\":(\\d+)").find(body)!!.groupValues[1].toInt()
                        val b = Base64.encodeToString(thumbs[(id * 7) % thumbs.size].readBytes(), Base64.NO_WRAP)
                        """{"n":1,"c":0,"data":"$b"}"""
                    }
                    op == "job" -> """{"id":7,"status":"queued","pos":3}"""
                    else -> """{"ok":true}"""
                }
                return MockResponse().setBody(json)
            }
        }
        server.start()
        val app = rule.activity.application as App
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(app).components { add(RepoImages(repoRoot)) }.coroutineContext(Dispatchers.Unconfined).build(),
        )
        runBlocking {
            app.prefs.setRelayUrl(server.url("/").toString())
            app.prefs.setBotToken(token)
            app.prefs.setBotName(if (token.isEmpty()) "" else "Аня")
        }
        val repo = BotRepository(app, app.http, app.prefs, server.url("/app/api.json").toString())
        ViewModelProvider.create(rule.activity.viewModelStore, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: kotlin.reflect.KClass<T>, extras: CreationExtras): T =
                (if (modelClass == BotViewModel::class) BotViewModel(app, repo) else MainViewModel(app)) as T
        })[BotViewModel::class]
        val main = MainViewModel(app)
        rule.setContent { ArtRaccoonTheme(0) { AppRoot(main) } }
        rule.onNodeWithText("Создать").performClick()
    }

    private fun settle() {
        repeat(12) { rule.mainClock.advanceTimeBy(500); rule.waitForIdle(); Thread.sleep(150) }
    }

    private fun bot() = ViewModelProvider(rule.activity)[BotViewModel::class.java]

    @After fun stop() = server.shutdown()

    @Test fun login() {
        start("")
        settle()
        rule.onRoot().captureRoboImage("../screenshots/7-create-login.png")
    }

    @Test fun ready() {
        start("tok")
        settle()
        rule.onRoot().captureRoboImage("../screenshots/8-create-ready.png")
    }

    @Test fun queued() {
        start("tok")
        settle()
        rule.runOnIdle {
            bot().prompt.value = "Девушка-кошка с бумажным фонариком на ночной неоновой улице"
            bot().current.value = CurrentGen(7, "Девушка-кошка с бумажным фонариком на ночной неоновой улице", pos = 3)
        }
        settle()
        rule.onRoot().captureRoboImage("../screenshots/9-create-queue.png")
    }

    @Test fun menu() {
        start("tok")
        settle()
        rule.onNodeWithContentDescription("Меню").performClick()
        settle()
        rule.onRoot().captureRoboImage("../screenshots/10-menu.png")
    }

    @Test fun wallet() {
        start("tok")
        settle()
        rule.onNodeWithTag("wallet-chip").performClick()
        settle()
        rule.onRoot().captureRoboImage("../screenshots/11-wallet.png")
    }
}
