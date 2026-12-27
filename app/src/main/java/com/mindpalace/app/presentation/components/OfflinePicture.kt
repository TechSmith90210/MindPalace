package com.mindpalace.app.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.mindpalace.app.presentation.screens.home.path
import com.mindpalace.app.presentation.theme.BookForeground
import com.mindpalace.app.presentation.theme.LitWindow
import com.mindpalace.app.presentation.theme.ground

/** What a part of a picture is made of. */
private enum class Part { Stone, Hill, Cloud, Dark, Light, Glow }

/**
 * Something from the page that is missing, in the dark but for one light that still glows. The
 * other lights come on when [lit].
 */
@Composable
fun OfflinePicture(missing: Missing, lit: Boolean) {
    val page = MaterialTheme.colorScheme.background
    val stone = MaterialTheme.colorScheme.ground.shelf
    val hill = lerp(stone, page, 0.62f)
    val cloud = lerp(stone, page, 0.8f)
    val dark = lerp(stone, BookForeground.copy(alpha = 1f), 0.7f)
    val light by animateColorAsState(if (lit) LitWindow else dark, tween(500), label = "light")

    val life = if (rememberAnimated()) rememberInfiniteTransition(label = "night") else null
    val glow = life?.animateFloat(
        0.45f, 0.95f, infiniteRepeatable(tween(1_800), RepeatMode.Reverse), label = "glow"
    )
    val drift = life?.animateFloat(
        -1f, 1f, infiniteRepeatable(tween(7_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    val picture = pictures.getValue(missing)
    Canvas(Modifier.size(width = 240.dp, height = 132.dp)) {
        val unit = size.width / 240f
        scale(unit, unit, Offset.Zero) {
            picture.forEach { (shape, part) ->
                when (part) {
                    Part.Stone -> drawPath(shape, stone)
                    Part.Hill -> drawPath(shape, hill)
                    Part.Cloud -> translate(left = 6f * (drift?.value ?: 0f)) {
                        drawPath(shape, cloud)
                    }
                    Part.Dark -> drawPath(shape, dark)
                    Part.Light -> drawPath(shape, light)
                    Part.Glow ->
                        drawPath(shape, lerp(dark, LitWindow, if (lit) 1f else glow?.value ?: 0.8f))
                }
            }
        }
    }
}

private const val LEFT_CLOUD = "M18 62a12 12 0 0 1 12 -12a17 17 0 0 1 32 -4a13 13 0 0 1 13 16Z"
private const val RIGHT_CLOUD = "M168 40a10 10 0 0 1 11 -10a15 15 0 0 1 28 -2a11 11 0 0 1 11 12Z"
private const val HILL = "M6 132C40 104 84 100 120 101S204 104 234 132Z"
private const val TABLE = "M34 118H206a4 4 0 0 1 0 8H34a4 4 0 0 1 0 -8Z"

/** 240 units across and 132 high, from back to front. */
private val pictures: Map<Missing, List<Pair<Path, Part>>> by lazy {
    mapOf(
        // The palace on its hill
        Missing.Home to listOf(
            LEFT_CLOUD to Part.Cloud,
            RIGHT_CLOUD to Part.Cloud,
            HILL to Part.Hill,
            "M72 118V70H88V58H94a26 26 0 0 1 24 -26V18h4V32a26 26 0 0 1 24 26H152V70H168V118Z" to
                Part.Stone,
            "M80 98V87a5 5 0 0 1 10 0V98ZM98 90V77a5 5 0 0 1 10 0V90Z" +
                "M132 90V77a5 5 0 0 1 10 0V90ZM150 98V87a5 5 0 0 1 10 0V98Z" to Part.Light,
            "M112 118V94a8 8 0 0 1 16 0V118Z" to Part.Glow,
            "M6 132C50 108 90 116 120 114S200 112 234 132Z" to Part.Hill
        ),
        // A magnifying glass with the moon and stars in it
        Missing.Search to listOf(
            LEFT_CLOUD to Part.Cloud,
            RIGHT_CLOUD to Part.Cloud,
            HILL to Part.Hill,
            "M131.8 87.2L140.2 78.8L170 108.6a6 6 0 0 1 -8.4 8.4Z" to Part.Stone,
            "M74 56a38 38 0 1 0 76 0a38 38 0 1 0 -76 0Z" to Part.Stone,
            "M83 56a29 29 0 1 0 58 0a29 29 0 1 0 -58 0Z" to Part.Dark,
            "M112 46a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z" to Part.Glow,
            "M96 44a2 2 0 1 0 4 0a2 2 0 1 0 -4 0ZM102 58a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0Z" +
                "M106 35a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0Z" to Part.Light,
            "M86.6 70C100 62 122 76 137.4 70A29 29 0 0 1 86.6 70Z" to Part.Hill
        ),
        // Three books with windows
        Missing.Blogs to listOf(
            "M62 118V56a5 5 0 0 1 5 -5H88a9 9 0 0 1 9 9V118Z" +
                "M102 118V37a5 5 0 0 1 5 -5H131a9 9 0 0 1 9 9V118Z" +
                "M145 118V64a5 5 0 0 1 5 -5H169a9 9 0 0 1 9 9V118Z" to Part.Stone,
            "M67 51h1.5V118H67ZM107 32h1.5V118H107ZM150 59h1.5V118H150Z" to Part.Hill,
            "M76 104V88a6 6 0 0 1 12 0V104ZM158 106V92a6 6 0 0 1 12 0V106Z" to Part.Light,
            "M116 104V76a8 8 0 0 1 16 0V104Z" to Part.Glow,
            TABLE to Part.Hill
        ),
        Missing.Profile to portrait,
        Missing.EditProfile to portrait,
        // Written pages by candlelight
        Missing.Fragments to pages,
        Missing.Page to pages
    ).mapValues { (_, parts) -> parts.map { (shape, part) -> path(shape) to part } }
}

/** A portrait in the dark, with a candle next to it. */
private val portrait = listOf(
    "M78 22a8 8 0 0 1 8 -8H138a8 8 0 0 1 8 8V118H78Z" to Part.Stone,
    "M86 26a4 4 0 0 1 4 -4H134a4 4 0 0 1 4 4V108H86Z" to Part.Light,
    "M98 56a14 14 0 1 0 28 0a14 14 0 1 0 -28 0ZM88 108C88 86 98 77 112 77S136 86 136 108Z" to
        Part.Stone,
    "M166 118V92H176V118Z" to Part.Stone,
    "M171 68C178 77 177 87 171 87S164 77 171 68Z" to Part.Glow,
    TABLE to Part.Hill
)

private val pages = listOf(
    "M68 38L120 24L142 104L90 118Z" to Part.Hill,
    "M86 30a6 6 0 0 1 6 -6H138a6 6 0 0 1 6 6V118H86Z" to Part.Stone,
    "M96 40H122V45H96ZM96 54H134V58H96ZM96 66H130V70H96ZM96 78H134V82H96ZM96 90H116V94H96Z" to
        Part.Light,
    "M166 118V92H176V118Z" to Part.Stone,
    "M171 68C178 77 177 87 171 87S164 77 171 68Z" to Part.Glow,
    TABLE to Part.Hill
)
