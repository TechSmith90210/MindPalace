package com.mindpalace.app.presentation.editor

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.mindpalace.app.presentation.components.BlockComponent
import com.mindpalace.app.presentation.components.MessageSpace
import com.mindpalace.app.presentation.components.RichTextBlock
import com.mindpalace.app.presentation.components.WritingTools
import com.mindpalace.app.presentation.components.rememberSpeech
import com.mohamedrejeb.richeditor.model.RichTextState
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import kotlin.math.max

/** What the parts around the words need to know about them. */
class Writing(
    /** The keyboard is open. Otherwise it is a page to read. */
    val now: Boolean,
    /** From 0 while writing to 1 while reading. */
    val reading: () -> Float,
    val keyboardHeight: Dp,
    val navigationBar: Dp,
    /** Goes on writing in the first paragraph. */
    val toText: () -> Unit,
    /** Something other than a paragraph is being written, which has no formatting. */
    val leaveText: () -> Unit
)

/**
 * The words of a document, with [WritingTools] while they are written. The [bar] stays above them,
 * and [behind] is behind everything. The [header] scrolls with the words and has the title. The
 * [footer] comes after them. Without [canEdit] it is only for reading.
 */
@Composable
fun WritingPage(
    fields: EditorFields,
    canEdit: Boolean,
    placeholder: String,
    bar: @Composable (Writing) -> Unit,
    header: @Composable (Writing) -> Unit,
    footer: @Composable (Writing) -> Unit,
    modifier: Modifier = Modifier,
    list: LazyListState = rememberLazyListState(),
    arrangement: Arrangement.Vertical = Arrangement.Top,
    behind: @Composable BoxScope.(Writing) -> Unit = {}
) {
    val blocks = fields.blocks
    val blockStates = fields.blockStates
    val focusRequesters = remember { mutableStateMapOf<String, FocusRequester>() }
    // The paragraph being written. Null in the title and while reading.
    var focusBlockId by remember { mutableStateOf<String?>(null) }

    val density = LocalDensity.current
    val keyboard = WindowInsets.ime.getBottom(density)
    var focused by remember { mutableStateOf(false) }
    val writing = canEdit && (keyboard > 0 || (focused && hasHardwareKeyboard()))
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

    // Messages stay above the tools.
    MessageSpace(if (writing) keyboardHeight + 68.dp else 0.dp)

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

    val state = Writing(
        now = writing,
        reading = { reading },
        keyboardHeight = keyboardHeight,
        navigationBar = navigationBar,
        toText = { focusBlockId = blocks.first().id },
        leaveText = { focusBlockId = null }
    )
    Box(modifier.fillMaxSize()) {
        behind(state)
        Column(
            Modifier
                .fillMaxSize()
                .padding(bottom = keyboardHeight)
        ) {
            bar(state)
            LazyColumn(
                state = list,
                verticalArrangement = arrangement,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.hasFocus }
                    // A tap below the words goes on writing after them.
                    .pointerInput(fields, canEdit) {
                        if (canEdit) detectTapGestures { focusBlockId = blocks.last().id }
                    }
            ) {
                item(key = "header") { header(state) }
                itemsIndexed(blocks, key = { _, block -> block.id }) { index, block ->
                    val blockState = blockStates.getOrPut(block.id) { rememberRichTextState() }
                    val focusRequester = focusRequesters.getOrPut(block.id) { FocusRequester() }
                    LaunchedEffect(focusBlockId) {
                        if (focusBlockId == block.id) focusRequester.requestFocus()
                    }
                    BlockComponent(
                        richTextState = blockState,
                        isEditor = canEdit,
                        onNormalInsert = {
                            val newBlock = RichTextBlock()
                            blocks.add(blocks.indexOf(block) + 1, newBlock)
                            focusBlockId = newBlock.id
                        },
                        onDeleteBlock = { removeBlock(blocks.indexOf(block)) },
                        focusRequester = focusRequester,
                        onFocused = { focusBlockId = block.id },
                        placeholder = if (index == 0 && fields.isEmpty()) placeholder else "",
                        placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium
                        ).let { if (blockState.hasHeading()) it.copy(lineHeight = 34.sp) else it },
                        contentPadding = PaddingValues(horizontal = SIDE, vertical = 6.dp)
                    )
                }
                item(key = "footer") { footer(state) }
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
}

/** Nothing is written below the title. */
fun EditorFields.isEmpty() =
    blocks.all { blockStates[it.id]?.annotatedString?.text.isNullOrBlank() }

/** Its lines are higher than those of other words. */
private fun RichTextState.hasHeading() =
    annotatedString.spanStyles.any { it.item.fontSize.isSp && it.item.fontSize.value > 20f }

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

/** From here on a title is set smaller, so that it does not fill the page. */
private const val LONG_TITLE = 60

/** The space at both sides of the words. */
val SIDE = 20.dp

/** The first line of a document. Enter goes on with the text. */
@Composable
fun TitleField(
    title: String,
    onChange: (String) -> Unit,
    onNext: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    canEdit: Boolean = true
) {
    val style = if (title.length > LONG_TITLE) MaterialTheme.typography.titleLarge.copy(
        fontWeight = FontWeight.Bold
    ) else MaterialTheme.typography.headlineLarge
    BasicTextField(
        value = title,
        onValueChange = onChange,
        readOnly = !canEdit,
        modifier = modifier
            // A hardware keyboard would add a line to the title.
            .onPreviewKeyEvent {
                val enter = it.key == Key.Enter || it.key == Key.NumPadEnter
                if (enter && it.type == KeyEventType.KeyDown) onNext()
                enter
            }
            .fillMaxWidth(),
        textStyle = style.copy(color = MaterialTheme.colorScheme.onBackground),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(onNext = { onNext() }),
        decorationBox = { field ->
            Box {
                if (title.isEmpty() && canEdit) {
                    Text(
                        placeholder, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                field()
            }
        }
    )
}
