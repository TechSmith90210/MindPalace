package com.mindpalace.app.presentation.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp

/** False when animations are turned off on the phone. */
@Composable
fun rememberAnimated(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(
            context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
        ) != 0f
    }
}

/**
 * Goes from 0 to 1 when a page opens, for [arriving]. It is 1 from the start when the page
 * [hasOpened] before.
 */
@Composable
fun rememberArrival(hasOpened: Boolean, onOpened: () -> Unit = {}): () -> Float {
    val animated = rememberAnimated()
    val arrival = remember { Animatable(if (animated && !hasOpened) 0f else 1f) }
    LaunchedEffect(Unit) {
        onOpened()
        arrival.animateTo(1f, tween(ARRIVAL_MILLIS, easing = LinearEasing))
    }
    return remember { { arrival.value } }
}

/** Fades and rises into place as [arrival] goes from 0 to 1. Each [step] starts a little later. */
fun Modifier.arriving(step: Int, arrival: () -> Float) = graphicsLayer {
    val start = step.coerceAtMost(LAST_STEP) * 0.085f
    val shown = LinearOutSlowInEasing.transform(((arrival() - start) / 0.4f).coerceIn(0f, 1f))
    alpha = shown
    translationY = (1f - shown) * 20.dp.toPx()
}

/** Shows [placeholders] until there is a [value], which then fades in where they were. */
@Composable
fun <T : Any> FadeIn(
    value: T?, placeholders: @Composable () -> Unit, content: @Composable (T) -> Unit
) {
    val ready = value != null
    val fade = remember { Animatable(if (ready) 1f else 0f) }
    LaunchedEffect(ready) {
        if (ready) fade.animateTo(1f, tween(FADE_IN_MILLIS)) else fade.snapTo(0f)
    }
    val done by remember { derivedStateOf { fade.value == 1f } }
    Box {
        if (value == null || !done) {
            Box(Modifier.graphicsLayer { alpha = 1f - fade.value }) { placeholders() }
        }
        if (value != null) Box(Modifier.graphicsLayer { alpha = fade.value }) { content(value) }
    }
}

/** For shapes that stand in for what is loading. [description] is what a screen reader says. */
fun Modifier.loading(description: String): Modifier = composed {
    val pulse = if (rememberAnimated()) {
        rememberInfiniteTransition(label = "loading").animateFloat(
            initialValue = 1f,
            targetValue = 0.45f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "pulse"
        )
    } else null
    graphicsLayer { alpha = pulse?.value ?: 1f }
        .clearAndSetSemantics { contentDescription = description }
}

private const val ARRIVAL_MILLIS = 950
private const val FADE_IN_MILLIS = 200

/** The last one that has room on the screen. */
private const val LAST_STEP = 7
