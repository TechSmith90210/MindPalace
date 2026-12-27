package com.mindpalace.app.presentation.theme

import androidx.compose.ui.graphics.Color

// Books look the same in both themes. Text on them is [OnGround].

val BookCovers = listOf(
    Color(0xFF75636F), Color(0xFF655560), Color(0xFF7E6C78), Color(0xFF6C5A66)
)

/** The book on the ground, which has to stand out from it. */
val BookOnGround = Color(0xFF806E7A)

/** The near ground in the picture on a book, dark enough for the name of the writer. */
val BookForeground = Color(0x80231C21)
val BookWindow = Color(0xD9F6E3C5)

/** A window with light behind it, wherever the palace is drawn on a page. */
val LitWindow = Color(0xFFF6E3C5)
