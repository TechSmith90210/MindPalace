package com.mindpalace.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Short messages over the whole app. They stay when the screen under them changes. */
class Messages internal constructor(private val scope: CoroutineScope) {
    internal val host = SnackbarHostState()
    internal val spaces = mutableStateListOf<Space>()

    /** Shows [text] for a few seconds, instead of the message that is there now. */
    fun show(text: String, problem: Boolean = false) {
        scope.launch {
            host.currentSnackbarData?.dismiss()
            host.showSnackbar(Message(text, problem))
        }
    }

    /** Shows [text] with a button. True when it was pressed, false when the message is gone. */
    suspend fun offer(text: String, action: String): Boolean {
        host.currentSnackbarData?.dismiss()
        return host.showSnackbar(Message(text, actionLabel = action)) ==
            SnackbarResult.ActionPerformed
    }
}

internal class Space {
    val height = mutableStateOf(0.dp)
}

private class Message(
    override val message: String,
    val problem: Boolean = false,
    override val actionLabel: String? = null
) : SnackbarVisuals {
    override val duration = SnackbarDuration.Long.takeIf { problem || actionLabel != null }
        ?: SnackbarDuration.Short
    override val withDismissAction = false
}

val LocalMessages = staticCompositionLocalOf<Messages> { error("No MessageArea around this") }

/** Everything in [content] can use [LocalMessages]. */
@Composable
fun MessageArea(content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val messages = remember { Messages(scope) }
    CompositionLocalProvider(LocalMessages provides messages) {
        Box {
            content()
            val density = LocalDensity.current
            val bars = with(density) {
                maxOf(
                    WindowInsets.ime.getBottom(density), WindowInsets.navigationBars.getBottom(density)
                ).toDp()
            }
            SnackbarHost(
                messages.host,
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = max(bars, messages.spaces.lastOrNull()?.height?.value ?: 0.dp))
            ) { data ->
                MessageCard(
                    data.visuals.message,
                    problem = (data.visuals as? Message)?.problem == true,
                    action = data.visuals.actionLabel,
                    onAction = data::performAction
                )
            }
        }
    }
}

/** Keeps messages above what is at the bottom of this screen. [height] is from the screen edge. */
@Composable
fun MessageSpace(height: Dp) {
    val spaces = LocalMessages.current.spaces
    val space = remember { Space() }
    SideEffect { space.height.value = height }
    DisposableEffect(spaces) {
        spaces.add(space)
        onDispose { spaces.remove(space) }
    }
}

@Composable
private fun MessageCard(text: String, problem: Boolean, action: String?, onAction: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier
            .padding(12.dp)
            .widthIn(max = 520.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.inverseSurface,
        contentColor = colors.inverseOnSurface,
        shadowElevation = 6.dp
    ) {
        Row(
            Modifier
                .heightIn(min = 60.dp)
                .padding(start = if (problem) 12.dp else 8.dp, end = if (action == null) 8.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (problem) {
                Box(
                    Modifier
                        .size(36.dp)
                        .background(colors.errorContainer, CircleShape)
                        // The words say what is wrong.
                        .clearAndSetSemantics { },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onErrorContainer
                    )
                }
            }
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            )
            if (action != null) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onAction)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        action,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.inversePrimary
                    )
                }
            }
        }
    }
}
