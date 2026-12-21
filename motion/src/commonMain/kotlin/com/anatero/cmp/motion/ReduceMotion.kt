package com.anatero.cmp.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf

/**
 * Whether the person asked for less motion, and the only signal everything in this library reads for it: false unless
 * provided. Provide it once near the root from [systemReducesMotion], or from the app's own setting. What moves only to
 * look alive stands still under it: the shimmer's sweep, the border beam and the [ShapeLoader]'s comet. A
 * [ThemeReveal] changes the theme at once.
 */
public val LocalReduceMotion: ProvidableCompositionLocal<Boolean> = compositionLocalOf { false }

/**
 * The system's reduce-motion setting, kept up to date while it is on screen: Android's "Remove animations" (an animator
 * scale of 0), iOS's Reduce Motion, the browser's `prefers-reduced-motion`. Desktop has no signal yet, so it is false
 * there.
 */
@Composable
public expect fun systemReducesMotion(): Boolean
