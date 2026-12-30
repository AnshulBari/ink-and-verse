package me.anshulbari.inkandverse

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.data.AppLockPreferences
import me.anshulbari.inkandverse.ui.lock.AppLockGate
import me.anshulbari.inkandverse.ui.navigation.InkVerseNavHost
import me.anshulbari.inkandverse.ui.theme.InkVerseTheme
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes

// FragmentActivity, not ComponentActivity: BiometricPrompt requires it.
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = AppContainer(this)
        // The trash promise, kept: pieces and fragments trashed more
        // than 30 days ago are removed for good, once per launch, off
        // the main thread. Nothing here blocks the first frame.
        lifecycleScope.launch(Dispatchers.IO) {
            container.writingRepository.purgeExpiredTrash()
            container.fragmentRepository.purgeExpiredTrash()
        }
        val themePreferences = container.themePreferences
        val appPreferences = container.appPreferences
        setContent {
            val appTheme by themePreferences.appTheme
                .collectAsState(initial = LiteraryThemes.default)
            // Null until DataStore answers; the gate shows a blank
            // themed surface meanwhile rather than flashing content
            // before it knows whether the app lock is on.
            val reduceMotion by appPreferences.reduceMotion
                .collectAsState(initial = false)
            val appLock by appPreferences.appLock
                .collectAsState(initial = null as AppLockPreferences?)

            // While the lock is on, keep pages out of the recents
            // thumbnail and screenshots too.
            LaunchedEffect(appLock?.enabled) {
                if (appLock?.enabled == true) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            InkVerseTheme(theme = appTheme, reduceMotion = reduceMotion) {
                AppLockGate(
                    preferences = appLock,
                    isChangingConfigurations = { isChangingConfigurations },
                    onDisableLock = {
                        lifecycleScope.launch {
                            appPreferences.setAppLockEnabled(false)
                        }
                    },
                ) {
                    InkVerseNavHost(
                        container = container,
                        appTheme = appTheme,
                        onApplyAppTheme = { theme ->
                            lifecycleScope.launch {
                                themePreferences.setAppTheme(theme)
                            }
                        },
                        onResetAppTheme = {
                            lifecycleScope.launch {
                                themePreferences.resetAppTheme()
                            }
                        },
                    )
                }
            }
        }
    }
}
