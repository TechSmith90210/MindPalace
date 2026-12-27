package com.mindpalace.app.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import com.mohamedrejeb.richeditor.model.RichTextState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextColorsTest {
    /** As the text library really writes it, so that a change of its format is noticed. */
    private fun html(color: Color) = RichTextState().apply {
        setText("Two knocks")
        addSpanStyle(SpanStyle(color = color), TextRange(0, 3))
    }.toHtml()

    @Test
    fun `stored colours come back unchanged after the dark page`() {
        (TextColors.map { it.stored } + Color(0xB32C2C2C)).forEach { color ->
            val stored = html(color)
            val shown = htmlOnDark(stored)
            assertFalse(shown, shown == stored)
            assertEquals(
                stored.filterNot(Char::isWhitespace),
                htmlToStore(shown).filterNot(Char::isWhitespace)
            )
        }
    }

    @Test
    fun `text on the dark page is readable`() {
        val page = Color(0xFF2B2429).luminance()
        TextColors.forEach {
            val contrast = (it.onDark.luminance() + 0.05f) / (page + 0.05f)
            assertTrue("${it.name} $contrast", contrast >= 4.5f)
        }
    }

    @Test
    fun `other colours, backgrounds and words are left alone`() {
        val html = """<span style="background: rgba(44, 44, 44, 1.0); color: rgba(1, 2, 3, 1.0);">""" +
            "background-color: rgba(44, 44, 44, 1)</span>"
        assertEquals(html, htmlOnDark(html))
        assertEquals(html, htmlToStore(html))
    }
}
