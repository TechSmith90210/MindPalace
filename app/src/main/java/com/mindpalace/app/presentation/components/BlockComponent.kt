package com.mindpalace.app.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.mohamedrejeb.richeditor.model.RichTextState
import com.mohamedrejeb.richeditor.ui.material3.RichTextEditor
import com.mohamedrejeb.richeditor.ui.material3.RichTextEditorDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockComponent(
    richTextState: RichTextState,
    onNormalInsert: () -> Unit,
    onDeleteBlock: () -> Unit,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    isEditor : Boolean = true,
    placeholder: String = "Start writing…",
    placeholderColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
    textStyle: TextStyle = MaterialTheme.typography.titleSmall,
    contentPadding: PaddingValues = PaddingValues(16.dp)
) {
    var lastText by remember { mutableStateOf("") }

    LaunchedEffect(richTextState.annotatedString) {
        val currentText = richTextState.annotatedString.toString()
        if (lastText.isNotEmpty() && currentText.isEmpty()) {
            onDeleteBlock()
        }
        lastText = currentText
    }

    // The text library does not keep the cursor in sight by itself.
    val sight = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    var focused by remember { mutableStateOf(false) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    LaunchedEffect(focused, layout, richTextState.selection) {
        val text = layout ?: return@LaunchedEffect
        if (!focused || !isEditor) return@LaunchedEffect
        val cursor = text.getCursorRect(
            richTextState.selection.end.coerceIn(0, text.layoutInput.text.length)
        )
        // The space around the text comes along, so that a new line is never cut off.
        val space = with(density) { contentPadding.calculateTopPadding().toPx() }
        sight.bringIntoView(Rect(0f, cursor.top, 1f, cursor.bottom + 3 * space))
    }

    Box {
        RichTextEditor(
            readOnly = !isEditor,
            state = richTextState,
            modifier = Modifier
                .fillMaxWidth()
                // Without this a line of text is never lower than 56dp.
                .heightIn(min = 1.dp)
                .bringIntoViewRequester(sight)
                .focusRequester(focusRequester)
                .onFocusChanged { focusState ->
                    focused = focusState.isFocused
                    if (focusState.isFocused) {
                        onFocused()
                    }
                }
                .focusRequester(focusRequester),
            keyboardActions = KeyboardActions(
                onNext = {
                    if (!richTextState.isOrderedList && !richTextState.isUnorderedList) {
                        // Handle the normal text insert here
                        onNormalInsert()
                    } else {
                        val currentText = richTextState.annotatedString.toString()
                        val newText = "$currentText\n"
                        richTextState.setText(newText)
                    }
                }
            ),
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Next
            ),
            placeholder = {
                Text(
                    text = placeholder,
                    style = textStyle,
                    color = placeholderColor
                )
            },
            textStyle = textStyle,
            contentPadding = contentPadding,
            onTextLayout = { layout = it },
            colors = RichTextEditorDefaults.richTextEditorColors(
                textColor = MaterialTheme.colorScheme.onSurface,
                cursorColor = MaterialTheme.colorScheme.primary,
                containerColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
            ),
        )
    }
}

