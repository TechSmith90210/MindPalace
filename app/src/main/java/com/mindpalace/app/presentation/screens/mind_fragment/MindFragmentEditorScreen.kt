package com.mindpalace.app.presentation.screens.mind_fragment

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.R
import com.mindpalace.app.core.longDay
import com.mindpalace.app.core.parseStoredTime
import com.mindpalace.app.core.timeOfDay
import com.mindpalace.app.domain.editor.SaveStatus
import com.mindpalace.app.presentation.components.PalaceDialog
import com.mindpalace.app.presentation.components.PalaceSheet
import com.mindpalace.app.presentation.components.QUESTION
import com.mindpalace.app.presentation.components.StatusBarIcons
import com.mindpalace.app.presentation.editor.AutoSave
import com.mindpalace.app.presentation.editor.EditorFields
import com.mindpalace.app.presentation.editor.EditorState
import com.mindpalace.app.presentation.editor.EditorUnavailable
import com.mindpalace.app.presentation.editor.SIDE
import com.mindpalace.app.presentation.editor.SaveStatusLabel
import com.mindpalace.app.presentation.editor.SaveStatusRow
import com.mindpalace.app.presentation.editor.TitleField
import com.mindpalace.app.presentation.editor.WritingPage
import com.mindpalace.app.presentation.editor.isEmpty
import com.mindpalace.app.presentation.screens.home.RestingHills
import com.mindpalace.app.presentation.screens.home.nearHill
import com.mindpalace.app.presentation.theme.FragmentPageTheme
import java.time.ZonedDateTime
import kotlin.math.max

/** One dark page, with the hills and the date below the words. */
@Composable
fun MindFragmentEditorScreen(
    id: String,
    onNavigateBack: () -> Unit,
    viewModel: FragmentEditorViewModel = hiltViewModel(),
) {
    LaunchedEffect(id) { viewModel.load(id) }
    val editorState by viewModel.state.collectAsState()
    val ready = editorState as? EditorState.Ready
    StatusBarIcons(
        dark = false, darkElsewhere = !isSystemInDarkTheme(), darkNavigation = false
    )
    FragmentPageTheme {
        Surface(
            Modifier
                .fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val saver = ready?.saver
            if (ready == null || saver == null) {
                EditorUnavailable(
                    editorState, viewModel::retryLoad, viewModel::resolveConflict, onNavigateBack
                )
            } else {
                val fields = remember(ready) { EditorFields(ready.current, darkPage = true) }
                AutoSave(fields, saver)
                val status by saver.status.collectAsState()
                val deleteError by viewModel.deleteError.collectAsState()
                FragmentPage(
                    fields = fields,
                    written = remember(ready) { parseStoredTime(ready.meta.createdAt) },
                    // Someone who opens an empty fragment came to write.
                    startWriting = saver.isNew,
                    status = status,
                    problem = {
                        if (status is SaveStatus.Failed || status is SaveStatus.Conflict ||
                            deleteError != null
                        ) Box(Modifier.padding(horizontal = 6.dp)) {
                            SaveStatusRow(saver, deleteError, viewModel::useSavedVersion)
                        }
                    },
                    onDelete = { viewModel.delete(onNavigateBack) },
                    onNavigateBack = onNavigateBack
                )
            }
        }
    }
}

@Composable
private fun FragmentPage(
    fields: EditorFields,
    written: ZonedDateTime?,
    startWriting: Boolean,
    status: SaveStatus,
    problem: @Composable () -> Unit,
    onDelete: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var title by fields.title
    val page = MaterialTheme.colorScheme.background
    val titleFocus = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    var showMenu by remember { mutableStateOf(false) }
    var askToDelete by remember { mutableStateOf(false) }

    WritingPage(
        fields = fields,
        canEdit = true,
        placeholder = "Write a line or two",
        arrangement = LastAtBottom,
        behind = { writing ->
            // While writing, the hills stay above the keyboard, behind the words.
            if (writing.reading() < 1f) {
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer { alpha = 1f - writing.reading() }
                ) {
                    RestingHills(
                        page,
                        Modifier
                            .fillMaxWidth()
                            .height(HILLS_HEIGHT)
                    )
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(writing.keyboardHeight)
                            .background(nearHill(page))
                    )
                }
            }
        },
        bar = {
            Column(Modifier.padding(top = statusBar)) {
                TopBar(status, onNavigateBack, onMenu = {
                    focus.clearFocus()
                    showMenu = true
                })
                problem()
            }
        },
        header = { writing ->
            LaunchedEffect(fields) {
                if (startWriting && title.isBlank() && fields.isEmpty()) titleFocus.requestFocus()
            }
            TitleField(
                title,
                onChange = { title = it },
                onNext = writing.toText,
                placeholder = QUESTION,
                modifier = Modifier
                    .padding(horizontal = SIDE, vertical = 8.dp)
                    .focusRequester(titleFocus)
                    .onFocusChanged { if (it.isFocused) writing.leaveText() }
            )
        },
        footer = { writing ->
            if (writing.now) {
                Spacer(Modifier.height(32.dp))
            } else {
                SignedHills(
                    written, writing.navigationBar,
                    Modifier.graphicsLayer { alpha = writing.reading() }
                )
            }
        }
    )

    if (showMenu) {
        PalaceSheet(onDismiss = { showMenu = false }) {
            if (written != null) {
                Heading("Written", "${longDay(written)}, ${written.format(timeOfDay)}")
            }
            Action(R.drawable.delete_bin_6_line, "Delete fragment", danger = true) {
                askToDelete = true
            }
        }
    }
    if (askToDelete) {
        PalaceDialog(
            title = "Delete this fragment?",
            text = "It is deleted for good. You can’t undo this.",
            confirm = "Hold to delete",
            onConfirm = {
                askToDelete = false
                onDelete()
            },
            dismiss = "Keep it",
            onDismiss = { askToDelete = false },
            danger = true
        )
    }
}

@Composable
private fun TopBar(status: SaveStatus, onNavigateBack: () -> Unit, onMenu: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onNavigateBack) {
            Icon(painterResource(R.drawable.arrow_left_line), contentDescription = "Back")
        }
        Spacer(Modifier.weight(1f))
        SaveStatusLabel(status, Modifier.padding(end = 4.dp))
        IconButton(onClick = onMenu) {
            Icon(painterResource(R.drawable.more_line), contentDescription = "Fragment options")
        }
    }
}

/** The end of the page: the date it was written, on the near hill. */
@Composable
private fun SignedHills(written: ZonedDateTime?, navigationBar: Dp, modifier: Modifier = Modifier) {
    val page = MaterialTheme.colorScheme.background
    val bob = rememberInfiniteTransition(label = "balloon").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(3_400), RepeatMode.Reverse), label = "bob"
    )
    Column(modifier) {
        Box {
            RestingHills(
                page,
                Modifier
                    .fillMaxWidth()
                    .height(HILLS_HEIGHT),
                balloon = true,
                bob = { bob.value }
            )
            if (written != null) {
                Text(
                    longDay(written),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = SIDE, bottom = 10.dp)
                )
            }
        }
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(navigationBar)
                .background(nearHill(page))
        )
    }
}

/** The last item is at the bottom of a short page, and after the words of a long one. */
private object LastAtBottom : Arrangement.Vertical {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        var next = 0
        sizes.forEachIndexed { index, size ->
            outPositions[index] =
                if (index == sizes.lastIndex) max(next, totalSize - size) else next
            next += size
        }
    }
}

private val HILLS_HEIGHT = 226.dp
