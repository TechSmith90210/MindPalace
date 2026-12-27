package com.mindpalace.app.presentation.screens.blog

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.R
import com.mindpalace.app.core.longDay
import com.mindpalace.app.core.parseStoredTime
import com.mindpalace.app.core.shortDay
import com.mindpalace.app.core.timeOfDay
import com.mindpalace.app.domain.editor.DocumentSaver
import com.mindpalace.app.domain.editor.SaveStatus
import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mindpalace.app.presentation.components.AvatarImage
import com.mindpalace.app.presentation.components.BarAction
import com.mindpalace.app.presentation.components.BarButton
import com.mindpalace.app.presentation.components.BookCover
import com.mindpalace.app.presentation.components.LocalMessages
import com.mindpalace.app.presentation.components.PalaceDialog
import com.mindpalace.app.presentation.components.PalaceSheet
import com.mindpalace.app.presentation.components.PlaceholderBar
import com.mindpalace.app.presentation.components.StatusBarIcons
import com.mindpalace.app.presentation.components.arriving
import com.mindpalace.app.presentation.components.loading
import com.mindpalace.app.presentation.components.rememberArrival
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
import com.mindpalace.app.presentation.theme.OnGround

/** A blog as an open book: its cover at the top, and the words on the page below. */
@Composable
fun MindBlogEditorScreen(
    blogId: String,
    onNavigateBack: () -> Unit,
    viewModel: BlogEditorViewModel = hiltViewModel(),
    onClickAuthor: (String) -> Unit,
) {
    LaunchedEffect(blogId) { viewModel.load(blogId) }
    val editorState by viewModel.state.collectAsState()
    val lightPage = MaterialTheme.colorScheme.background.luminance() > 0.5f
    when (val state = editorState) {
        is EditorState.Ready -> {
            val fields = remember(state, lightPage) {
                EditorFields(state.current, darkPage = !lightPage)
            }
            state.saver?.let { AutoSave(fields, it) }
            BlogPage(state.meta, state.saver, fields, viewModel, onNavigateBack, onClickAuthor)
        }

        EditorState.Loading -> BlogPlaceholder(blogId, onNavigateBack)

        else -> EditorUnavailable(
            state, viewModel::retryLoad, viewModel::resolveConflict, onNavigateBack
        )
    }
}

@Composable
private fun BlogPage(
    blog: MindBlogWithUser,
    saver: DocumentSaver?,
    fields: EditorFields,
    viewModel: BlogEditorViewModel,
    onNavigateBack: () -> Unit,
    onClickAuthor: (String) -> Unit
) {
    val mine = saver != null
    val publishing by viewModel.publishing.collectAsState()
    val deleteError by viewModel.deleteError.collectAsState()
    val isDraft = mine && !blog.published && publishing != PublishState.Done
    var title by fields.title
    var description by fields.description

    var askToPublish by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var askToDelete by remember { mutableStateOf(false) }

    val messages = LocalMessages.current
    var toldPublished by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(publishing) {
        val current = publishing
        if (current is PublishState.Failed) {
            messages.show(current.message, problem = true)
            viewModel.publishFailureShown()
        }
        if (current == PublishState.Done && !toldPublished) {
            toldPublished = true
            messages.show("Published. Everyone can read it now.")
        }
    }

    val colors = MaterialTheme.colorScheme
    val lightPage = colors.background.luminance() > 0.5f
    val focus = LocalFocusManager.current
    val titleFocus = remember { FocusRequester() }
    val list = rememberLazyListState()
    val arrival = rememberArrival(viewModel.hasOpened) { viewModel.hasOpened = true }

    WritingPage(
        fields = fields,
        canEdit = mine,
        placeholder = "Start writing",
        list = list,
        modifier = Modifier.background(colors.background),
        behind = { writing ->
            BookCover(
                blog.id,
                Modifier
                    .fillMaxWidth()
                    .height(topHeight() + COVER)
                    .graphicsLayer {
                        translationY = -(list.scrolled(COVER.toPx()) +
                                COVER.toPx() * (1f - writing.reading()))
                    }
            )
        },
        bar = { writing ->
            val cover = with(LocalDensity.current) { COVER.toPx() }
            // The bar takes the colour of the page as the cover goes away behind it.
            val collapsed = {
                val left = cover * writing.reading() - list.scrolled(cover)
                (1.6f - 2f * left / cover).coerceIn(0f, 1f)
            }
            val onCover by remember(writing.now) { derivedStateOf { collapsed() < 0.5f } }
            StatusBarIcons(dark = !onCover && lightPage, darkElsewhere = lightPage)
            val color by animateColorAsState(
                if (onCover) OnGround else colors.onBackground, tween(150), label = "bar"
            )
            Column(
                Modifier
                    .drawBehind { drawRect(colors.background, alpha = collapsed()) }
                    .padding(
                        top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                    )
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(BAR),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BarButton(R.drawable.arrow_left_line, "Back", color, onNavigateBack)
                    Spacer(Modifier.weight(1f))
                    if (saver != null) {
                        val status by saver.status.collectAsState()
                        SaveStatusLabel(status, Modifier.padding(end = 12.dp), color)
                    }
                    if (isDraft) {
                        val working = publishing == PublishState.Working
                        BarAction(
                            if (working) "Publishing…" else "Publish",
                            R.drawable.upload_cloud_line, color, Modifier
                        ) {
                            when {
                                working -> Unit
                                title.isBlank() -> {
                                    messages.show("Give your blog a title first")
                                    titleFocus.requestFocus()
                                }

                                else -> {
                                    focus.clearFocus()
                                    askToPublish = true
                                }
                            }
                        }
                    }
                    if (mine) {
                        BarButton(R.drawable.more_line, "Blog options", color) {
                            focus.clearFocus()
                            showMenu = true
                        }
                    }
                }
            }
            if (saver != null) {
                val status by saver.status.collectAsState()
                if (status is SaveStatus.Failed || status is SaveStatus.Conflict ||
                    deleteError != null
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(colors.background)
                            .padding(horizontal = 6.dp)
                    ) {
                        SaveStatusRow(saver, deleteError, viewModel::useSavedVersion)
                    }
                }
            }
        },
        header = { writing ->
            LaunchedEffect(fields) {
                if (saver?.isNew == true && title.isBlank() && fields.isEmpty()) {
                    titleFocus.requestFocus()
                }
            }
            Column {
                Spacer(Modifier.height(COVER * writing.reading()))
                TitleField(
                    title,
                    onChange = { title = it },
                    onNext = writing.toText,
                    placeholder = "What is it about?",
                    canEdit = mine,
                    modifier = Modifier
                        .arriving(0, arrival)
                        .padding(start = SIDE, end = SIDE, top = 8.dp)
                        .focusRequester(titleFocus)
                        .onFocusChanged { if (it.isFocused) writing.leaveText() }
                )
                if (mine || description.isNotBlank()) {
                    Description(
                        description,
                        onChange = { description = it },
                        canEdit = mine,
                        modifier = Modifier
                            .arriving(1, arrival)
                            .padding(start = SIDE, end = SIDE, top = 6.dp)
                            .onFocusChanged { if (it.isFocused) writing.leaveText() }
                    )
                }
                Writer(
                    blog, mine, isDraft,
                    onClick = { onClickAuthor(blog.authorId) },
                    modifier = Modifier.arriving(2, arrival)
                )
            }
        },
        footer = { writing ->
            Spacer(Modifier.height(if (writing.now) 32.dp else writing.navigationBar + 48.dp))
        }
    )

    if (showMenu) {
        PalaceSheet(onDismiss = { showMenu = false }) {
            parseStoredTime(blog.publishDate)?.let {
                Heading(
                    if (isDraft) "Started" else "Published",
                    "${longDay(it)}, ${it.format(timeOfDay)}"
                )
            }
            Action(R.drawable.delete_bin_6_line, "Delete blog", danger = true) {
                askToDelete = true
            }
        }
    }
    if (askToPublish) {
        PalaceDialog(
            title = "Publish this blog?",
            text = "Everyone will be able to read it. Changes you make later are public as soon " +
                "as they are saved.",
            confirm = "Publish",
            onConfirm = {
                askToPublish = false
                viewModel.publish()
            },
            dismiss = "Not yet",
            onDismiss = { askToPublish = false }
        )
    }
    if (askToDelete) {
        PalaceDialog(
            title = "Delete this blog?",
            text = "It is deleted for good. You can’t undo this.",
            confirm = "Hold to delete",
            onConfirm = {
                askToDelete = false
                viewModel.delete(onNavigateBack)
            },
            dismiss = "Keep it",
            onDismiss = { askToDelete = false },
            danger = true
        )
    }
}

/** How far the cover is scrolled away, up to its whole [height]. */
private fun LazyListState.scrolled(height: Float): Float =
    if (firstVisibleItemIndex > 0) height
    else firstVisibleItemScrollOffset.toFloat().coerceAtMost(height)

@Composable
private fun Description(
    text: String, onChange: (String) -> Unit, canEdit: Boolean, modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge
    BasicTextField(
        value = text,
        onValueChange = onChange,
        readOnly = !canEdit,
        modifier = modifier.fillMaxWidth(),
        textStyle = style.copy(color = colors.onSurfaceVariant),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        decorationBox = { field ->
            Box {
                if (text.isEmpty()) {
                    Text("A short description", style = style, color = colors.onSurfaceVariant)
                }
                field()
            }
        }
    )
}

/** Who wrote it and when. The name of someone else opens their profile. */
@Composable
private fun Writer(
    blog: MindBlogWithUser,
    mine: Boolean,
    isDraft: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .padding(start = SIDE - 8.dp, end = SIDE, top = 8.dp, bottom = 14.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = "Open profile", role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(start = 8.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AvatarImage(blog.user.avatarId, 34.dp)
        Column {
            Text(
                if (mine) "You" else blog.user.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onBackground
            )
            val date = if (isDraft) "Draft, only you can see it" else shortDay(blog.publishDate)
            if (date != null) {
                Text(
                    date,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

/** The cover is known before the words are. */
@Composable
private fun BlogPlaceholder(id: String, onNavigateBack: () -> Unit) {
    val lightPage = MaterialTheme.colorScheme.background.luminance() > 0.5f
    StatusBarIcons(dark = false, darkElsewhere = lightPage)
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BookCover(
            id,
            Modifier
                .fillMaxWidth()
                .height(topHeight() + COVER)
        )
        Row(
            Modifier
                .padding(top = topHeight() - BAR)
                .height(BAR),
            verticalAlignment = Alignment.CenterVertically
        ) { BarButton(R.drawable.arrow_left_line, "Back", OnGround, onNavigateBack) }
        Column(
            Modifier
                .padding(start = SIDE, end = SIDE, top = topHeight() + COVER + 14.dp)
                .loading("Loading the blog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PlaceholderBar(0.9f, 24.dp)
            PlaceholderBar(0.5f, 24.dp)
            PlaceholderBar(0.7f, 14.dp)
            Spacer(Modifier.height(28.dp))
            listOf(1f, 0.94f, 0.98f, 0.6f, 0f, 1f, 0.9f, 0.45f).forEach {
                PlaceholderBar(it, 14.dp)
            }
        }
    }
}

/** The status bar and the bar. */
@Composable
private fun topHeight() =
    WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + BAR

private val BAR = 60.dp

/** How much of the cover is below the bar. */
private val COVER = 150.dp
