package com.mindpalace.app.presentation.screens.home

import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.mindpalace.app.R
import com.mindpalace.app.domain.home.Entry
import com.mindpalace.app.domain.home.HomeContent
import com.mindpalace.app.presentation.components.DayDivider
import com.mindpalace.app.presentation.components.EntryPlaceholders
import com.mindpalace.app.presentation.components.EntryRow
import com.mindpalace.app.presentation.components.ErrorState
import com.mindpalace.app.presentation.components.LocalBottomBarSpace
import com.mindpalace.app.presentation.components.StatusBarIcons
import com.mindpalace.app.presentation.theme.OnGround
import com.mindpalace.app.presentation.theme.OnLightSky
import com.mindpalace.app.presentation.theme.ThemeSky
import com.mindpalace.app.presentation.theme.lerp
import com.mindpalace.app.presentation.theme.skyAt
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private const val THEME_COLOUR_MILLIS = 1_000L
private const val FADE_MILLIS = 300
private val MAX_SKY_HEIGHT = 340.dp

@Composable
fun HomeScreen(
    userId: String,
    onFragmentClick: (String) -> Unit,
    onCreateFragmentClick: () -> Unit,
    onAllFragmentsClick: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            delay(30_000)
            value = LocalDateTime.now()
        }
    }
    val today = now.toLocalDate()

    // Also after midnight and on return to the app, so that Home shows the right day.
    LifecycleResumeEffect(userId, today) {
        viewModel.load(userId)
        onPauseOrDispose { }
    }

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.refreshFailures.collect {
            Toast.makeText(
                context, "Could not refresh. Check your connection.", Toast.LENGTH_LONG
            ).show()
        }
    }

    // The view holds the theme colours for a moment, then takes those of the time of day.
    val animated = remember {
        Settings.Global.getFloat(
            context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
        ) != 0f
    }
    val fade = remember { Animatable(if (viewModel.hasOpened) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (viewModel.hasOpened) return@LaunchedEffect
        if (animated) {
            delay(THEME_COLOUR_MILLIS)
            fade.animateTo(1f, tween(FADE_MILLIS, easing = FastOutSlowInEasing))
        } else {
            fade.snapTo(1f)
        }
        viewModel.hasOpened = true
    }
    val sky = remember(now) { skyAt(now.hour + now.minute / 60f) }
    val colors = lerp(ThemeSky, sky.colors, fade.value)

    val scroll = rememberScrollState()
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
    var skyBottom by remember { mutableIntStateOf(Int.MAX_VALUE) }
    var groundBottom by remember { mutableIntStateOf(Int.MAX_VALUE) }
    val onSky by remember(statusBar) { derivedStateOf { scroll.value + statusBar / 2 < skyBottom } }
    val pastSky by remember(statusBar) { derivedStateOf { scroll.value + statusBar >= skyBottom } }
    val onPage by remember(statusBar) { derivedStateOf { scroll.value + statusBar > groundBottom } }

    // Nothing moves while the view is scrolled away or animations are turned off.
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated, pastSky) {
        if (animated && !pastSky) seconds.runClock()
    }

    val pageColor = MaterialTheme.colorScheme.background
    val lightPage = MaterialTheme.colorScheme.onBackground == OnLightSky
    StatusBarIcons(
        dark = when {
            onPage -> lightPage
            onSky -> colors.isLight
            else -> false
        },
        darkElsewhere = lightPage
    )

    // Drawn behind the status bar, which the root screen leaves free.
    BoxWithConstraints(
        Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(
                    constraints.copy(
                        minHeight = constraints.maxHeight + statusBar,
                        maxHeight = constraints.maxHeight + statusBar
                    )
                )
                layout(placeable.width, constraints.maxHeight) { placeable.place(0, -statusBar) }
            }
            .background(pageColor)
    ) {
        val statusBarHeight = with(LocalDensity.current) { statusBar.toDp() }
        val skyHeight = (maxWidth * (SKY_HEIGHT / SKY_WIDTH)).coerceAtMost(MAX_SKY_HEIGHT)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
        ) {
            Box(Modifier.onSizeChanged { skyBottom = it.height }) {
                SkyView(
                    colors,
                    sky.places,
                    seconds = { seconds.floatValue },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(skyHeight + statusBarHeight)
                )
                Text(
                    "My Mind Palace",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (colors.isLight) OnLightSky else OnGround,
                    modifier = Modifier.padding(start = 20.dp, top = statusBarHeight + 10.dp)
                )
            }
            val content = (state as? HomeState.Ready)?.content
            Column(
                Modifier
                    .fillMaxWidth()
                    .onSizeChanged { groundBottom = skyBottom + it.height }
                    .background(colors.ground)
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 14.dp)
            ) {
                Text(
                    greeting(now),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnGround
                )
                val written = content?.today?.takeIf { it.day == today }
                if (written == null) Question(onCreateFragmentClick)
                else WrittenToday(written, onClick = { onFragmentClick(written.id) })
            }
            GroundEdge(
                colors.ground,
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            )
            when (val current = state) {
                HomeState.Loading -> {
                    FragmentsHeading()
                    EntryPlaceholders(animated)
                }

                HomeState.Failed -> ErrorState(
                    message = "Could not load your fragments. Check your connection.",
                    onRetry = { viewModel.load(userId) }
                )

                is HomeState.Ready -> Fragments(
                    current.content, today, onFragmentClick, onAllFragmentsClick
                )
            }
            Spacer(Modifier.height(LocalBottomBarSpace.current + 16.dp))
        }
        // Keeps text that scrolls up from running into the clock.
        if (pastSky) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(statusBarHeight)
                    .background(if (onPage) pageColor else colors.ground)
            )
        }
    }
}

@Composable
private fun Question(onWrite: () -> Unit) {
    Text(
        "What’s on your mind?",
        style = MaterialTheme.typography.headlineLarge,
        color = OnGround,
        modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
    )
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.background)
            .clickable(role = Role.Button, onClickLabel = "Write a new fragment", onClick = onWrite)
            .heightIn(min = 54.dp)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            "Write a line or two",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WrittenToday(entry: Entry, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Text(
            entry.words.ifBlank { entry.title },
            style = MaterialTheme.typography.headlineSmall,
            color = OnGround,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            "Keep writing",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = OnGround,
            modifier = Modifier.padding(vertical = 14.dp)
        )
    }
}

@Composable
private fun Fragments(
    content: HomeContent,
    today: LocalDate,
    onFragmentClick: (String) -> Unit,
    onAllFragmentsClick: () -> Unit
) {
    FragmentsHeading(content.writtenThisMonth)
    if (content.entries.isEmpty()) {
        Text(
            "Nothing here yet. What you write shows up here, day by day.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
        return
    }
    content.entries.forEachIndexed { index, entry ->
        val newDay = index == 0 || content.entries[index - 1].day != entry.day
        if (newDay && index > 0) DayDivider()
        EntryRow(entry, showDay = newDay, today = today, onClick = { onFragmentClick(entry.id) })
    }
    Row(
        Modifier
            .padding(start = 8.dp, top = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onAllFragmentsClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "All fragments",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary
        )
        Icon(
            painterResource(R.drawable.arrow_right_s_line),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun FragmentsHeading(writtenThisMonth: Int = 0) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Fragments",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        if (writtenThisMonth > 0) {
            val more = if (writtenThisMonth >= HomeViewModel.LOADED) "+" else ""
            Text(
                "${writtenThisMonth}$more this month",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Counts on from where it stopped, about 30 times a second, which is enough for slow movement. */
private suspend fun MutableFloatState.runClock() {
    var last = withFrameNanos { it }
    while (true) {
        withFrameNanos { now ->
            val passed = (now - last) / 1e9f
            if (passed >= 0.03f) {
                // After a pause the scene goes on from the same place.
                floatValue += passed.coerceAtMost(0.1f)
                last = now
            }
        }
    }
}

private val fullDay = DateTimeFormatter.ofPattern("EEEE d MMMM")

private fun greeting(now: LocalDateTime): String {
    val day = now.format(fullDay)
    return when (now.hour) {
        in 5..11 -> "Good morning, it’s $day"
        in 12..16 -> "Good afternoon, it’s $day"
        in 17..21 -> "Good evening, it’s $day"
        else -> "Still up? $day"
    }
}
