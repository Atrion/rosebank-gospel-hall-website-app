package ca.rosebankgospelhall.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

// Layouts follow the space the app has, not the type of device. That covers phones, tablets,
// foldables, turning the screen, and sharing the screen with another app.

/** The width the current screen has for its content. Set in AppRoot. */
internal val LocalContentWidth = compositionLocalOf { 400.dp }

/** Widest comfortable line of text for articles, settings and other single-column screens. */
internal val ReadingWidth = 720.dp

/** Widest the Home page grows on large tablets. */
internal val HomeWidth = 1080.dp

/** Tablet-sized windows get the menu down the side. Phones keep it along the bottom, even turned sideways. */
internal fun usesSideMenu(width: Dp, height: Dp) = width >= 600.dp && height >= 480.dp

/** How many post cards fit side by side. */
internal fun postColumns(width: Dp) = when {
    width < 560.dp -> 1
    width < 960.dp -> 2
    else -> 3
}

/** The space to leave on each side so content is centred and no wider than [max]. Zero on phones. */
@Composable
internal fun sideMargin(max: Dp): Dp = ((LocalContentWidth.current - max) / 2).coerceAtLeast(0.dp)
