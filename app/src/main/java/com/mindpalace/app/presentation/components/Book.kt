package com.mindpalace.app.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindpalace.app.core.shortDay
import com.mindpalace.app.domain.blog.Book
import com.mindpalace.app.presentation.screens.home.path
import com.mindpalace.app.presentation.theme.BookCovers
import com.mindpalace.app.presentation.theme.BookForeground
import com.mindpalace.app.presentation.theme.BookOnGround
import com.mindpalace.app.presentation.theme.BookWindow
import com.mindpalace.app.presentation.theme.OnGround
import com.mindpalace.app.presentation.theme.ground

/** Books side by side, [perShelf] at most. The last shelf can have room left. */
@Composable
fun Bookshelf(
    books: List<Book>, perShelf: Int, onOpen: (Book) -> Unit, modifier: Modifier = Modifier
) = Shelf(modifier) {
    repeat(perShelf) { place ->
        val book = books.getOrNull(place)
        if (book == null) Box(Modifier.weight(1f))
        else BookOnShelf(book, { onOpen(book) }, Modifier.weight(1f))
    }
}

/** The shapes of books that are on their way. */
@Composable
fun BookshelfPlaceholder(perShelf: Int, modifier: Modifier = Modifier) = Shelf(modifier) {
    repeat(perShelf) { place ->
        Column(
            Modifier
                .weight(1f)
                .height(if (place % 2 == 0) 226.dp else 212.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, bookShape)
                .padding(start = 24.dp, end = 14.dp, top = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PlaceholderBar(0.9f, 14.dp)
            PlaceholderBar(0.55f, 14.dp)
        }
    }
}

@Composable
private fun Shelf(
    modifier: Modifier, books: @Composable RowScope.() -> Unit
) {
    val ground = MaterialTheme.colorScheme.ground
    Column(modifier.padding(start = 20.dp, end = 20.dp, bottom = 22.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Bottom,
            content = books
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(
                    ground.shelf,
                    RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp)
                )
        )
    }
}

@Composable
private fun BookOnShelf(book: Book, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier
            .height(height(book.id))
            .clip(bookShape)
            .background(bookColor(book.id))
            .clickable(
                role = Role.Button,
                onClickLabel = if (book.isDraft) "Carry on writing" else "Read",
                onClick = onClick
            )
    ) {
        Picture(book.id, seen = 100f, Modifier.fillMaxSize())
        Column(Modifier.padding(start = 24.dp, end = 12.dp, top = 14.dp, bottom = 10.dp)) {
            Text(
                book.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                lineHeight = 20.sp,
                color = OnGround,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                book.writer?.let { AvatarImage(it.avatarId, 24.dp, OnGround.copy(alpha = 0.35f)) }
                Text(
                    when {
                        book.isDraft -> "Draft"
                        book.writer != null -> book.writer.displayName
                        else -> shortDay(book.publishDate)?.let { "You, $it" } ?: "You"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = OnGround,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** A small book without words, for the ground. Screen readers skip it: a button is next to it. */
@Composable
fun BookOnTheHill(id: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clearAndSetSemantics {}
            .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 12.dp))
            .background(BookOnGround)
            .clickable(onClick = onClick)
    ) {
        Picture(id, seen = 147f, Modifier.fillMaxSize(), spine = 6.dp)
    }
}

private val bookShape =
    RoundedCornerShape(topStart = 6.dp, topEnd = 15.dp, bottomEnd = 4.dp, bottomStart = 4.dp)

/** Books differ a little, as on any shelf. */
private fun height(id: String): Dp = (212 + 7 * (id.hashCode() / 31).mod(4)).dp

/** The cover of a book across the top of its page, with the page itself in front of it. */
@Composable
fun BookCover(id: String, modifier: Modifier = Modifier) {
    val page = MaterialTheme.colorScheme.background
    Box(modifier.clipToBounds().background(bookColor(id))) {
        Picture(id, seen = 96f, Modifier.fillMaxSize(), spine = null, unit = 1.9.dp)
        HillEdge(
            Color.Transparent, page,
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(64.dp)
        )
    }
}

fun bookColor(id: String): Color = BookCovers[(id.hashCode() / 7).mod(BookCovers.size)]

/**
 * A blog always has the same one. The part above [seen], in drawing units, is what shows. Where a
 * [unit] is too small to fill the width, the ground is stretched and what stands on it is not.
 */
@Composable
private fun Picture(
    id: String, seen: Float, modifier: Modifier, spine: Dp? = 9.dp, unit: Dp? = null
) {
    val picture = pictures[id.hashCode().mod(pictures.size)]
    Canvas(modifier) {
        val across = size.width / 120f
        val up = unit?.toPx() ?: across
        translate(top = size.height - seen * up) {
            picture.forEach { shape ->
                if (shape.wide) {
                    scale(across, up, Offset.Zero) { drawPath(shape.path, shape.color) }
                } else {
                    translate(left = shape.middle * (across - up)) {
                        scale(up, up, Offset.Zero) { drawPath(shape.path, shape.color) }
                    }
                }
            }
        }
        if (spine != null) {
            drawRect(light(0.2f), Offset(spine.toPx(), 0f), Size(1.5.dp.toPx(), size.height))
        }
    }
}

/** A part of a picture. A [wide] one goes from side to side. */
private class Shape(val path: Path, val color: Color, val wide: Boolean) {
    val middle = path.getBounds().center.x
}

private fun light(alpha: Float): Color = OnGround.copy(alpha = alpha)

private fun circle(x: Float, y: Float, radius: Float) =
    "M${x - radius} ${y}a$radius $radius 0 1 0 ${2 * radius} 0a$radius $radius 0 1 0 ${-2 * radius} 0Z"

private const val SNOW = "M30 22L40 32L30 36L20 30ZM82 34L91 41L82 44L73 41.5Z"

/** What MindPalace is made of, in 120 units across. */
private val pictures by lazy {
    listOf(
        // The moon over hills
        listOf(
            circle(88f, 24f, 13f) to light(0.62f),
            "M0 62C26 40 50 44 74 56S112 58 120 50V150H0Z" to light(0.2f),
            "M0 74C30 62 62 82 120 66V150H0Z" to BookForeground
        ),
        // The sun in the sea
        listOf(
            circle(60f, 46f, 17f) to light(0.5f),
            "M0 46q10 -6 20 0t20 0t20 0t20 0t20 0t20 0V150H0Z" to light(0.24f),
            "M0 62q10 -6 20 0t20 0t20 0t20 0t20 0t20 0V150H0Z" to BookForeground
        ),
        // The palace
        listOf(
            "M16 71V50H28V42H40a20 20 0 0 1 18 -20V12h4V22a20 20 0 0 1 18 20H92V50H104V71Z" to
                    light(0.32f),
            "M42 67V55a5 5 0 0 1 10 0v12ZM68 67V55a5 5 0 0 1 10 0v12Z" to BookWindow,
            "M0 74C40 66 80 74 120 68V150H0Z" to BookForeground
        ),
        // Mountains
        listOf(
            "M0 46L30 22L60 52L82 34L120 62V150H0Z" to light(0.22f),
            SNOW to light(0.55f),
            "M0 72C36 58 84 78 120 64V150H0Z" to BookForeground
        ),
        // A lit archway
        listOf(
            "M62 74V34a17 17 0 0 1 34 0V74Z" to light(0.3f),
            "M67.5 74V35a11.5 11.5 0 0 1 23 0V74Z" to BookWindow,
            "M0 74C40 70 80 74 120 71V150H0Z" to BookForeground
        ),
        // Clouds and stars
        listOf(
            "M14 38a10 10 0 0 1 10 -10a14 14 0 0 1 26 -3a11 11 0 0 1 11 13Z" to light(0.42f),
            "M66 56a8 8 0 0 1 9 -8a12 12 0 0 1 22 -1a9 9 0 0 1 9 9Z" to light(0.42f),
            circle(96f, 18f, 1.8f) + circle(78f, 28f, 1.4f) + circle(22f, 14f, 1.6f) to light(0.8f),
            "M0 72C30 80 70 60 120 74V150H0Z" to BookForeground
        )
    ).map { picture ->
        // The snow has to stay on its mountains.
        picture.map { (shape, color) ->
            Shape(path(shape), color, wide = shape.startsWith("M0 ") || shape == SNOW)
        }
    }
}
