package com.mindpalace.app.presentation.screens.blog

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.mohamedrejeb.richeditor.model.RichTextState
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

    var sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = false,
    )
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
                ModalBottomSheet(
                    modifier = Modifier
                        .fillMaxHeight()
                        .systemBarsPadding(),
                    containerColor = MaterialTheme.colorScheme.background,
                    onDismissRequest = {
                        showBottomSheet = false
                    },
                    sheetState = sheetState
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(9.dp), modifier = Modifier.fillMaxWidth().border(
                                0.5.dp,
                                MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(9.dp)
                            )

                        ) {
                            ListItem(
                                modifier = Modifier.clickable {
                                    showDialog = true

                                }, colors = ListItemDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ), headlineContent = {
                                    Text(
                                        "Delete Blog",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }, leadingContent = {
                                    Icon(
                                        painter = painterResource(id = R.drawable.delete_bin_6_line),
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                })
                        }

                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.fillMaxWidth().border(
                                0.5.dp,
                                MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(9.dp)
                            ),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Blog Info",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Created:",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatCustomDateTime(blog.publishDate),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

            }
            if (showPublishDialog) {
                AlertDialog(
                    onDismissRequest = { showPublishDialog = false },
                    title = { Text("Publish this blog?") },
                    text = {
                        Text(
                            "Everyone will be able to read it. Changes you make later are " +
                                "public as soon as they are saved."
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showPublishDialog = false
                            viewModel.publish()
                        }) { Text("Publish") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showPublishDialog = false }) { Text("Cancel") }
                    }
                )
            }
            if (showDialog) {
                BasicAlertDialog(onDismissRequest = { showDialog = false }, content = {
                    Surface(
                        modifier = Modifier
                            .wrapContentWidth()
                            .wrapContentHeight(),
                        shape = MaterialTheme.shapes.medium,
                        tonalElevation = AlertDialogDefaults.TonalElevation
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "Delete Blog?",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "Are you sure you want to delete this Blog? This action cannot be undone.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(24.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { showDialog = false }) {
                                    Text("Cancel")
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(
                                    onClick = {
                                        showDialog = false
                                        onConfirmDelete()
                                    }, colors = ButtonDefaults.textButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    )
                                ) {
                                    Text("Delete")
                                }
                            }
                        }
                    }
                })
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
