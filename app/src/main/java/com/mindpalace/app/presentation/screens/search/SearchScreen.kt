package com.mindpalace.app.presentation.screens.search

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.R
import com.mindpalace.app.core.shortDay
import com.mindpalace.app.domain.home.Entry
import com.mindpalace.app.domain.search.SearchResults
import com.mindpalace.app.presentation.components.AvatarImage
import com.mindpalace.app.presentation.components.DaySpace
import com.mindpalace.app.presentation.components.EntryPlaceholders
import com.mindpalace.app.presentation.components.EntryRow
import com.mindpalace.app.presentation.components.ErrorState
import com.mindpalace.app.presentation.components.FadeIn
import com.mindpalace.app.presentation.components.HILL_HEIGHT
import com.mindpalace.app.presentation.components.HillEdge
import com.mindpalace.app.presentation.components.ListHeading
import com.mindpalace.app.presentation.components.ListRow
import com.mindpalace.app.presentation.components.LocalBottomBarSpace
import com.mindpalace.app.presentation.components.Missing
import com.mindpalace.app.presentation.components.StatusBarIcons
import com.mindpalace.app.presentation.components.arriving
import com.mindpalace.app.presentation.components.rememberArrival
import com.mindpalace.app.presentation.components.rememberSpeech
import com.mindpalace.app.presentation.theme.OnGround
import com.mindpalace.app.presentation.theme.OnLightSky
import com.mindpalace.app.presentation.theme.ground
import java.time.LocalDate
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val SEARCH_QUESTION = "What are you looking for?"

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
    onOpenNote: (String) -> Unit,
    onOpenBlog: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    val today = LocalDate.now()

    LaunchedEffect(Unit) { viewModel.load() }

    val arrival = rememberArrival(viewModel.hasOpened) { viewModel.hasOpened = true }
    val index = (state as? SearchState.Ready)?.index
    val results = remember(query, index) { index?.find(query) }

    val list = rememberLazyListState()
    val header = remember(list) { SearchHeader(list) }
    LaunchedEffect(header) { header.settle() }
    // Other results start at the top again.
    LaunchedEffect(results) { header.showFirstResult() }

    val page = MaterialTheme.colorScheme.background
    val plum = MaterialTheme.colorScheme.ground
    val lightPage = MaterialTheme.colorScheme.onBackground == OnLightSky
    StatusBarIcons(dark = !header.onGround && lightPage, darkElsewhere = lightPage)
    fun top() = lerp(plum.color, page, header.collapsed)

    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    Column(
        Modifier
            .fillMaxSize()
            .background(page)
    ) {
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(statusBar)
                .drawBehind { drawRect(top()) }
        )
        LazyColumn(
            Modifier.fillMaxSize(),
            state = list,
            contentPadding = PaddingValues(
                bottom = max(LocalBottomBarSpace.current, keyboard) + 16.dp
            )
        ) {
            item(key = "question") {
                Text(
                    SEARCH_QUESTION,
                    style = MaterialTheme.typography.displayLarge,
                    color = OnGround,
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind { drawRect(top()) }
                        .arriving(0, arrival)
                        // Two lines, as wide as they need to be.
                        .padding(start = 20.dp, end = 100.dp, top = 24.dp, bottom = 8.dp)
                        .semantics { heading() }
                )
            }
            stickyHeader(key = "box") {
                SearchBox(
                    query,
                    onChange = { query = it },
                    collapsed = { header.collapsed },
                    onGround = header.onGround,
                    modifier = Modifier
                        .drawBehind { drawRect(top()) }
                        .arriving(1, arrival)
                )
            }
            item(key = "hill") {
                HillEdge(
                    plum.hill, page,
                    Modifier
                        .fillMaxWidth()
                        .height(HILL_HEIGHT)
                        .drawWithContent {
                            drawRect(plum.color)
                            drawContent()
                            drawRect(page, alpha = header.collapsed)
                        }
                )
            }
            when {
                state == SearchState.Failed -> item(key = "failed") {
                    ErrorState(
                        missing = Missing.Search,
                        onRetry = viewModel::load,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                query.isBlank() -> {
                    item(key = "lately") {
                        ListHeading(
                            "Lately",
                            Modifier
                                .arriving(2, arrival)
                                .padding(top = 8.dp)
                        )
                    }
                    item(key = "latest") {
                        FadeIn(
                            index?.latest,
                            placeholders = {
                                EntryPlaceholders(rowModifier = { Modifier.arriving(3 + it, arrival) })
                            }
                        ) { latest ->
                            Column { Latest(latest, today, onOpenNote, arrival) }
                        }
                    }
                }

                results == null -> item(key = "loading") {
                    EntryPlaceholders(Modifier.padding(top = 8.dp))
                }

                results.isEmpty -> item(key = "nothing") { Nothing(query.trim()) }

                else -> results(results, query, today, onOpenNote, onOpenBlog)
            }
        }
    }
}

// Places in the list.
private const val BOX = 1
private const val HILL = 2

/** The question scrolls away, the box stays, and both take the colour of the page with the hill. */
@Stable
private class SearchHeader(private val list: LazyListState) {
    /** How much of the hill is still below the box, in pixels. Null once it is gone. */
    private val hillLeft: Int?
        get() {
            val shown = list.layoutInfo.visibleItemsInfo
            val hill = shown.find { it.index == HILL } ?: return null
            val box = shown.find { it.index == BOX } ?: return null
            return (hill.offset + hill.size - box.offset - box.size).coerceIn(0, hill.size)
        }

    /** 0 while all of the hill shows, and 1 when the page has reached the box. */
    val collapsed by derivedStateOf {
        val hill = list.layoutInfo.visibleItemsInfo.find { it.index == HILL }
        if (hill == null) if (list.firstVisibleItemIndex > HILL) 1f else 0f
        else 1f - (hillLeft ?: hill.size) / hill.size.toFloat()
    }
    val onGround by derivedStateOf { collapsed < 0.5f }

    private val halfway get() = collapsed > 0f && collapsed < 1f

    /** It does not stop halfway. */
    suspend fun settle() = coroutineScope {
        snapshotFlow { list.isScrollInProgress }.collect { moving ->
            // Apart, because a finger on the list ends it.
            if (!moving && halfway) launch {
                val left = hillLeft ?: return@launch
                val size = list.layoutInfo.visibleItemsInfo.first { it.index == HILL }.size
                // Too few results to scroll that far start at the top again.
                if (!onGround && !list.canScrollForward) list.animateScrollToItem(0)
                else list.animateScrollBy((if (onGround) left - size else left).toFloat())
            }
        }
    }

    suspend fun showFirstResult() {
        if (collapsed < 1f) return
        val box = list.layoutInfo.visibleItemsInfo.find { it.index == BOX } ?: return
        list.scrollToItem(HILL + 1, -box.size)
        if (halfway) list.scrollToItem(0)
    }
}

/** Stays at the top while the results scroll under it. */
@Composable
private fun SearchBox(
    query: String,
    onChange: (String) -> Unit,
    collapsed: () -> Float,
    onGround: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    val listen = rememberSpeech(SEARCH_QUESTION, onChange)
    val text by animateColorAsState(
        if (onGround) OnGround else colors.onSurface, tween(150), label = "text"
    )
    val field = colors.surfaceContainerHigh
    val fieldOnGround = OnGround.copy(alpha = 0.14f).compositeOver(colors.ground.color)
    Row(
        modifier
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    lerp(fieldOnGround, field, collapsed()),
                    cornerRadius = CornerRadius(16.dp.toPx())
                )
            }
            .heightIn(min = 54.dp)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(R.drawable.search_line),
            contentDescription = null,
            tint = text,
            modifier = Modifier.size(20.dp)
        )
        BasicTextField(
            value = query,
            onValueChange = onChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = text, fontWeight = FontWeight.SemiBold
            ),
            cursorBrush = SolidColor(text),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .semantics { contentDescription = "Search your fragments and blogs" },
            decorationBox = { field ->
                Box(
                    Modifier.heightIn(min = 54.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            "A word, a place, a name",
                            style = MaterialTheme.typography.bodyLarge,
                            color = text.copy(alpha = 0.8f),
                            maxLines = 1
                        )
                    }
                    field()
                }
            }
        )
        if (query.isEmpty()) {
            BoxButton(R.drawable.mic_line, "Speak what you are looking for", text, listen)
        } else {
            BoxButton(R.drawable.close_line, "Clear", text) { onChange("") }
        }
    }
}

@Composable
private fun BoxButton(icon: Int, description: String, color: Color, onClick: () -> Unit) {
    IconButton(onClick) {
        Icon(
            painterResource(icon),
            contentDescription = description,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun Latest(
    latest: List<Entry>, today: LocalDate, onOpen: (String) -> Unit, arrival: () -> Float
) {
    if (latest.isEmpty()) {
        Text(
            "Nothing here yet. What you write can be found here.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
    }
    latest.forEachIndexed { position, entry ->
        val newDay = startsDay(latest, position)
        if (newDay && position > 0) Spacer(Modifier.height(DaySpace))
        EntryRow(
            entry,
            showDay = newDay,
            today = today,
            onClick = { onOpen(entry.id) },
            modifier = Modifier.arriving(3 + position, arrival)
        )
    }
}

private fun startsDay(entries: List<Entry>, position: Int) =
    position == 0 || entries[position - 1].day != entries[position].day

@Composable
private fun Nothing(query: String) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
        Text(
            "Nothing about “$query”",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            "Try another word, or one from the title.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

private fun LazyListScope.results(
    results: SearchResults,
    query: String,
    today: LocalDate,
    onOpenNote: (String) -> Unit,
    onOpenBlog: (String) -> Unit
) {
    if (results.fragments.isNotEmpty()) {
        item(key = "fragments") {
            ListHeading(
                "Your fragments", Modifier.padding(top = 8.dp), "${results.fragments.size}"
            )
        }
        itemsIndexed(results.fragments, key = { _, it -> "fragment " + it.id }) { position, entry ->
            val newDay = startsDay(results.fragments, position)
            EntryRow(
                entry,
                showDay = newDay,
                today = today,
                onClick = { onOpenNote(entry.id) },
                modifier = Modifier
                    .animateItem(placementSpec = null, fadeOutSpec = null)
                    .padding(top = if (newDay && position > 0) DaySpace else 0.dp),
                query = query
            )
        }
    }
    if (results.blogs.isNotEmpty()) {
        item(key = "blogs") {
            ListHeading("Blogs", Modifier.padding(top = 16.dp), "${results.blogs.size}")
        }
        items(results.blogs, key = { "blog " + it.id }) { blog ->
            ListRow(
                title = blog.title,
                words = listOfNotNull(blog.user.displayName, shortDay(blog.publishDate, today))
                    .joinToString(", "),
                onClick = { onOpenBlog(blog.id) },
                modifier = Modifier.animateItem(placementSpec = null, fadeOutSpec = null),
                query = query
            ) {
                Box(Modifier.padding(top = 13.dp)) { AvatarImage(blog.user.avatarId, 42.dp) }
            }
        }
    }
}
