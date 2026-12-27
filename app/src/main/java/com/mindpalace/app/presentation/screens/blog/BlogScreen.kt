package com.mindpalace.app.presentation.screens.blog

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.R
import com.mindpalace.app.core.shortDay
import com.mindpalace.app.domain.blog.BlogShelf
import com.mindpalace.app.domain.blog.Book
import com.mindpalace.app.presentation.components.AvatarImage
import com.mindpalace.app.presentation.components.BarAction
import com.mindpalace.app.presentation.components.BookOnTheHill
import com.mindpalace.app.presentation.components.Bookshelf
import com.mindpalace.app.presentation.components.BookshelfPlaceholder
import com.mindpalace.app.presentation.components.ErrorState
import com.mindpalace.app.presentation.components.Missing
import com.mindpalace.app.presentation.components.FadeIn
import com.mindpalace.app.presentation.components.GroundPage
import com.mindpalace.app.presentation.components.HILL_HEIGHT
import com.mindpalace.app.presentation.components.LocalMessages
import com.mindpalace.app.presentation.components.PlaceholderBar
import com.mindpalace.app.presentation.components.arriving
import com.mindpalace.app.presentation.components.loading
import com.mindpalace.app.presentation.components.rememberArrival
import com.mindpalace.app.presentation.theme.OnGround
import com.mindpalace.app.presentation.theme.OnLightSky
import kotlinx.coroutines.launch

@Composable
fun BlogScreen(
    onOpenBlog: (String) -> Unit,
    onWrite: () -> Unit,
    viewModel: BlogViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var yours by rememberSaveable { mutableStateOf(false) }
    val messages = LocalMessages.current

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(Unit) {
        viewModel.refreshFailures.collect {
            messages.show("Could not refresh. Check your connection.", problem = true)
        }
    }

    val arrival = rememberArrival(viewModel.hasOpened) { viewModel.hasOpened = true }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    // The books fade in after a change between everyone and yours.
    val swap = remember { Animatable(1f) }

    val shelf = (state as? BlogState.Ready)?.let { if (yours) it.yours else it.everyone }
    val perShelf = (LocalConfiguration.current.screenWidthDp / 190).coerceAtLeast(2)

    GroundPage(
        scroll = scroll,
        bar = { color ->
            Bar(color, yours, onWrite) { chosen ->
                scope.launch {
                    if (chosen != yours) {
                        swap.snapTo(0f)
                        yours = chosen
                        scroll.scrollTo(0)
                        swap.animateTo(1f, tween(250))
                    } else {
                        scroll.animateScrollTo(0)
                    }
                }
            }
        },
        ground = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (state == BlogState.Failed) 90.dp else 238.dp)
                    .graphicsLayer { alpha = swap.value }
            ) {
                if (state != BlogState.Failed) {
                    FadeIn(shelf, placeholders = { FirstPlaceholder(arrival) }) {
                        val first = it.first
                        if (first == null) NoBlogs(yours, onWrite, arrival)
                        else First(first, yours, { onOpenBlog(first.id) }, arrival)
                    }
                }
            }
        }
    ) {
        if (state == BlogState.Failed) {
            ErrorState(
                missing = Missing.Blogs,
                onRetry = viewModel::load,
                modifier = Modifier.padding(top = 40.dp)
            )
            return@GroundPage
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.graphicsLayer { alpha = swap.value }) {
            FadeIn(
                shelf,
                placeholders = {
                    Column(Modifier.loading("Loading the blogs")) {
                        repeat(2) {
                            BookshelfPlaceholder(perShelf, Modifier.arriving(4 + it, arrival))
                        }
                    }
                }
            ) { Books(it, perShelf, onOpenBlog, arrival) }
        }
    }
}

@Composable
private fun Books(
    shelf: BlogShelf, perShelf: Int, onOpen: (String) -> Unit, arrival: () -> Float
) = Column {
    shelf.others.chunked(perShelf).forEachIndexed { row, books ->
        Bookshelf(books, perShelf, { onOpen(it.id) }, Modifier.arriving(4 + row, arrival))
    }
}

@Composable
private fun RowScope.Bar(
    color: Color, yours: Boolean, onWrite: () -> Unit, onChoose: (yours: Boolean) -> Unit
) {
    Row(
        Modifier
            .weight(1f)
            .padding(start = 12.dp)
            .selectableGroup()
    ) {
        Choice("Everyone", !yours, color) { onChoose(false) }
        Choice("Yours", yours, color) { onChoose(true) }
    }
    BarAction("Write", R.drawable.add_fill, color, onClick = onWrite)
}

@Composable
private fun Choice(text: String, chosen: Boolean, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .selectable(chosen, role = Role.Tab, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp)
            .drawBehind {
                if (!chosen) return@drawBehind
                val line = 3.dp.toPx()
                drawRoundRect(
                    color,
                    Offset(0f, size.height - 2 * line),
                    Size(size.width, line),
                    CornerRadius(line)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (chosen) color else color.copy(alpha = 0.75f)
        )
    }
}

/** The blog to begin with: its whole title, a button, and the book itself on the hill. */
@Composable
private fun First(book: Book, yours: Boolean, onOpen: () -> Unit, arrival: () -> Float) {
    Row(Modifier.padding(start = 20.dp, end = 28.dp, top = 8.dp)) {
        Column(
            Modifier
                .weight(1f)
                .padding(end = 18.dp, bottom = HILL_HEIGHT)
        ) {
            Text(
                when {
                    book.isDraft -> "Carry on writing"
                    yours -> "Your newest"
                    else -> "Newest"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = OnGround,
                modifier = Modifier.arriving(0, arrival)
            )
            Text(
                book.title,
                style = if (book.title.length > LONG_TITLE) MaterialTheme.typography.titleMedium
                else MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = OnGround,
                modifier = Modifier
                    .arriving(1, arrival)
                    .padding(top = 2.dp)
            )
            Row(
                Modifier
                    .arriving(2, arrival)
                    .padding(top = 8.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                book.writer?.let { AvatarImage(it.avatarId, 28.dp, OnGround.copy(alpha = 0.35f)) }
                Text(
                    if (book.isDraft) "Draft, only you can see it"
                    else listOfNotNull(
                        book.writer?.displayName ?: "You", shortDay(book.publishDate)
                    ).joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = OnGround
                )
            }
            GroundButton(
                if (book.isDraft) "Carry on" else "Read", onOpen, Modifier.arriving(3, arrival)
            )
        }
        BookOnTheHill(
            book.id,
            onOpen,
            Modifier
                .align(Alignment.Bottom)
                .arriving(3, arrival)
                .size(width = 90.dp, height = 172.dp)
        )
    }
}

/** From here on a title is set smaller, so that all of it fits. */
private const val LONG_TITLE = 45

@Composable
private fun GroundButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) = Button(
    onClick,
    modifier.heightIn(min = 48.dp),
    shape = CircleShape,
    colors = ButtonDefaults.buttonColors(containerColor = OnGround, contentColor = OnLightSky)
) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 6.dp)
    )
}

@Composable
private fun NoBlogs(yours: Boolean, onWrite: () -> Unit, arrival: () -> Float) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = HILL_HEIGHT)) {
        Text(
            if (yours) "You haven’t written a blog yet" else "No blogs yet",
            style = MaterialTheme.typography.headlineLarge,
            color = OnGround,
            modifier = Modifier.arriving(0, arrival)
        )
        Text(
            "Only you can see it until you publish it.",
            style = MaterialTheme.typography.bodyMedium,
            color = OnGround,
            modifier = Modifier
                .arriving(1, arrival)
                .padding(top = 4.dp, bottom = 14.dp)
        )
        GroundButton("Write a blog", onWrite, Modifier.arriving(2, arrival))
    }
}

@Composable
private fun FirstPlaceholder(arrival: () -> Float) {
    val color = OnGround.copy(alpha = 0.16f)
    Row(
        Modifier
            .loading("Loading the newest blog")
            .height(238.dp)
            .padding(start = 20.dp, end = 28.dp, top = 12.dp)
    ) {
        Column(
            Modifier
                .weight(1f)
                .padding(end = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PlaceholderBar(0.3f, 12.dp, Modifier.arriving(0, arrival), color)
            PlaceholderBar(0.95f, 24.dp, Modifier.arriving(1, arrival), color)
            PlaceholderBar(0.6f, 24.dp, Modifier.arriving(1, arrival), color)
            Box(
                Modifier
                    .arriving(3, arrival)
                    .padding(top = 8.dp)
                    .size(width = 92.dp, height = 48.dp)
                    .background(color, CircleShape)
            )
        }
        Box(
            Modifier
                .align(Alignment.Bottom)
                .arriving(3, arrival)
                .size(width = 90.dp, height = 172.dp)
                .background(color, RoundedCornerShape(topStart = 5.dp, topEnd = 12.dp))
        )
    }
}
