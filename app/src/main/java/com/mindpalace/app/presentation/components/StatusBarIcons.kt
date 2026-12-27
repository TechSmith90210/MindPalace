package com.mindpalace.app.presentation.components

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat

/** Dark or light status bar icons while this is on screen, and [darkElsewhere] after it, if given. */
@Composable
fun StatusBarIcons(dark: Boolean, darkElsewhere: Boolean? = null) {
    val window = LocalActivity.current?.window ?: return
    val bars = remember(window) { WindowCompat.getInsetsController(window, window.decorView) }
    SideEffect { bars.isAppearanceLightStatusBars = dark }
    DisposableEffect(bars, darkElsewhere) {
        onDispose { darkElsewhere?.let { bars.isAppearanceLightStatusBars = it } }
    }
}
