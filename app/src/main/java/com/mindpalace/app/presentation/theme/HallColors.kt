package com.mindpalace.app.presentation.theme

import androidx.compose.ui.graphics.Color

/** The hall that leads into the palace, for people who are new. It is the same in both themes. */
object HallColors {
    /** One arch, from the far end of the hall until it has passed. */
    val arches = listOf(
        Color(0xFFA5909F), Color(0xFF836F7D), Color(0xFF65535F), Color(0xFF4B3E47), Color(0xFF342A31)
    )
    val light = Color(0xFFFBE9D3)

    /** What the light turns into on the way through the door, before Home. */
    val beyond = Color(0xFF6E5C67)
    val floorFar = Color(0xFF4A3D45)
    val floorNear = Color(0xFF3D3239)
}
