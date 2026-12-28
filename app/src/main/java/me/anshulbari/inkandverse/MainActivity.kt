package me.anshulbari.inkandverse

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.ui.navigation.InkVerseNavHost
import me.anshulbari.inkandverse.ui.theme.InkVerseTheme
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes

// FragmentActivity, not ComponentActivity: BiometricPrompt requires it.
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = AppContainer(this)
        val themePreferences = container.themePreferences
        setContent {
            val appTheme by themePreferences.appTheme
                .collectAsState(initial = LiteraryThemes.default)
            InkVerseTheme(theme = appTheme) {
                InkVerseNavHost(
                    container = container,
                    appTheme = appTheme,
                    onApplyAppTheme = { theme ->
                        lifecycleScope.launch { themePreferences.setAppTheme(theme) }
                    },
                    onResetAppTheme = {
                        lifecycleScope.launch { themePreferences.resetAppTheme() }
                    },
                )
            }
        }
    }
}
