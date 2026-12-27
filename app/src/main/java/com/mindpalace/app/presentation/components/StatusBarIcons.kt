package com.mindpalace.app.presentation.components

import android.view.Window
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.core.view.WindowCompat
import java.util.WeakHashMap

/**
 * Dark or light status bar icons while this is on screen, and [darkElsewhere] after it, if given.
 * [darkNavigation] does the same for the navigation bar. While one screen fades into another, the
 * newer one decides.
 */
@Composable
fun StatusBarIcons(
    dark: Boolean, darkElsewhere: Boolean? = null, darkNavigation: Boolean? = null
) {
    val window = LocalActivity.current?.window ?: return
    val bars = remember(window) { WindowCompat.getInsetsController(window, window.decorView) }
    val own = remember { BarIcons() }
    fun show(status: Boolean?, navigation: Boolean?) {
        status?.let { bars.isAppearanceLightStatusBars = it }
        navigation?.let { bars.isAppearanceLightNavigationBars = it }
    }
    DisposableEffect(window, darkElsewhere) {
        val onScreen = onScreen.getOrPut(window) { mutableListOf() }
        if (own !in onScreen) onScreen.add(own)
        onDispose {
            onScreen.remove(own)
            val next = onScreen.lastOrNull()
            show(
                next?.status ?: darkElsewhere,
                next?.navigation ?: darkElsewhere.takeIf { own.navigation != null }
            )
        }
    }
    SideEffect {
        own.status = dark
        own.navigation = darkNavigation
        if (onScreen[window]?.lastOrNull() === own) show(dark, darkNavigation)
    }
}

private class BarIcons {
    var status: Boolean? = null
    var navigation: Boolean? = null
}

/** The screens that set the icons, oldest first. */
private val onScreen = WeakHashMap<Window, MutableList<BarIcons>>()

/** Makes a screen reach behind the status bar, which the root screen leaves free. */
fun Modifier.behindStatusBar(): Modifier = composed {
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
    layout { measurable, constraints ->
        val height = constraints.maxHeight + statusBar
        val placeable = measurable.measure(
            constraints.copy(minHeight = height, maxHeight = height)
        )
        layout(placeable.width, constraints.maxHeight) { placeable.place(0, -statusBar) }
    }
}
