package com.rachitratnammudaliar.kitchtally

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.mutableStateOf
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rachitratnammudaliar.kitchtally.ui.KitchtallyRoot
import com.rachitratnammudaliar.kitchtally.ui.KitchtallyTheme

class MainActivity : ComponentActivity() {
    /** Bumped when the widget asks for the shopping list while the app is already open. */
    private val openRequest = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val saved = com.rachitratnammudaliar.kitchtally.data.Prefs(applicationContext)
        com.rachitratnammudaliar.kitchtally.ui.ThemeChoice.name = saved.themeName
        com.rachitratnammudaliar.kitchtally.ui.ThemeChoice.mode = saved.themeMode
        // Debug builds accept extras to show sample data and open a screen, for screenshots.
        val demo = BuildConfig.DEBUG && intent.getBooleanExtra("kitchtally.demo", false)
        val start = if (BuildConfig.DEBUG) intent.getStringExtra("kitchtally.screen") ?: openTab(intent) else openTab(intent)
        setContent {
            KitchtallyTheme {
                KitchtallyRoot(startScreen = start, demo = demo, openRequest = openRequest.value, onOpened = { openRequest.value = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequest.value = openTab(intent)
    }

    /** The widget opens the shopping list, the mic or the quick log; anything else opens the pantry. */
    private fun openTab(intent: Intent?): String = when (val open = intent?.getStringExtra(EXTRA_OPEN)) {
        "shopping", "voice", "log" -> open
        else -> "pantry"
    }

    companion object {
        const val EXTRA_OPEN = "kitchtally.open"
    }
}
