package com.spiritualdisciplines

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spiritualdisciplines.ui.MainScreen
import com.spiritualdisciplines.ui.theme.MyApplicationTheme
import com.spiritualdisciplines.ui.theme.LocalBibleFontFamily
import com.spiritualdisciplines.ui.theme.bibleFontFamily
import com.spiritualdisciplines.viewmodel.MainViewModel
import com.spiritualdisciplines.viewmodel.MainViewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val sharedPrayerText = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        receiveSharedText(intent)

        setContent {
            val app = application as MainApplication
            val viewModel: MainViewModel = viewModel(
                factory = MainViewModelFactory(app.repository, app.appPreferences, app.updateManager)
            )

            LaunchedEffect(viewModel) {
                viewModel.checkForUpdates(manual = false)
            }

            val themeMode = viewModel.themeMode.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode.value) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }
            val accentColor = viewModel.accentColor.collectAsStateWithLifecycle()
            val bibleFont = viewModel.bibleFont.collectAsStateWithLifecycle()
            val pendingSharedPrayer = sharedPrayerText.collectAsStateWithLifecycle()

            MyApplicationTheme(darkTheme = darkTheme, accentColor = accentColor.value) {
                CompositionLocalProvider(LocalBibleFontFamily provides bibleFontFamily(bibleFont.value)) {
                    MainScreen(
                        viewModel = viewModel,
                        sharedPrayerText = pendingSharedPrayer.value,
                        onSharedPrayerHandled = ::clearSharedText
                    )
                }
            }
        }

    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receiveSharedText(intent)
    }

    private fun receiveSharedText(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type != "text/plain") return

        sharedPrayerText.value = intent
            .getCharSequenceExtra(Intent.EXTRA_TEXT)
            ?.toString()
            ?.trim()
            ?.takeIf(String::isNotEmpty)
    }

    private fun clearSharedText() {
        sharedPrayerText.value = null
        setIntent(Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN))
    }
}
