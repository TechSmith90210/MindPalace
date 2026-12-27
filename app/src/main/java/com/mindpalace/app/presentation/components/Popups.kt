package com.mindpalace.app.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch

/**
 * A question in the middle of the screen. The first answer is a full button, red when it cannot be
 * undone ([danger]), and one to keep pressed with [hold]. [onLeave] is for a tap outside and Back.
 */
@Composable
fun PalaceDialog(
    title: String,
    text: String,
    confirm: String,
    onConfirm: () -> Unit,
    dismiss: String,
    onDismiss: () -> Unit,
    danger: Boolean = false,
    hold: Boolean = false,
    onLeave: () -> Unit = onDismiss
) {
    val colors = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onLeave) {
        Surface(
            Modifier.widthIn(max = 340.dp),
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurface
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .semantics { heading() }
                )
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp, bottom = 20.dp)
                )
                if (hold) HoldButton(confirm, onConfirm) else Button(
                    onClick = onConfirm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (danger) colors.error else colors.secondary,
                        contentColor = if (danger) colors.onError else colors.onSecondary
                    )
                ) { ButtonText(confirm) }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.onSurface)
                ) { ButtonText(dismiss) }
            }
        }
    }
}

@Composable
private fun ButtonText(text: String) = Text(
    text,
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.Bold,
    textAlign = TextAlign.Center
)

class PalaceSheetScope internal constructor(
    column: ColumnScope, private val close: (then: () -> Unit) -> Unit
) : ColumnScope by column {
    /** A fact about what the sheet is for, such as when it was written. */
    @Composable
    fun Heading(label: String, value: String) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }

    /** One thing to do. The sheet goes down first. */
    @Composable
    fun Action(
        @DrawableRes icon: Int, text: String, danger: Boolean = false, onClick: () -> Unit
    ) {
        val colors = MaterialTheme.colorScheme
        val color = if (danger) colors.error else colors.onSurface
        Surface(
            onClick = { close(onClick) },
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .fillMaxWidth()
                .semantics { role = Role.Button },
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceContainerHighest,
            contentColor = color
        ) {
            Row(
                Modifier
                    .heightIn(min = 58.dp)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(22.dp))
                Text(
                    text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** A sheet from the bottom, only as high as what is in it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PalaceSheet(onDismiss: () -> Unit, content: @Composable PalaceSheetScope.() -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.surfaceContainer,
        contentColor = colors.onSurface,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 18.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .background(colors.outline, CircleShape)
            )
        }
    ) {
        // The sheet has its own window, which follows the theme of the phone and not of the page.
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val dark = colors.background.luminance() > 0.5f
        SideEffect {
            window?.let {
                val bars = WindowCompat.getInsetsController(it, it.decorView)
                bars.isAppearanceLightStatusBars = dark
                bars.isAppearanceLightNavigationBars = dark
            }
        }
        PalaceSheetScope(this) { then ->
            scope.launch { state.hide() }.invokeOnCompletion {
                onDismiss()
                then()
            }
        }.content()
        Spacer(Modifier.height(12.dp))
    }
}
