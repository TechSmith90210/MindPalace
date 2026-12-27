package com.mindpalace.app.presentation.screens.blog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.core.timeOfDay
import com.mindpalace.app.core.parseStoredTime
import com.mindpalace.app.core.longDay
import com.mindpalace.app.presentation.components.PalaceSheet
import com.mindpalace.app.presentation.components.PalaceDialog
import com.mindpalace.app.R
import com.mindpalace.app.core.formatCustomDateTime
import com.mindpalace.app.presentation.components.AvatarImage
import com.mindpalace.app.presentation.components.BlockComponent
import com.mindpalace.app.presentation.components.EditingToolbar
import com.mindpalace.app.presentation.components.RichTextBlock
import com.mindpalace.app.presentation.editor.AutoSave
import com.mindpalace.app.presentation.editor.EditorFields
import com.mindpalace.app.presentation.editor.EditorState
import com.mindpalace.app.presentation.editor.EditorUnavailable
import com.mindpalace.app.presentation.editor.SaveStatusRow
import com.mohamedrejeb.richeditor.model.rememberRichTextState


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MindBlogEditorScreen(
    blogId: String,
    onNavigateBack: () -> Unit,
    viewModel: BlogEditorViewModel = hiltViewModel(),
    onClickAuthor: (String) -> Unit,
) {
    LaunchedEffect(blogId) { viewModel.load(blogId) }
    val editorState by viewModel.state.collectAsState()
    val deleteError by viewModel.deleteError.collectAsState()
    val ready = editorState as? EditorState.Ready
    if (ready == null) {
        EditorUnavailable(editorState, viewModel::retryLoad, viewModel::resolveConflict, onNavigateBack)
        return
    }
    val blog = ready.meta
    val saver = ready.saver
    val isEditor = saver != null
    val publishing by viewModel.publishing.collectAsState()
    val isDraft = isEditor && !blog.published && publishing != PublishState.Done
    var showPublishDialog by remember { mutableStateOf(false) }

    // UI state
    val fields = remember(ready) { EditorFields(ready.current) }
    var title by fields.title
    var description by fields.description
    val blocks = fields.blocks
    val blockStates = fields.blockStates
    val focusRequesters = remember { mutableStateMapOf<String, FocusRequester>() }
    var focusBlockId by remember { mutableStateOf<String?>(null) }

    if (saver != null) AutoSave(fields, saver)

    var showBottomSheet by remember { mutableStateOf(false) }

    var showDialog by remember { mutableStateOf(false) }

    fun onConfirmDelete() {
        showBottomSheet = false
        viewModel.delete(onNavigateBack)
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(
            scrollBehavior.nestedScrollConnection
        ), topBar = {
            CenterAlignedTopAppBar(
                title = {
                    TextButton(onClick = {
                        onClickAuthor(
                            blog.authorId
                        )
                    }) {
                        Row(
                            modifier = Modifier,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(20.dp)) {
                                AvatarImage(
                                    blog.user.avatarId
                                )
                            }
                            Text(
                                if (isEditor) "You" else blog.user.displayName,
                                style = MaterialTheme.typography.titleSmall
                            )

                        }
                    }

                }, actions = {
                    if (isDraft) {
                        TextButton(
                            onClick = { showPublishDialog = true },
                            enabled = title.isNotBlank() && publishing != PublishState.Working
                        ) {
                            Text("Publish", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (isEditor) {
                        IconButton(
                            onClick = {
                                showBottomSheet = true
                            }) {
                            Icon(
                                painter = painterResource(R.drawable.more_line),
                                contentDescription = ""
                            )
                        }
                    }

                }, navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            painter = painterResource(id = R.drawable.arrow_left_line),
                            contentDescription = "Back"
                        )
                    }
                }, colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                ), scrollBehavior = scrollBehavior
            )
        }, content = { padding ->
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {

                if (saver != null) {
                    item { SaveStatusRow(saver, deleteError, viewModel::useSavedVersion) }
                    item { PublishStatus(isDraft, publishing) }
                }

                item {
                    BasicTextField(
                        readOnly = !isEditor,
                        value = title,
                        onValueChange = {
                            title = it
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 14.dp),
                        textStyle = MaterialTheme.typography.headlineLarge.copy(
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            if (title.isEmpty()) {
                                Text(
                                    "Blog Title...",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                )
                            }
                            innerTextField()
                        })
                }

                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                    ) {
                        BasicTextField(
                            readOnly = !isEditor,
                            value = description,
                            onValueChange = {
                                description = it
                            },

                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { innerTextField ->
                                if (isEditor && description.isEmpty()) {
                                    Text(
                                        "Add a short description...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }
                                innerTextField()
                            })
                        if (!isDraft && blog.published) {
                            Text(
                                formatCustomDateTime(blog.publishDate).substringBefore(","),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }


                itemsIndexed(blocks, key = { _, block -> block.id }) { index, block ->
                    val state = blockStates.getOrPut(block.id) { rememberRichTextState() }
                    val focusRequester = focusRequesters.getOrPut(block.id) { FocusRequester() }

                    LaunchedEffect(focusBlockId) {
                        if (focusBlockId == block.id) focusRequester.requestFocus()
                    }

                    BlockComponent(isEditor = isEditor, richTextState = state, onNormalInsert = {
                        val newBlock = RichTextBlock()
                        blocks.add(index + 1, newBlock)
                        focusBlockId = newBlock.id
                    }, onDeleteBlock = {
                        if (blocks.size > 1) {
                            blocks.removeAt(index)
                            focusBlockId = blocks.getOrNull(index - 1)?.id
                        }
                    }, focusRequester = focusRequester, onFocused = { focusBlockId = block.id })
                }
                if (isEditor) {
                    item {
                        TextButton(
                            onClick = {
                                val newBlock = RichTextBlock()
                                blocks.add(newBlock)
                                focusBlockId = newBlock.id
                            }, modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.add_fill),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add New Block", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
            if (showBottomSheet) {
                PalaceSheet(onDismiss = { showBottomSheet = false }) {
                    parseStoredTime(blog.publishDate)?.let {
                        val label = if (isDraft) "Started" else "Published"
                        Heading(label, "${longDay(it)}, ${it.format(timeOfDay)}")
                    }
                    Action(R.drawable.delete_bin_6_line, "Delete blog", danger = true) {
                        showDialog = true
                    }
                }
            }
            if (showPublishDialog) {
                PalaceDialog(
                    title = "Publish this blog?",
                    text = "Everyone will be able to read it. Changes you make later are " +
                        "public as soon as they are saved.",
                    confirm = "Publish",
                    onConfirm = {
                        showPublishDialog = false
                        viewModel.publish()
                    },
                    dismiss = "Not yet",
                    onDismiss = { showPublishDialog = false }
                )
            }
            if (showDialog) {
                PalaceDialog(
                    title = "Delete this blog?",
                    text = "It is deleted for good. You can’t undo this.",
                    confirm = "Delete",
                    onConfirm = {
                        showDialog = false
                        onConfirmDelete()
                    },
                    dismiss = "Keep it",
                    onDismiss = { showDialog = false },
                    danger = true
                )
            }
        }, bottomBar = {
            val focusedState = focusBlockId?.let { blockStates[it] }
            EditingToolbar(focusedState ?: rememberRichTextState(), onDeleteBlock = {
                val index = blocks.indexOfFirst { it.id == focusBlockId }
                if (index >= 0 && blocks.size > 1) {
                    blocks.removeAt(index)
                    focusBlockId = blocks.getOrNull(index - 1)?.id
                }
            }, onMoveUp = {
                val index = blocks.indexOfFirst { it.id == focusBlockId }
                if (index > 0) {
                    val block = blocks.removeAt(index)
                    blocks.add(index - 1, block)
                    focusBlockId = block.id
                }
            }, onMoveDown = {
                val index = blocks.indexOfFirst { it.id == focusBlockId }
                if (index >= 0 && index < blocks.lastIndex) {
                    val block = blocks.removeAt(index)
                    blocks.add(index + 1, block)
                    focusBlockId = block.id
                }
            })
        })
}

@Composable
private fun PublishStatus(isDraft: Boolean, publishing: PublishState) {
    val failed = publishing as? PublishState.Failed
    val text = when {
        failed != null -> failed.message
        publishing == PublishState.Working -> "Publishing…"
        publishing == PublishState.Done -> "Published. Everyone can read this."
        isDraft -> "Draft. Only you can see this."
        else -> return
    }
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = if (failed != null) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
    )
}
