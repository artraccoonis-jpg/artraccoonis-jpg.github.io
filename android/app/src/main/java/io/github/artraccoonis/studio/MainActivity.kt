package io.github.artraccoonis.studio

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import io.github.artraccoonis.studio.ui.AppRoot
import io.github.artraccoonis.studio.ui.MainViewModel
import io.github.artraccoonis.studio.ui.theme.ArtRaccoonTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)
        setContent {
            val accent by vm.accent.collectAsState()
            ArtRaccoonTheme(accent) { AppRoot(vm) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    /** Открытие конкретного арта из виджета или уведомления. */
    private fun handle(intent: Intent?) {
        intent?.getStringExtra(EXTRA_ART)?.let { vm.openById(it) }
    }

    companion object {
        const val EXTRA_ART = "art"
    }
}
