package com.anatero.cmp.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** Web: the browser's `prefers-reduced-motion`, as index.html's own loader reads it. */
@Composable
public actual fun systemReducesMotion(): Boolean {
    var reduced by remember { mutableStateOf(jsReducesMotion()) }
    DisposableEffect(Unit) {
        val listener = jsWatchReducedMotion { reduced = it }
        onDispose { jsStopWatchingReducedMotion(listener) }
    }
    return reduced
}

private fun jsReducesMotion(): Boolean = js("window.matchMedia('(prefers-reduced-motion: reduce)').matches")

private fun jsWatchReducedMotion(changed: (Boolean) -> Unit): JsAny = js(
    """{
    const listener = (e) => changed(e.matches);
    window.matchMedia('(prefers-reduced-motion: reduce)').addEventListener('change', listener);
    return listener;
    }"""
)

private fun jsStopWatchingReducedMotion(listener: JsAny): Unit =
    js("window.matchMedia('(prefers-reduced-motion: reduce)').removeEventListener('change', listener)")
