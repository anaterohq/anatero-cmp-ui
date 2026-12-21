package com.anatero.cmp.motion

import androidx.compose.runtime.Composable

/** Desktop: no setting read yet (macOS's `accessibilityDisplayShouldReduceMotion` can come later). */
@Composable
public actual fun systemReducesMotion(): Boolean = false
