package com.mindpalace.app.presentation.editor

import BlockJson
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.mindpalace.app.domain.editor.DocumentSaver
import com.mindpalace.app.domain.editor.DocumentSnapshot
import com.mindpalace.app.domain.editor.SaveStatus
import com.mindpalace.app.domain.editor.decodeContent
import com.mindpalace.app.domain.editor.encodeContent
import com.mindpalace.app.presentation.components.ErrorState
import com.mindpalace.app.presentation.components.Missing
import com.mindpalace.app.presentation.components.PalaceDialog
import com.mindpalace.app.presentation.components.RichTextBlock
import com.mindpalace.app.presentation.theme.htmlOnDark
import com.mindpalace.app.presentation.theme.htmlToStore
import com.mohamedrejeb.richeditor.model.RichTextState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop

/**
 * The on-screen text of one document. [document] must hold content that decodes. With [darkPage],
 * text colours are shown in lighter shades and stored as they were.
 */
class EditorFields(document: DocumentSnapshot, private val darkPage: Boolean = false) {
    val title = mutableStateOf(document.title)
    val description = mutableStateOf(document.description)
    val blocks = mutableStateListOf<RichTextBlock>()
    val blockStates = mutableStateMapOf<String, RichTextState>()

    init {
        decodeContent(document.content).getOrThrow().blocks.forEach {
            blocks.add(RichTextBlock(it.id))
            blockStates[it.id] = RichTextState().apply {
                setHtml(if (darkPage) htmlOnDark(it.text) else it.text)
            }
        }
        if (blocks.isEmpty()) blocks.add(RichTextBlock())
    }

    fun snapshot(): DocumentSnapshot {
        val content = encodeContent(title.value, blocks.map { block ->
            val state = blockStates[block.id]
            // Reading the text makes this recompute on formatting changes too.
            state?.annotatedString
            val html = state?.toHtml() ?: ""
            BlockJson(block.id, if (darkPage) htmlToStore(html) else html)
        })
        return DocumentSnapshot(title.value, description.value, content)
    }
}

/** Sends edits to the saver, and saves at once when the editor or the app is left. */
@Composable
fun AutoSave(fields: EditorFields, saver: DocumentSaver) {
    LaunchedEffect(fields, saver) {
        // The first value is what was loaded, so opening a document writes nothing.
        snapshotFlow { fields.snapshot() }.distinctUntilChanged().drop(1).collect(saver::edit)
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(saver, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) saver.requestFlush()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            saver.requestFlush()
        }
    }
}

@Composable
fun SaveStatusRow(saver: DocumentSaver, deleteError: String?, onUseSavedVersion: () -> Unit) {
    val status by saver.status.collectAsState()
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val failed = status is SaveStatus.Failed || status is SaveStatus.Conflict
            Text(
                text = when (status) {
                    SaveStatus.Empty -> "Nothing to save yet"
                    SaveStatus.Saved -> "Saved"
                    SaveStatus.Pending -> "Unsaved changes"
                    SaveStatus.Saving -> "Saving…"
                    is SaveStatus.Failed -> "Not saved. Changes are kept on this device."
                    is SaveStatus.Conflict ->
                        "Not saved. This was also changed somewhere else. Choosing one copy " +
                            "discards the other."
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (failed) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (status is SaveStatus.Failed) {
                TextButton(onClick = saver::requestFlush) { Text("Retry") }
            }
        }
        if (status is SaveStatus.Conflict) {
            Row {
                TextButton(onClick = saver::keepMine) { Text("Keep my changes") }
                TextButton(onClick = onUseSavedVersion) { Text("Use saved version") }
            }
        }
        if (deleteError != null) {
            Text(
                deleteError,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/** One quiet word for the top bar. Problems need [SaveStatusRow]. */
@Composable
fun SaveStatusLabel(
    status: SaveStatus,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Text(
        text = when (status) {
            SaveStatus.Saved -> "Saved"
            SaveStatus.Pending, SaveStatus.Saving -> "Saving…"
            else -> ""
        },
        style = MaterialTheme.typography.bodySmall,
        color = color,
        modifier = modifier
    )
}

/** Shown until a document is ready to edit. */
@Composable
fun EditorUnavailable(
    state: EditorState<*>,
    onRetry: () -> Unit,
    onResolveConflict: (keepDraft: Boolean) -> Unit,
    onNavigateBack: () -> Unit
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (state is EditorState.LoadFailed) {
            ErrorState(
                missing = Missing.Page,
                onRetry = onRetry,
                modifier = Modifier.systemBarsPadding(),
                reason = state.reason,
                note = "Anything not saved yet is kept on this phone.".takeIf { state.reason == null },
                onBack = onNavigateBack
            )
        } else Column(
            modifier = Modifier.systemBarsPadding().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator()
        }
    }
    if (state is EditorState.Conflict) {
        PalaceDialog(
            title = "Which copy do you want?",
            text = "This device has unsaved changes, and the saved document has changed since " +
                "they were made. Choosing one discards the other.",
            confirm = "Keep my changes",
            onConfirm = { onResolveConflict(true) },
            dismiss = "Use saved version",
            onDismiss = { onResolveConflict(false) },
            onLeave = onNavigateBack
        )
    }
}
