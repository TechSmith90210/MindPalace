package com.mindpalace.app.presentation.screens.home

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.mindpalace.app.R
import com.mindpalace.app.domain.home.HomeContent
import com.mindpalace.app.presentation.components.DaySpace
import com.mindpalace.app.presentation.components.EntryPlaceholders
import com.mindpalace.app.presentation.components.EntryRow
import com.mindpalace.app.presentation.components.ErrorState
import com.mindpalace.app.presentation.components.LocalBottomBarSpace
import com.mindpalace.app.presentation.components.StatusBarIcons
import com.mindpalace.app.presentation.theme.OnGround
import com.mindpalace.app.presentation.theme.OnLightSky
import com.mindpalace.app.presentation.theme.SkyPlaces
import com.mindpalace.app.presentation.theme.ThemeSky
import com.mindpalace.app.presentation.theme.lerp
import com.mindpalace.app.presentation.theme.skyAt
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val THEME_COLOUR_MILLIS = 1_000L
private const val FADE_MILLIS = 300
private val MAX_SKY_HEIGHT = 340.dp

@Composable
fun HomeScreen(
    userId: String,
    onFragmentClick: (String) -> Unit,
    onCreateFragmentClick: () -> Unit,
    /** Starts a new fragment with what was said. */
    onSpoken: (String) -> Unit,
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
    // When the app opens, things rise into place one after another, whether the list has loaded
    // or not. A list that comes later only fades in where its placeholders were.
    val arrival = remember { Animatable(if (animated && !viewModel.hasOpened) 0f else 1f) }
    LaunchedEffect(Unit) { arrival.animateTo(1f, tween(ARRIVAL_MILLIS, easing = LinearEasing)) }
    val ready = state is HomeState.Ready
    val listFade = remember { Animatable(if (ready) 1f else 0f) }
    LaunchedEffect(ready) {
        if (ready) listFade.animateTo(1f, tween(LIST_FADE_MILLIS)) else listFade.snapTo(0f)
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

    // The header moves up at half speed while the page slides over it. On the way the curve of the
    // page straightens and the header takes the colour of the page, until the two are one surface
    // with the title on top.
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val statusBar = WindowInsets.statusBars.getTop(density)
    val barHeight = statusBar + with(density) { BAR_HEIGHT.roundToPx() }
    val edgeHeight = with(density) { EDGE_HEIGHT.roundToPx() }
    val blend = with(density) { BLEND_DISTANCE.toPx() }
    var pageTop by remember { mutableIntStateOf(0) }
    /** How far to scroll until only the title is left. */
    val collapseAt = pageTop + edgeHeight - barHeight
    val collapsed = remember(collapseAt) {
        derivedStateOf {
            if (pageTop == 0) 0f
            else (1f - (collapseAt - scroll.value) / blend).coerceIn(0f, 1f)
        }
    }
    val onSky by remember(collapsed) { derivedStateOf { collapsed.value < 0.5f } }
    val pastSky by remember(collapsed) { derivedStateOf { collapsed.value == 1f } }

    // It does not stop halfway.
    LaunchedEffect(collapseAt, scroll.isScrollInProgress) {
        if (scroll.isScrollInProgress || collapsed.value == 0f || collapsed.value == 1f) {
            return@LaunchedEffect
        }
        scroll.animateScrollTo(
            if (collapsed.value < 0.5f) (collapseAt - blend).toInt().coerceAtLeast(0) else collapseAt
        )
    }

    // Nothing moves while the view is scrolled away or animations are turned off.
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated, pastSky) {
        if (animated && !pastSky) seconds.runClock()
    }

    val pageColor = MaterialTheme.colorScheme.background
    val lightPage = MaterialTheme.colorScheme.onBackground == OnLightSky
    StatusBarIcons(
        dark = if (onSky) colors.isLight else lightPage,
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
        val statusBarHeight = with(density) { statusBar.toDp() }
        val pageHeight = maxHeight - statusBarHeight - BAR_HEIGHT + EDGE_HEIGHT + 1.dp
        val skyHeight = (maxWidth * (SKY_HEIGHT / SKY_WIDTH)).coerceAtMost(MAX_SKY_HEIGHT)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
        ) {
            Column(
                Modifier
                    .graphicsLayer { translationY = scroll.value * (1f - HEADER_PACE) }
                    .drawWithContent {
                        drawContent()
                        drawRect(pageColor, alpha = collapsed.value)
                    }
                    // The edge of the page lies over the end of the ground.
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        pageTop = placeable.height - edgeHeight
                        layout(placeable.width, pageTop) { placeable.place(0, 0) }
                    }
            ) {
                SkyView(
                    colors,
                    sky.places.rising(arrival.value),
                    seconds = { seconds.floatValue },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(skyHeight + statusBarHeight)
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(colors.ground)
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 14.dp + EDGE_HEIGHT)
                ) {
                    Text(
                        greeting(now),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnGround,
                        modifier = Modifier.arriving(0) { arrival.value }
                    )
                    Question(
                        onWrite = onCreateFragmentClick,
                        onSpoken = onSpoken,
                        arrival = { arrival.value }
                    )
                }
            }
            // Takes touches, so that they do not reach the header under it.
            Column(
                Modifier
                    .fillMaxWidth()
                    // Room for the page to reach the bar, however short the list is.
                    .heightIn(min = pageHeight)
                    .drawBehind {
                        val edge = EDGE_HEIGHT.toPx()
                        drawRect(pageColor, Offset(0f, edge), Size(size.width, size.height - edge))
                    }
            ) {
                Box(Modifier.height(EDGE_HEIGHT + 8.dp)) {
                    PageEdge(
                        pageColor,
                        flat = {
                            if (collapseAt <= 0) 0f
                            else (1.25f * scroll.value / collapseAt).coerceIn(0f, 1f)
                        },
                        Modifier
                            .fillMaxWidth()
                            .height(EDGE_HEIGHT)
                            .pointerInput(Unit) {}
                    )
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {}
                ) {
                    val content = (state as? HomeState.Ready)?.content
                    if (state == HomeState.Failed) {
                        ErrorState(
                            message = "Could not load your fragments. Check your connection.",
                            onRetry = { viewModel.load(userId) }
                        )
                    } else {
                        FragmentsHeading(
                            content?.writtenThisMonth ?: 0,
                            Modifier.arriving(HEADING_STEP) { arrival.value }
                        )
                        val fadedIn by remember { derivedStateOf { listFade.value == 1f } }
                        Box {
                            if (content == null || !fadedIn) {
                                EntryPlaceholders(
                                    animated,
                                    Modifier.graphicsLayer { alpha = 1f - listFade.value },
                                    rowModifier = { row ->
                                        Modifier.arriving(HEADING_STEP + 1 + row) { arrival.value }
                                    }
                                )
                            }
                            if (content != null) {
                                Column(Modifier.graphicsLayer { alpha = listFade.value }) {
                                    Fragments(
                                        content, today, colors.ground, animated,
                                        onFragmentClick, onAllFragmentsClick,
                                        arrival = { arrival.value }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(LocalBottomBarSpace.current + 16.dp))
                }
            }
        }
        TitleBar(
            // The colour that is behind it anyway: the top of the sky, and in the end the page.
            background = { lerp(colors.top, pageColor, collapsed.value) },
            shown = { (scroll.value / 24.dp.toPx()).coerceAtMost(1f) },
            title = when {
                !onSky -> MaterialTheme.colorScheme.onBackground
                colors.isLight -> OnLightSky
                else -> OnGround
            },
            modifier = Modifier
                .then(if (pastSky) Modifier.pointerInput(Unit) {} else Modifier)
                .fillMaxWidth()
                .padding(top = statusBarHeight)
        )
    }
}

/**
 * Stays in place while the rest scrolls. Its [background] shows once something moves under it, and
 * ends in a soft edge.
 */
@Composable
private fun TitleBar(
    background: () -> Color,
    shown: DrawScope.() -> Float,
    title: Color,
    modifier: Modifier = Modifier
) {
    val titleColor by animateColorAsState(title, tween(TITLE_FADE_MILLIS), label = "title")
    Box(
        Modifier
            .drawBehind {
                val color = background()
                val alpha = shown()
                val edge = BAR_EDGE.toPx()
                drawRect(color, alpha = alpha)
                drawRect(
                    Brush.verticalGradient(
                        listOf(color, color.copy(alpha = 0f)),
                        startY = size.height,
                        endY = size.height + edge
                    ),
                    topLeft = Offset(0f, size.height),
                    size = Size(size.width, edge),
                    alpha = alpha
                )
            }
            .then(modifier)
            .height(BAR_HEIGHT),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            "My Mind Palace",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = titleColor,
            modifier = Modifier.padding(start = 20.dp)
        )
    }
}

@Composable
private fun Question(onWrite: () -> Unit, onSpoken: (String) -> Unit, arrival: () -> Float) {
    val context = LocalContext.current
    val speech = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.takeIf { it.isNotBlank() }
            ?.let(onSpoken)
    }
    Text(
        QUESTION,
        style = MaterialTheme.typography.headlineLarge,
        color = OnGround,
        modifier = Modifier
            .arriving(1, arrival)
            .padding(top = 2.dp, bottom = 14.dp)
    )
    Row(
        Modifier
            .arriving(2, arrival)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            // A lighter shade of the ground, so that it fits every hour.
            .background(OnGround.copy(alpha = 0.12f))
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(
                    role = Role.Button, onClickLabel = "Write a new fragment", onClick = onWrite
                )
                .heightIn(min = 54.dp)
                .padding(start = 18.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                "Write a line or two",
                style = MaterialTheme.typography.bodyLarge,
                color = OnGround
            )
        }
        IconButton(
            onClick = {
                try {
                    speech.launch(listenIntent)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(
                        context, "This phone has no app that turns speech into text.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            modifier = Modifier.padding(end = 4.dp)
        ) {
            Icon(
                painterResource(R.drawable.mic_line),
                contentDescription = "Speak a new fragment",
                tint = OnGround,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** Fades and rises into place as [arrival] goes from 0 to 1. Each [step] starts a little later. */
private fun Modifier.arriving(step: Int, arrival: () -> Float) = graphicsLayer {
    val start = step.coerceAtMost(LAST_STEP) * 0.085f
    val shown = LinearOutSlowInEasing.transform(((arrival() - start) / 0.4f).coerceIn(0f, 1f))
    alpha = shown
    translationY = (1f - shown) * 20.dp.toPx()
}

/** The sun, or the moon, and the balloon come up from a little lower. */
private fun SkyPlaces.rising(arrival: Float): SkyPlaces {
    val below = 1f - LinearOutSlowInEasing.transform(arrival)
    return copy(
        sunY = sunY + 26f * below, moonY = moonY + 26f * below, balloonY = balloonY + 44f * below
    )
}

private const val ARRIVAL_MILLIS = 950
private const val LIST_FADE_MILLIS = 200
private const val TITLE_FADE_MILLIS = 150

/** The greeting, the question and the text field come before the heading of the list. */
private const val HEADING_STEP = 3

/** The last one that has room on the screen. */
private const val LAST_STEP = 7

private val BAR_HEIGHT = 48.dp
private val BAR_EDGE = 10.dp
private val BLEND_DISTANCE = 150.dp
private const val HEADER_PACE = 0.5f
private val EDGE_HEIGHT = 28.dp

private const val QUESTION = "What’s on your mind?"

/** Android's own screen for speech, which needs no microphone permission from this app. */
private val listenIntent
    get() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        .putExtra(RecognizerIntent.EXTRA_PROMPT, QUESTION)

@Composable
private fun Fragments(
    content: HomeContent,
    today: LocalDate,
    ground: Color,
    animated: Boolean,
    onFragmentClick: (String) -> Unit,
    onAllFragmentsClick: () -> Unit,
    arrival: () -> Float
) {
    var step = HEADING_STEP + 1
    if (content.days.isEmpty()) {
        Text(
            "Nothing here yet. What you write shows up here, day by day.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .arriving(step, arrival)
                .padding(horizontal = 20.dp, vertical = 8.dp)
        )
        return
    }
    content.days.forEachIndexed { index, day ->
        if (index > 0) Spacer(Modifier.height(DaySpace))
        day.entries.forEachIndexed { position, entry ->
            EntryRow(
                entry,
                showDay = position == 0,
                today = today,
                onClick = { onFragmentClick(entry.id) },
                modifier = Modifier.arriving(step++, arrival),
                open = index == 0 && position == 0
            )
        }
        // Lines up with the entries, to the right of the date.
        if (day.more > 0) {
            ListLink(
                "${day.more} more",
                onAllFragmentsClick,
                Modifier
                    .arriving(step, arrival)
                    .padding(start = 66.dp)
            )
        }
    }
    AllFragmentsButton(
        ground,
        animated,
        onAllFragmentsClick,
        Modifier
            .arriving(step, arrival)
            .padding(start = 20.dp, end = 20.dp, top = 16.dp)
    )
}

/** A piece of the view, so that it is not taken for one more entry. */
@Composable
private fun AllFragmentsButton(
    ground: Color, animated: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier
) {
    val touches = remember { MutableInteractionSource() }
    val held by touches.collectIsPressedAsState()
    // The balloon takes off while the button is held, and comes down again.
    val lift = animateFloatAsState(
        if (held) 1f else 0f, tween(if (held) 700 else 450), label = "lift"
    )
    val seconds = remember { mutableFloatStateOf(0f) }
    val aloft by remember { derivedStateOf { lift.value > 0f } }
    LaunchedEffect(animated, aloft) {
        if (!aloft) seconds.floatValue = 0f else if (animated) seconds.runClock()
    }
    // A dark page needs a lighter button, or it is hard to see.
    val lightPage = MaterialTheme.colorScheme.onBackground == OnLightSky
    val color = if (lightPage) ground else lerp(ground, OnGround, 0.14f)
    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                val size = 1f - 0.025f * lift.value
                scaleX = size
                scaleY = size
            }
            .clip(RoundedCornerShape(20.dp))
            .background(color)
            .clickable(
                interactionSource = touches,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        BalloonScene(
            color,
            lift = { lift.value },
            seconds = { seconds.floatValue },
            modifier = Modifier.matchParentSize()
        )
        Row(
            Modifier
                .heightIn(min = 84.dp)
                // Clear of the balloon.
                .padding(start = 18.dp, end = 104.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "All fragments",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = OnGround,
                modifier = Modifier.weight(1f, fill = false)
            )
            Icon(
                painterResource(R.drawable.arrow_right_s_line),
                contentDescription = null,
                tint = OnGround,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(26.dp)
            )
        }
    }
}

@Composable
private fun ListLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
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
private fun FragmentsHeading(writtenThisMonth: Int = 0, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 4.dp),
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
