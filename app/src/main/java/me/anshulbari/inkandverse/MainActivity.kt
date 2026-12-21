package me.anshulbari.inkandverse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.ui.theme.InkVerseTheme
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes
import me.anshulbari.inkandverse.ui.theme.ThemeGallery
import me.anshulbari.inkandverse.ui.theme.ThemeLevel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = AppContainer(this)
        val themePreferences = container.themePreferences
        setContent {
            val appTheme by themePreferences.appTheme
                .collectAsState(initial = LiteraryThemes.default)
            InkVerseTheme(theme = appTheme) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // Temporary front page: the design-system milestone
                    // puts the app-theme gallery here so every theme can
                    // be previewed and applied on a real device. The
                    // navigation + Home milestone replaces this with the
                    // journal front page and moves the gallery behind
                    // Settings > Appearance.
                    ThemeGallery(
                        level = ThemeLevel.APP,
                        selectedTheme = appTheme,
                        onApply = { theme ->
                            lifecycleScope.launch { themePreferences.setAppTheme(theme) }
                        },
                        onResetToDefault = {
                            lifecycleScope.launch { themePreferences.resetAppTheme() }
                        },
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}
