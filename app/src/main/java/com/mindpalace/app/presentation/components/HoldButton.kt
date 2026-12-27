package com.mindpalace.app.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val HOLD_MILLIS = 1_200

/** The time to hold is the same when animations are turned off on the phone. */
private object FullTime : MotionDurationScale {
    override val scaleFactor = 1f
}

/**
 * Fills up while it is held and does [onHeld] once it is full. Letting go early does nothing. A
 * screen reader does it at once, because it cannot hold and has already read out what it does.
 */
@Composable
fun HoldButton(
    text: String, onHeld: () -> Unit, modifier: Modifier = Modifier, danger: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val fill = if (danger) colors.error else colors.secondary
    val held by rememberUpdatedState(onHeld)
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val filled = remember { Animatable(0f) }
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(fill.copy(alpha = 0.28f))
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    val filling = scope.launch {
                        withContext(FullTime) {
                            filled.animateTo(1f, tween(HOLD_MILLIS, easing = LinearEasing))
                        }
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        held()
                    }
                    tryAwaitRelease()
                    if (filled.value < 1f) {
                        filling.cancel()
                        scope.launch { filled.animateTo(0f, tween(200)) }
                    }
                })
            }
            .clearAndSetSemantics {
                contentDescription = text
                role = Role.Button
                onClick {
                    held()
                    true
                }
            }
    ) {
        Label(text, colors.onSurface)
        Label(
            text, if (danger) colors.onError else colors.onSecondary,
            Modifier
                .drawWithContent {
                    clipRect(right = size.width * filled.value) { this@drawWithContent.drawContent() }
                }
                .background(fill)
        )
    }
}

@Composable
private fun Label(text: String, color: Color, modifier: Modifier = Modifier) = Box(
    modifier
        .fillMaxWidth()
        .heightIn(min = 54.dp),
    contentAlignment = Alignment.Center
) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = color
    )
}
