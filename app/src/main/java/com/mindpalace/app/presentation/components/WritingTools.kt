package com.mindpalace.app.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindpalace.app.R
import com.mindpalace.app.presentation.theme.TextColors
import com.mohamedrejeb.richeditor.model.RichTextState

private enum class Tools { Main, More, Colors }

/**
 * The tools above the keyboard: the common ones, and the rest behind the last button. [text] is the
 * paragraph being written, or null in the title, which has no formatting.
 */
@Composable
fun WritingTools(
    text: RichTextState?,
    onSpeak: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDeleteParagraph: () -> Unit,
    modifier: Modifier = Modifier
) {
    var shown by remember { mutableStateOf(Tools.Main) }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            // A lighter shade of whatever is behind it, which can be a hill.
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
            .height(52.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (shown != Tools.Main) {
            Tool(R.drawable.arrow_left_line, "Back to the main tools") {
                shown = if (shown == Tools.Colors) Tools.More else Tools.Main
            }
        }
        val style = text?.currentSpanStyle ?: SpanStyle()
        when (shown) {
            Tools.Main -> Row(
                Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val quote = style.isQuote
                Tool(R.drawable.heading, "Heading", text, on = style.isHeading) {
                    it.setWhole(HeadingStyle, on = !style.isHeading)
                }
                Tool(R.drawable.bold, "Bold", text, on = style.isBold && !style.isHeading) {
                    it.toggleSpanStyle(SpanStyle(fontWeight = FontWeight.Bold))
                }
                Tool(R.drawable.italic, "Italic", text, on = style.isItalic && !quote) {
                    it.toggleSpanStyle(SpanStyle(fontStyle = FontStyle.Italic))
                }
                Tool(R.drawable.list_unordered, "List", text, on = text?.isUnorderedList == true) {
                    it.toggleUnorderedList()
                }
                val quoteStyle = SpanStyle(
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = QUOTE_ALPHA)
                )
                Tool(R.drawable.quote_text, "Quote", text, on = quote) {
                    it.setWhole(if (quote) quoteStyle.copy(color = style.color) else quoteStyle, !quote)
                }
                Tool(R.drawable.mic_line, "Speak", onClick = onSpeak)
                Tool(R.drawable.more_line, "More tools") { shown = Tools.More }
            }

            Tools.More -> Row(
                Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
            ) {
                Tool(
                    R.drawable.underline, "Underline", text,
                    on = style.has(TextDecoration.Underline)
                ) { it.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.Underline)) }
                Tool(
                    R.drawable.strikethrough, "Strike through", text,
                    on = style.has(TextDecoration.LineThrough)
                ) { it.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) }
                Tool(R.drawable.font_color, "Text colour", text) { shown = Tools.Colors }
                Tool(
                    R.drawable.list_ordered_2, "Numbered list", text,
                    on = text?.isOrderedList == true
                ) { it.toggleOrderedList() }
                val code = style.fontFamily == FontFamily.Monospace
                Tool(R.drawable.code_s_slash_line, "Code", text, on = code) {
                    it.setWhole(CodeStyle, on = !code)
                }
                Tool(R.drawable.arrow_up_line, "Move paragraph up", text) { onMoveUp() }
                Tool(R.drawable.arrow_down_line, "Move paragraph down", text) { onMoveDown() }
                Tool(R.drawable.delete_bin_6_line, "Delete paragraph", text) {
                    onDeleteParagraph()
                }
            }

            Tools.Colors -> Row(
                Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val darkPage = MaterialTheme.colorScheme.background.luminance() < 0.5f
                TextColors.forEach { color ->
                    val shade = if (darkPage) color.onDark else color.stored
                    ColorTool(color.name, shade, on = style.color == shade, text) {
                        it.toggleSpanStyle(SpanStyle(color = shade))
                    }
                }
            }
        }
    }
}

/** Formats the paragraph, so it is off when there is no [text]. */
@Composable
private fun Tool(
    @DrawableRes icon: Int,
    name: String,
    text: RichTextState?,
    on: Boolean = false,
    onClick: (RichTextState) -> Unit
) = Tool(icon, name, on, enabled = text != null) { text?.let(onClick) }

@Composable
private fun Tool(
    @DrawableRes icon: Int,
    name: String,
    on: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            // Narrow enough for nine in a row on a phone.
            .size(width = 41.dp, height = 46.dp)
            .padding(3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) colors.secondary else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { selected = on }
            .alpha(if (enabled) 1f else 0.4f),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(icon),
            contentDescription = name,
            tint = if (on) colors.onSecondary else colors.onSurface,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun ColorTool(
    name: String, color: Color, on: Boolean, text: RichTextState?, onClick: (RichTextState) -> Unit
) {
    Box(
        Modifier
            .size(44.dp)
            .padding(3.dp)
            .clip(CircleShape)
            .background(if (on) MaterialTheme.colorScheme.outline else Color.Transparent)
            .clickable(enabled = text != null, role = Role.Button) { text?.let(onClick) }
            .semantics {
                contentDescription = name
                selected = on
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(22.dp)
                .background(color, CircleShape)
        )
    }
}

/** For the whole paragraph, whatever is selected in it, or for what is typed next in an empty one. */
private fun RichTextState.setWhole(style: SpanStyle, on: Boolean) {
    if (annotatedString.text.isEmpty()) {
        if (on) addSpanStyle(style) else removeSpanStyle(style)
        return
    }
    val all = TextRange(0, annotatedString.text.length)
    if (on) addSpanStyle(style, all) else removeSpanStyle(style, all)
}

private val HeadingStyle = SpanStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp)
private val CodeStyle = SpanStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 14.sp,
    background = Color.DarkGray,
    textDecoration = TextDecoration.None
)
private const val QUOTE_ALPHA = 0.7f

private val SpanStyle.isBold get() = fontWeight == FontWeight.Bold
private val SpanStyle.isItalic get() = fontStyle == FontStyle.Italic
private val SpanStyle.isHeading get() = isBold && fontSize == HeadingStyle.fontSize

/** Its see-through colour is what sets a quote apart from other italic text. */
private val SpanStyle.isQuote get() = isItalic && color.isSpecified && color.alpha in 0.5f..0.9f

private fun SpanStyle.has(line: TextDecoration) = textDecoration?.contains(line) == true
