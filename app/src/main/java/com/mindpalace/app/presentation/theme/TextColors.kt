package com.mindpalace.app.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/** A colour for words, as stored, and the shade of it that is readable on a dark page. */
class TextColor(val name: String, val stored: Color, val onDark: Color)

val TextColors = listOf(
    TextColor("Red", Color(0xFFB71C1C), Color(0xFFF28B82)),
    TextColor("Blue", Color(0xFF0D47A1), Color(0xFF8AB4F8)),
    TextColor("Green", Color(0xFF1B5E20), Color(0xFF8BC99A)),
    TextColor("Pink", Color(0xFF880E4F), Color(0xFFF29BC1)),
    TextColor("Orange", Color(0xFFFF8C00), Color(0xFFFFB366)),
    TextColor("Purple", Color(0xFF4B0082), Color(0xFFC0A3F0))
)

/** Quotes are stored in the text colour of the theme they were written in. */
private val QuoteColor = TextColor("Quote", Color(0xFF2C2C2C), Color(0xFFFCF7FF))

private val textColor =
    Regex("""(?<![-\w])(color:\s*rgba?\()\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)""")

/** Stored HTML with its text colours made readable on a dark page. */
fun htmlOnDark(html: String) = recolour(html, { it.stored }, { it.onDark })

/** The reverse of [htmlOnDark], so that the shades of the page are never stored. */
fun htmlToStore(html: String) = recolour(html, { it.onDark }, { it.stored })

private fun recolour(html: String, from: (TextColor) -> Color, to: (TextColor) -> Color) =
    textColor.replace(html) { match ->
        val rgb = match.groupValues.drop(2).map(String::toInt)
        val color = (TextColors + QuoteColor).find { from(it).rgb() == rgb }
        if (color == null) match.value
        else match.groupValues[1] + to(color).rgb().joinToString(", ")
    }

private fun Color.rgb(): List<Int> = toArgb().let {
    listOf(it shr 16 and 0xFF, it shr 8 and 0xFF, it and 0xFF)
}
