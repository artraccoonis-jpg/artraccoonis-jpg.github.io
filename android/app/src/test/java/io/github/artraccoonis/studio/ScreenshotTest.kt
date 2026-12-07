package io.github.artraccoonis.studio

import android.graphics.BitmapFactory
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.ImageResult
import coil3.request.SuccessResult
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.artraccoonis.studio.ui.AppRoot
import io.github.artraccoonis.studio.ui.MainViewModel
import io.github.artraccoonis.studio.ui.theme.ArtRaccoonTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Картинки берутся прямо из файлов сайта в репозитории, без сети. */
class RepoImages(private val root: File) : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val d = chain.request.data
        if (d is File && d.exists()) {
            return SuccessResult(BitmapFactory.decodeFile(d.path, BitmapFactory.Options().apply { inSampleSize = 2 }).asImage(), chain.request, DataSource.DISK)
        }
        val data = d.toString()
        val dir = if ("/img/full/" in data) "img/full" else "img/thumb"
        val f = File(root, dir + "/" + data.substringAfterLast('/'))
        if (!f.exists()) return ErrorResult(null, chain.request, IllegalStateException(data))
        val bmp = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 2 })
        return SuccessResult(bmp.asImage(), chain.request, DataSource.DISK)
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ru-w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var vm: MainViewModel

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<App>()
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(app)
                .components { add(RepoImages(File("../..").canonicalFile)) }
                .coroutineContext(Dispatchers.Unconfined)
                .build(),
        )
        vm = MainViewModel(app)
        rule.setContent { ArtRaccoonTheme(0) { AppRoot(vm) } }
        settle()
    }

    private fun settle() {
        repeat(6) { rule.mainClock.advanceTimeBy(500); rule.waitForIdle() }
    }

    private fun shot(name: String) {
        settle()
        rule.onRoot().captureRoboImage("../screenshots/$name.png")
    }

    @Test fun gallery() = shot("1-gallery")

    @Test fun viewer() {
        val arts = vm.arts.value
        rule.runOnIdle { vm.open(arts, arts[2]) }
        shot("2-viewer")
    }

    @Test fun create() {
        rule.onNodeWithText("Создать").performClick()
        shot("3-create")
    }

    @Test fun favorites() {
        rule.onNodeWithText("Избранное").performClick()
        shot("4-favorites-empty")
    }

    @Test fun studio() {
        rule.onNodeWithText("Студия").performClick()
        shot("5-studio")
    }

    @Test @Config(qualifiers = "ru-w1280dp-h800dp-land-xhdpi")
    fun tablet() = shot("6-tablet")
}
