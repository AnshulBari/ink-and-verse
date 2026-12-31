package me.anshulbari.inkandverse.ui.adaptive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.anshulbari.inkandverse.ui.theme.Spacing

/**
 * One place that decides how the literary layout breathes at a given
 * window size, so screens stop hard-coding a single phone's geometry.
 *
 * The numbers are deliberately conservative: phones keep the look they
 * shipped with (a touch more usable width on the large tall phones the
 * app was first tested on), small phones and large font scales get
 * room back, and wide windows centre a readable column instead of
 * stretching lines edge to edge.
 */
data class AdaptiveLayout(
    val widthDp: Int,
    val heightDp: Int,
    val fontScale: Float,
) {
    /** Horizontal page margin for lists, headers, and the editor. */
    val pageMargin: Dp get() = AdaptiveLogic.pageMarginDp(widthDp).dp

    /** Reading keeps wider margins than the editor, per the spec. */
    val readingMargin: Dp get() = pageMargin + Spacing.sm

    /** Widest a general screen's content column may grow. */
    val contentMaxWidth: Dp get() = AdaptiveLogic.CONTENT_MAX_WIDTH_DP.dp

    /** Widest editor/reading text may grow before lines get tiring. */
    val textMaxWidth: Dp get() = AdaptiveLogic.TEXT_MAX_WIDTH_DP.dp

    /** Widest a bottom sheet's content may grow. */
    val sheetMaxWidth: Dp get() = AdaptiveLogic.SHEET_MAX_WIDTH_DP.dp

    /** Smallest library grid cell; small phones still get two columns. */
    val libraryGridMinCell: Dp
        get() = AdaptiveLogic.libraryGridMinCellDp(widthDp).dp

    /** Smallest theme-gallery cell; two columns even on small phones. */
    val themeGridMinCell: Dp
        get() = AdaptiveLogic.themeGridMinCellDp(widthDp).dp

    /** Calendar cells stay tappable without ballooning on wide screens. */
    val calendarMaxWidth: Dp get() = AdaptiveLogic.CALENDAR_MAX_WIDTH_DP.dp

    /**
     * Toolbars run out of room on narrow windows and at large font
     * scales; compact chrome moves secondary actions to overflow.
     */
    val compactChrome: Boolean
        get() = AdaptiveLogic.isCompactChrome(widthDp, fontScale)

    /** Landscape phones and split-screen: vertical room is precious. */
    val compactHeight: Boolean
        get() = AdaptiveLogic.isCompactHeight(heightDp)

    val isWide: Boolean get() = widthDp >= AdaptiveLogic.WIDE_WIDTH_DP
}

/** Pure size-class decisions, unit-tested without a device. */
object AdaptiveLogic {
    const val CONTENT_MAX_WIDTH_DP = 800
    const val TEXT_MAX_WIDTH_DP = 680
    const val SHEET_MAX_WIDTH_DP = 560
    const val CALENDAR_MAX_WIDTH_DP = 440
    const val WIDE_WIDTH_DP = 600

    fun pageMarginDp(widthDp: Int): Int = when {
        widthDp < 360 -> 16
        widthDp < 431 -> 20
        widthDp < WIDE_WIDTH_DP -> 24
        else -> 32
    }

    fun libraryGridMinCellDp(widthDp: Int): Int =
        if (widthDp < 360) 136 else 160

    fun themeGridMinCellDp(widthDp: Int): Int =
        if (widthDp < 360) 140 else 156

    fun isCompactChrome(widthDp: Int, fontScale: Float): Boolean =
        widthDp < 400 || (fontScale > 1.15f && widthDp < 480)

    fun isCompactHeight(heightDp: Int): Boolean = heightDp < 480

    fun layout(widthDp: Int, heightDp: Int, fontScale: Float) =
        AdaptiveLayout(widthDp, heightDp, fontScale)
}

val LocalAdaptiveLayout = staticCompositionLocalOf {
    AdaptiveLayout(widthDp = 400, heightDp = 800, fontScale = 1f)
}

/** The current window's adaptive layout, provided by the theme root. */
val adaptiveLayout: AdaptiveLayout
    @Composable get() = LocalAdaptiveLayout.current

@Composable
fun rememberAdaptiveLayout(): AdaptiveLayout {
    // Window size, not device size: split-screen and foldables
    // resize the window without changing the display.
    val containerSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    return with(density) {
        AdaptiveLogic.layout(
            widthDp = containerSize.width.toDp().value.toInt(),
            heightDp = containerSize.height.toDp().value.toInt(),
            fontScale = fontScale,
        )
    }
}

/**
 * Centres [content] in a column no wider than [maxWidth]. On phones
 * this is a no-op; on landscape, foldables, and tablets the page stops
 * stretching and sits in the middle of the window instead.
 */
@Composable
fun AdaptiveContent(
    modifier: Modifier = Modifier,
    maxWidth: Dp = adaptiveLayout.contentMaxWidth,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth(),
        ) {
            content()
        }
    }
}

/**
 * Standard bottom-sheet body: centred and width-capped on wide
 * windows, scrollable so landscape and large fonts never clip it,
 * and padded for the keyboard and gesture bar so fields and actions
 * stay reachable on HyperOS/MIUI and everywhere else.
 */
@Composable
fun AdaptiveSheetColumn(
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    val layout = adaptiveLayout
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = layout.sheetMaxWidth)
                .fillMaxWidth()
                .then(
                    if (scrollable) {
                        Modifier.verticalScroll(rememberScrollState())
                    } else {
                        Modifier
                    },
                )
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = layout.pageMargin)
                .padding(bottom = Spacing.xl),
            verticalArrangement = verticalArrangement,
        ) {
            content()
        }
    }
}
