package me.anshulbari.inkandverse.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * The journal front page. This first slice only proves the destination
 * exists inside the navigation shell; greeting, New Writing, Continue
 * Writing, recent/favorites, collections, and quick capture build on
 * top of it within the same milestone.
 */
@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenWriting: (Long) -> Unit,
    onSeeAllRecent: () -> Unit,
    onOpenCollection: (Long) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.pageMargin, vertical = Spacing.lg),
    ) {
        Text("Ink & Verse", style = MaterialTheme.typography.headlineMedium)
    }
}
