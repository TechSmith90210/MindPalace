package com.mindpalace.app.presentation.screens.onboarding

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.mindpalace.app.presentation.components.StatusBarIcons
import com.mindpalace.app.presentation.components.rememberAnimated
import kotlin.math.roundToInt

/** The way into the palace. The door is nearer at each step. */
enum class EntranceStep(internal val door: Float) {
    Welcome(0.13f), Account(0.24f), You(0.34f), FirstFragment(0.44f)
}

/** The hall behind all the steps, so that it goes on from one page to the next. */
@Stable
class Entrance {
    /** On the way through the door. The pages are gone by then. */
    var walking by mutableStateOf(false)

    /** The height of the hall in pixels. The pages begin below it. */
    internal var height: State<Float> by mutableStateOf(mutableFloatStateOf(0f))
}

val LocalEntrance = staticCompositionLocalOf<Entrance> { error("Not on the way in") }

/** [current] is null once the person is inside. The hall stays while Home fades in over it. */
@Composable
fun EntranceHall(entrance: Entrance, current: EntranceStep?) {
    var last by remember { mutableStateOf(current ?: EntranceStep.FirstFragment) }
    val step = current ?: last
    SideEffect { last = step }
    val walking = entrance.walking
    val animated = rememberAnimated()
    val lightPage = !isSystemInDarkTheme()
    StatusBarIcons(
        dark = false,
        darkElsewhere = lightPage,
        darkNavigation = lightPage && step != EntranceStep.Welcome && !walking
    )

    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated) {
        if (!animated) return@LaunchedEffect
        var before = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            seconds.floatValue += ((now - before) / 1e9f).coerceAtMost(0.1f)
            before = now
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val density = LocalDensity.current
        val full = constraints.maxHeight.toFloat()
        val unit = constraints.maxWidth / 300f
        val typing = WindowInsets.ime.getBottom(density) > 0
        val statusBar = WindowInsets.statusBars.getTop(density)
        val whole = walking || step == EntranceStep.Welcome

        fun <T> moving(millis: Int) =
            if (animated) tween<T>(millis, easing = Settle) else snap()

        val height = animateFloatAsState(
            when {
                whole -> full
                typing -> statusBar + with(density) { 76.dp.toPx() }
                step == EntranceStep.FirstFragment -> minOf(214f * unit, full * 0.33f)
                else -> minOf(244f * unit, full * 0.37f)
            },
            moving(if (walking) 450 else if (typing) 300 else 700), label = "hall"
        )
        SideEffect { entrance.height = height }
        val floor by animateFloatAsState(
            when {
                walking -> 0f
                step == EntranceStep.Welcome -> 170f
                else -> 26f
            },
            moving(700), label = "floor"
        )
        val door by animateFloatAsState(
            when {
                walking -> 4f
                typing -> step.door * 0.45f
                else -> step.door
            },
            if (animated) tween(WALK_MILLIS, easing = Step) else snap(), label = "door"
        )
        val through by animateFloatAsState(
            if (walking) 1f else 0f,
            if (animated && walking) tween(700, delayMillis = 150) else snap(), label = "through"
        )

        val page = MaterialTheme.colorScheme.background
        Box(
            Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val shown = height.value.roundToInt()
                    val hall = measurable.measure(
                        constraints.copy(minHeight = shown, maxHeight = shown)
                    )
                    layout(hall.width, hall.height) { hall.place(0, 0) }
                }
        ) {
            Hall({ seconds.floatValue }, { door }, { floor }, { through }, Modifier.fillMaxSize())
            val edge = remember {
                PathParser().parsePathString("M0 9C24 4 50 16 90 22C158 31 230 -6 300 4V31H0Z").toPath()
            }
            Canvas(Modifier.fillMaxSize()) {
                // It goes down out of sight when the hall fills the screen.
                val hidden = ((height.value - full * 0.6f) / (full * 0.4f)).coerceIn(0f, 1f)
                if (hidden == 1f) return@Canvas
                translate(top = size.height - (29f - 32f * hidden) * unit) {
                    scale(unit, unit, Offset.Zero) { drawPath(edge, page) }
                }
            }
        }
    }
}

/** How long the walk through the door takes. */
const val WALK_MILLIS = 1_000
private val Settle = CubicBezierEasing(0.3f, 0.7f, 0.2f, 1f)
private val Step = CubicBezierEasing(0.45f, 0.05f, 0.25f, 1f)
