package me.anshulbari.inkandverse.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import me.anshulbari.inkandverse.data.AppContainer
import me.anshulbari.inkandverse.ui.editor.EditorScreen
import me.anshulbari.inkandverse.ui.home.HomeScreen
import me.anshulbari.inkandverse.ui.library.LibraryScreen
import me.anshulbari.inkandverse.ui.reading.ReadingScreen
import me.anshulbari.inkandverse.ui.search.SearchScreen
import me.anshulbari.inkandverse.ui.theme.LiteraryTheme
import me.anshulbari.inkandverse.ui.theme.Spacing
import me.anshulbari.inkandverse.ui.theme.ThemeGallery
import me.anshulbari.inkandverse.ui.theme.ThemeLevel

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val destinations = listOf(
    TopLevelDestination(Routes.HOME, "Home", Icons.Filled.Home),
    TopLevelDestination(Routes.library(), "Library", Icons.AutoMirrored.Filled.List),
    TopLevelDestination(Routes.FRAGMENTS, "Fragments", Icons.Filled.Create),
    TopLevelDestination(Routes.ARCHIVE, "Archive", Icons.Filled.DateRange),
)

/**
 * The app shell: four top-level destinations in a bottom bar, pushed
 * screens (Editor, Search, Settings, theme gallery) without it. Each
 * tab keeps its own back stack and scroll state while switching.
 */
@Composable
fun InkVerseNavHost(
    container: AppContainer,
    appTheme: LiteraryTheme,
    onApplyAppTheme: (LiteraryTheme) -> Unit,
    onResetAppTheme: () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (Routes.isTopLevel(currentRoute)) {
                NavigationBar {
                    destinations.forEach { destination ->
                        val selected = currentRoute == destination.route ||
                            (destination.label == "Library" &&
                                currentRoute == Routes.LIBRARY)
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(destination.icon, contentDescription = destination.label)
                            },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    container = container,
                    onOpenWriting = { id -> navController.navigate(Routes.editor(id)) },
                    onSeeAllRecent = { navController.navigateToTab(Routes.library()) },
                    onOpenCollection = { id ->
                        navController.navigateToTab(Routes.library(id))
                    },
                    onSearch = { navController.navigate(Routes.SEARCH) },
                    onSettings = { navController.navigate(Routes.SETTINGS) },
                )
            }
            composable(
                route = Routes.LIBRARY,
                arguments = listOf(
                    navArgument(Routes.ARG_COLLECTION_ID) {
                        type = NavType.LongType
                        defaultValue = Routes.NO_COLLECTION
                    },
                    navArgument(Routes.ARG_TAG_ID) {
                        type = NavType.LongType
                        defaultValue = Routes.NO_TAG
                    },
                ),
            ) { entry ->
                val collectionId = entry.arguments
                    ?.getLong(Routes.ARG_COLLECTION_ID)
                    ?.takeIf { it != Routes.NO_COLLECTION }
                val tagId = entry.arguments
                    ?.getLong(Routes.ARG_TAG_ID)
                    ?.takeIf { it != Routes.NO_TAG }
                LibraryScreen(
                    container = container,
                    appTheme = appTheme,
                    initialCollectionId = collectionId,
                    initialTagId = tagId,
                    onOpenEditor = { id ->
                        navController.navigate(Routes.editor(id))
                    },
                    onOpenReading = { id ->
                        navController.navigate(Routes.reading(id))
                    },
                    onSearch = { navController.navigate(Routes.SEARCH) },
                )
            }
            composable(Routes.FRAGMENTS) {
                FragmentsPlaceholder(container = container)
            }
            composable(Routes.ARCHIVE) {
                ArchivePlaceholder(container = container)
            }
            composable(Routes.SEARCH) {
                SearchScreen(
                    container = container,
                    appTheme = appTheme,
                    onBack = { navController.popBackStack() },
                    onOpenEditor = { id ->
                        navController.navigate(Routes.editor(id))
                    },
                    onOpenReading = { id ->
                        navController.navigate(Routes.reading(id))
                    },
                    onOpenFragment = {
                        navController.navigateToTab(Routes.FRAGMENTS)
                    },
                    onOpenTag = { id ->
                        navController.navigateToTab(Routes.library(tagId = id))
                    },
                    onOpenCollection = { id ->
                        navController.navigateToTab(Routes.library(id))
                    },
                    onOpenFragments = {
                        navController.navigateToTab(Routes.FRAGMENTS)
                    },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsPlaceholder(
                    onBack = { navController.popBackStack() },
                    onAppearance = { navController.navigate(Routes.THEME_GALLERY) },
                )
            }
            composable(Routes.THEME_GALLERY) {
                Column(modifier = Modifier.fillMaxSize()) {
                    PushedTopBar(
                        title = "Appearance",
                        onBack = { navController.popBackStack() },
                    )
                    ThemeGallery(
                        level = ThemeLevel.APP,
                        selectedTheme = appTheme,
                        onApply = onApplyAppTheme,
                        onResetToDefault = onResetAppTheme,
                    )
                }
            }
            composable(
                route = Routes.EDITOR,
                arguments = listOf(
                    navArgument(Routes.ARG_WRITING_ID) { type = NavType.LongType },
                ),
            ) { entry ->
                val writingId = entry.arguments?.getLong(Routes.ARG_WRITING_ID) ?: 0L
                EditorScreen(
                    container = container,
                    writingId = writingId,
                    appTheme = appTheme,
                    onBack = { navController.popBackStack() },
                    onOpenReading = {
                        navController.navigate(Routes.reading(writingId))
                    },
                )
            }
            composable(
                route = Routes.READING,
                arguments = listOf(
                    navArgument(Routes.ARG_WRITING_ID) { type = NavType.LongType },
                ),
            ) { entry ->
                val writingId = entry.arguments?.getLong(Routes.ARG_WRITING_ID) ?: 0L
                ReadingScreen(
                    container = container,
                    writingId = writingId,
                    appTheme = appTheme,
                    onBack = { navController.popBackStack() },
                    onEdit = {
                        // Came from the editor: return to it, keeping
                        // its state. Otherwise open the editor fresh,
                        // replacing Reading so Back does not loop.
                        val previous = navController.previousBackStackEntry
                            ?.destination?.route
                        if (previous == Routes.EDITOR) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(Routes.editor(writingId)) {
                                popUpTo(Routes.READING) { inclusive = true }
                            }
                        }
                    },
                )
            }
        }
    }
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PushedTopBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
    )
}

@Composable
private fun PushedPlaceholder(title: String, message: String, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        PushedTopBar(title = title, onBack = onBack)
        PlaceholderBody(message = message)
    }
}

@Composable
private fun PlaceholderBody(message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.pageMargin, vertical = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Interim destinations. Each shows real local counts so the shell is
 * honest about what exists; the full screens land on their own
 * milestone days (Fragments Day 8, Archive Day 9, Settings Day 10).
 */
@Composable
private fun FragmentsPlaceholder(container: AppContainer) {
    val count by container.fragmentRepository.observeCount()
        .collectAsState(initial = 0)
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Fragments",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(
                horizontal = Spacing.pageMargin,
                vertical = Spacing.lg,
            ),
        )
        PlaceholderBody(
            message = if (count == 0) {
                "No fragments yet. Catch a line from Home before it goes."
            } else {
                "$count fragment${if (count == 1) "" else "s"} caught so far. " +
                    "The full Fragments screen — editing, tags, and turning " +
                    "a fragment into a piece — is on its way."
            },
        )
    }
}

@Composable
private fun ArchivePlaceholder(container: AppContainer) {
    val count by container.writingRepository.observeCount()
        .collectAsState(initial = 0)
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Archive",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(
                horizontal = Spacing.pageMargin,
                vertical = Spacing.lg,
            ),
        )
        PlaceholderBody(
            message = if (count == 0) {
                "The archive is empty for now. Everything you write will " +
                    "gather here by month and year."
            } else {
                "Timeline, calendar, and On This Day arrive with the " +
                    "archive milestone. Nothing you have written is lost " +
                    "in the meantime."
            },
        )
    }
}

@Composable
private fun SettingsPlaceholder(onBack: () -> Unit, onAppearance: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        PushedTopBar(title = "Settings", onBack = onBack)
        Column(
            modifier = Modifier.padding(horizontal = Spacing.pageMargin),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            TextButton(onClick = onAppearance) {
                Text("Appearance — app theme")
            }
            Text(
                text = "Everything in Ink & Verse stays on this device. " +
                    "The app has no internet permission, no accounts, " +
                    "no analytics, and no ads.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Editor, reading, privacy, and data settings arrive " +
                    "with the settings milestone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
