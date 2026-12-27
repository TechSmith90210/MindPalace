package com.mindpalace.app.core

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString

/** Colours the background of the first place where [text] has the [query]. */
fun markQuery(text: String, query: String, color: Color): AnnotatedString {
    val wanted = query.trim()
    val start = if (wanted.isEmpty()) -1 else text.indexOf(wanted, ignoreCase = true)
    if (start == -1) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        addStyle(SpanStyle(background = color), start, start + wanted.length)
    }
}
