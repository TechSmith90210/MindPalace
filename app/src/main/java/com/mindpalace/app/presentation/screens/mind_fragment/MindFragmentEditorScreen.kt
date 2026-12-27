package com.mindpalace.app.presentation.screens.mind_fragment

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.R
import com.mindpalace.app.core.longDay
import com.mindpalace.app.core.parseStoredTime
import com.mindpalace.app.domain.editor.SaveStatus
import com.mindpalace.app.presentation.components.BlockComponent
import com.mindpalace.app.presentation.components.QUESTION
import com.mindpalace.app.presentation.components.RichTextBlock
import com.mindpalace.app.presentation.components.StatusBarIcons
import com.mindpalace.app.presentation.components.WritingTools
import com.mindpalace.app.presentation.components.behindStatusBar
import com.mindpalace.app.presentation.components.rememberSpeech
import com.mindpalace.app.presentation.editor.AutoSave
import com.mindpalace.app.presentation.editor.EditorFields
import com.mindpalace.app.presentation.editor.EditorState
import com.mindpalace.app.presentation.editor.EditorUnavailable
import com.mindpalace.app.presentation.editor.SaveStatusLabel
import com.mindpalace.app.presentation.editor.SaveStatusRow
import com.mindpalace.app.presentation.screens.home.RestingHills
import com.mindpalace.app.presentation.screens.home.nearHill
import com.mindpalace.app.presentation.theme.FragmentPageTheme
import com.mohamedrejeb.richeditor.model.RichTextState
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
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
                .behindStatusBar()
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
    val blocks = fields.blocks
    val blockStates = fields.blockStates
    val page = MaterialTheme.colorScheme.background

    val titleFocus = remember { FocusRequester() }
    val focusRequesters = remember { mutableStateMapOf<String, FocusRequester>() }
    // The paragraph being written. Null in the title and while reading.
    var focusBlockId by remember { mutableStateOf<String?>(null) }

    val density = LocalDensity.current
    val keyboard = WindowInsets.ime.getBottom(density)
    var focused by remember { mutableStateOf(false) }
    val writing = keyboard > 0 || (focused && hasHardwareKeyboard())
    val statusBar = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navigationBar = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val keyboardHeight =
        if (writing) max(with(density) { keyboard.toDp() }, navigationBar) else 0.dp
    val reading by animateFloatAsState(if (writing) 0f else 1f, tween(250), label = "reading")

    // Without the keyboard this is a page to read, so there is no cursor either.
    val focus = LocalFocusManager.current
    val keyboardOpen = keyboard > 0
    var wasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(keyboardOpen) {
        if (wasOpen && !keyboardOpen) {
            focus.clearFocus()
            focusBlockId = null
        }
        wasOpen = keyboardOpen
    }

    // A paragraph out of sight does not exist for the list, so it could not take the focus.
    val list = rememberLazyListState()
    LaunchedEffect(focusBlockId) {
        val index = blocks.indexOfFirst { it.id == focusBlockId }
        if (index < 0) return@LaunchedEffect
        // A new paragraph has its place in the list after the next frame.
        withFrameNanos { }
        val layout = list.layoutInfo
        val inSight = layout.visibleItemsInfo
        if (inSight.isEmpty() || inSight.any { it.key == focusBlockId }) return@LaunchedEffect
        val below = index + 1 >= inSight.last().index
        val fromBottom = with(density) { 72.dp.roundToPx() }
        list.animateScrollToItem(
            index + 1, if (below) fromBottom - layout.viewportSize.height else 0
        )
    }

    // Kept, because the page loses the focus while Android listens.
    var speakInto by rememberSaveable { mutableStateOf<String?>(null) }
    val listen = rememberSpeech { words ->
        val block = blocks.find { it.id == speakInto } ?: blocks.last()
        blockStates.getOrPut(block.id) { RichTextState() }.addSpoken(words)
    }

    fun removeBlock(index: Int) {
        if (index < 0 || blocks.size <= 1) return
        blocks.removeAt(index)
        focusBlockId = blocks[max(index - 1, 0)].id
    }

    fun moveBlock(by: Int) {
        val index = blocks.indexOfFirst { it.id == focusBlockId }
        if (index < 0 || index + by !in blocks.indices) return
        blocks.add(index + by, blocks.removeAt(index))
    }

    var showMenu by remember { mutableStateOf(false) }
    var askToDelete by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        // While writing, the hills stay above the keyboard, behind the words.
        if (reading < 1f) {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer { alpha = 1f - reading }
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
                        .height(keyboardHeight)
                        .background(nearHill(page))
                )
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = statusBar, bottom = keyboardHeight)
        ) {
            TopBar(status, onNavigateBack, onMenu = {
                focus.clearFocus()
                showMenu = true
            })
            problem()
            LazyColumn(
                state = list,
                verticalArrangement = LastAtBottom,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.hasFocus }
                    // A tap below the words goes on writing after them.
                    .pointerInput(fields) {
                        detectTapGestures { focusBlockId = blocks.last().id }
                    }
            ) {
                item(key = "title") {
                    LaunchedEffect(fields) {
                        if (startWriting && title.isBlank() && fields.isEmpty()) {
                            titleFocus.requestFocus()
                        }
                    }
                    Title(
                        title,
                        onChange = { title = it },
                        onNext = { focusBlockId = blocks.first().id },
                        modifier = Modifier
                            .focusRequester(titleFocus)
                            .onFocusChanged { if (it.isFocused) focusBlockId = null }
                    )
                }
                itemsIndexed(blocks, key = { _, block -> block.id }) { index, block ->
                    val blockState = blockStates.getOrPut(block.id) { rememberRichTextState() }
                    val focusRequester = focusRequesters.getOrPut(block.id) { FocusRequester() }
                    LaunchedEffect(focusBlockId) {
                        if (focusBlockId == block.id) focusRequester.requestFocus()
                    }
                    BlockComponent(
                        richTextState = blockState,
                        onNormalInsert = {
                            val newBlock = RichTextBlock()
                            blocks.add(blocks.indexOf(block) + 1, newBlock)
                            focusBlockId = newBlock.id
                        },
                        onDeleteBlock = { removeBlock(blocks.indexOf(block)) },
                        focusRequester = focusRequester,
                        onFocused = { focusBlockId = block.id },
                        placeholder = if (index == 0 && fields.isEmpty()) "Write a line or two" else "",
                        placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        contentPadding = PaddingValues(horizontal = SIDE, vertical = 6.dp)
                    )
                }
                item(key = "hills") {
                    if (writing) {
                        Spacer(Modifier.height(32.dp))
                    } else {
                        SignedHills(
                            written, navigationBar, Modifier.graphicsLayer { alpha = reading }
                        )
                    }
                }
            }
            AnimatedVisibility(writing, enter = fadeIn(), exit = fadeOut()) {
                WritingTools(
                    text = focusBlockId?.let { blockStates[it] },
                    onSpeak = {
                        speakInto = focusBlockId
                        listen()
                    },
                    onMoveUp = { moveBlock(-1) },
                    onMoveDown = { moveBlock(1) },
                    onDeleteParagraph = {
                        removeBlock(blocks.indexOfFirst { it.id == focusBlockId })
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }

    if (showMenu) {
        FragmentMenu(
            written,
            onDelete = {
                showMenu = false
                askToDelete = true
            },
            onDismiss = { showMenu = false }
        )
    }
    if (askToDelete) {
        AlertDialog(
            onDismissRequest = { askToDelete = false },
            title = {
                Text("Delete this fragment?", style = MaterialTheme.typography.headlineSmall)
            },
            text = { Text("It is deleted for good. You can’t undo this.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        askToDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { askToDelete = false }) { Text("Keep it") }
            }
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

@Composable
private fun Title(
    title: String, onChange: (String) -> Unit, onNext: () -> Unit, modifier: Modifier = Modifier
) {
    val style = MaterialTheme.typography.headlineLarge
    BasicTextField(
        value = title,
        onValueChange = onChange,
        modifier = modifier
            // A hardware keyboard would add a line to the title.
            .onPreviewKeyEvent {
                val enter = it.key == Key.Enter || it.key == Key.NumPadEnter
                if (enter && it.type == KeyEventType.KeyDown) onNext()
                enter
            }
            .fillMaxWidth()
            .padding(start = SIDE, end = SIDE, top = 8.dp, bottom = 8.dp),
        textStyle = style.copy(color = MaterialTheme.colorScheme.onBackground),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(onNext = { onNext() }),
        decorationBox = { field ->
            Box {
                if (title.isEmpty()) {
                    Text(
                        QUESTION, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                field()
            }
        }
    )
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

/** Only as high as what is in it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FragmentMenu(written: ZonedDateTime?, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        // The sheet has its own window, which follows the theme of the phone and not this page.
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.let {
                val bars = WindowCompat.getInsetsController(it, it.decorView)
                bars.isAppearanceLightStatusBars = false
                bars.isAppearanceLightNavigationBars = false
            }
        }
        if (written != null) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)) {
                Text(
                    "Written",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${longDay(written)}, ${written.format(timeOfDay)}",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) {
                    scope.launch { sheet.hide() }.invokeOnCompletion { onDelete() }
                }
                .heightIn(min = 60.dp)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                painterResource(R.drawable.delete_bin_6_line),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(22.dp)
            )
            Text(
                "Delete fragment",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

private fun EditorFields.isEmpty() =
    blocks.all { blockStates[it.id]?.annotatedString?.text.isNullOrBlank() }

/** Puts what was said where the cursor was, with a space before it. */
private fun RichTextState.addSpoken(words: String) {
    val before = annotatedString.text.take(selection.min).lastOrNull()
    addTextAfterSelection(if (before == null || before.isWhitespace()) words else " $words")
}

/** With one, Android shows no keyboard on the screen. */
@Composable
private fun hasHardwareKeyboard(): Boolean = LocalConfiguration.current.let {
    it.keyboard == Configuration.KEYBOARD_QWERTY &&
        it.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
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

private val timeOfDay = DateTimeFormatter.ofPattern("h:mm a")
private val SIDE = 20.dp
private val HILLS_HEIGHT = 226.dp
