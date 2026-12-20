package me.anshulbari.inkandverse.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Design tokens shared by every literary theme. Themes change colour and
 * typography bias; rhythm and shape stay constant so switching themes
 * re-skins the app without reflowing it.
 */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp

    /** Horizontal page margin for reading and editor surfaces. */
    val pageMargin = 24.dp

    /** Minimum touch target, per the accessibility spec. */
    val minTouchTarget = 48.dp
}

val InkVerseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object Motion {
    /** Theme colour cross-fade; never blocks typing or scrolling. */
    const val THEME_CROSSFADE_MS = 300
    const val SCREEN_TRANSITION_MS = 250
}
