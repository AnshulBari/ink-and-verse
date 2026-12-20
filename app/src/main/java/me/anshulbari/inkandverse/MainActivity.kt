package me.anshulbari.inkandverse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import me.anshulbari.inkandverse.data.ThemePreferences
import me.anshulbari.inkandverse.ui.theme.InkVerseTheme
import me.anshulbari.inkandverse.ui.theme.LiteraryThemes

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val themePreferences = ThemePreferences(this)
        setContent {
            val appTheme by themePreferences.appTheme
                .collectAsState(initial = LiteraryThemes.default)
            InkVerseTheme(theme = appTheme) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    PlaceholderHome(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

/**
 * Temporary front page until the design system and Home milestone land.
 * It exists so the app module is runnable and verifiable from the first
 * foundation commit, not as a design statement.
 */
@Composable
private fun PlaceholderHome(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = "Ink & Verse", style = MaterialTheme.typography.headlineLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun PlaceholderHomePreview() {
    InkVerseTheme {
        PlaceholderHome()
    }
}
