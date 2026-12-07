package io.github.artraccoonis.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.artraccoonis.studio.ui.ArtRaccoonLogo
import io.github.artraccoonis.studio.ui.LogoStyle
import io.github.artraccoonis.studio.ui.theme.ArtRaccoonTheme
import io.github.artraccoonis.studio.ui.theme.Bg
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ru-w411dp-h500dp-xxhdpi")
class LogoTest {
    @get:Rule val rule = createComposeRule()

    @Test fun variants() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ArtRaccoonTheme(0) {
                Column(Modifier.background(Bg).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        listOf(LogoStyle.FACE to "A · Мордочка", LogoStyle.MASK to "B · Маска", LogoStyle.RING to "C · Хвост").forEach { (s, n) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                ArtRaccoonLogo(Modifier.size(112.dp), s, animated = false)
                                Spacer(Modifier.height(8.dp))
                                Text(n, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        LogoStyle.entries.forEach { ArtRaccoonLogo(Modifier.size(40.dp), it, animated = false) }
                        LogoStyle.entries.forEach { ArtRaccoonLogo(Modifier.size(24.dp), it, animated = false) }
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(100)
        rule.onRoot().captureRoboImage("../screenshots/logo-variants.png")
    }
}
