package com.mindpalace.app.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindpalace.app.presentation.screens.home.path
import com.mindpalace.app.presentation.theme.OnGround
import com.mindpalace.app.presentation.theme.OnLightSky
import com.mindpalace.app.presentation.theme.ground
import kotlinx.coroutines.launch

/**
 * A page that starts on plum [ground] and goes on below a hill. The [bar] stays on top. While the
 * ground scrolls away, both take the colour of the page, until the bar is part of it. The bar gets
 * the colour for its text.
 */
@Composable
fun GroundPage(
    bar: @Composable RowScope.(Color) -> Unit,
    ground: @Composable ColumnScope.() -> Unit,
    scroll: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit
) {
    val page = MaterialTheme.colorScheme.background
    val plum = MaterialTheme.colorScheme.ground
    val density = LocalDensity.current
    val statusBar = WindowInsets.statusBars.getTop(density)
    val barHeight = statusBar + with(density) { BAR_HEIGHT.roundToPx() }
    val longestBlend = with(density) { 150.dp.toPx() }
    var groundHeight by remember { mutableIntStateOf(0) }
    /** How far to scroll until the ground is gone. */
    val end = groundHeight - barHeight
    val blend = longestBlend.coerceAtMost(end.toFloat())
    val collapsed = remember(end) {
        derivedStateOf {
            if (end <= 0) 0f else (1f - (end - scroll.value) / blend).coerceIn(0f, 1f)
        }
    }

    // It does not stop halfway.
    LaunchedEffect(end) {
        snapshotFlow { scroll.isScrollInProgress }.collect { moving ->
            if (moving || collapsed.value == 0f || collapsed.value == 1f) return@collect
            // Apart, because a finger on the page ends it.
            launch {
                scroll.animateScrollTo(if (collapsed.value < 0.5f) (end - blend).toInt() else end)
            }
        }
    }

    val onGround by remember(collapsed) { derivedStateOf { collapsed.value < 0.5f } }
    val lightPage = MaterialTheme.colorScheme.onBackground == OnLightSky
    StatusBarIcons(dark = !onGround && lightPage, darkElsewhere = lightPage)
    val onBar by animateColorAsState(
        if (onGround) OnGround else MaterialTheme.colorScheme.onBackground, tween(150), label = "bar"
    )

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(page)
    ) {
        val top = with(density) { barHeight.toDp() }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .onSizeChanged { groundHeight = it.height }
                    .drawWithContent {
                        drawContent()
                        drawRect(page, alpha = collapsed.value)
                    }
                    .background(plum.color)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = top),
                    content = ground
                )
                HillEdge(
                    plum.hill, page,
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(HILL_HEIGHT)
                )
            }
            // Room for the page to reach the bar, however little is on it.
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = this@BoxWithConstraints.maxHeight - top)
            ) {
                content()
                Spacer(Modifier.height(LocalBottomBarSpace.current + 16.dp))
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .drawBehind { drawRect(lerp(plum.color, page, collapsed.value)) }
                .pointerInput(Unit) {}
                .padding(top = with(density) { statusBar.toDp() })
                .height(BAR_HEIGHT),
            verticalAlignment = Alignment.CenterVertically
        ) { bar(onBar) }
    }
}

/** The end of the ground: a hill, and the page in front of it. */
@Composable
fun HillEdge(hill: Color, page: Color, modifier: Modifier = Modifier) {
    val far = remember { path("M0 30C40 12 84 14 132 26C190 40 240 14 300 8V58H0Z") }
    val near = remember { path("M0 40C24 34 50 46 90 51C158 59 230 22 300 33V58H0Z") }
    Canvas(modifier) {
        scale(size.width / 300f, size.height / 58f, Offset.Zero) {
            drawPath(far, hill)
            drawPath(near, page)
        }
    }
}

@Composable
fun BarButton(icon: Int, description: String, color: Color, onClick: () -> Unit) {
    IconButton(onClick, Modifier.padding(horizontal = 8.dp)) {
        Icon(painterResource(icon), description, Modifier.size(24.dp), tint = color)
    }
}

/** The one thing to do on a page, at the end of its bar. */
@Composable
fun BarAction(
    text: String,
    icon: Int,
    color: Color,
    modifier: Modifier = Modifier.padding(end = 20.dp),
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = color.copy(alpha = 0.14f),
        contentColor = color,
        modifier = modifier.semantics { role = Role.Button }
    ) {
        Row(
            Modifier
                .heightIn(min = 44.dp)
                .padding(start = 14.dp, end = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(painterResource(icon), null, Modifier.size(20.dp))
            Text(
                text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** What stands on the ground ends behind the hill, this high above the end of the ground. */
val HILL_HEIGHT = 72.dp
private val BAR_HEIGHT = 60.dp
