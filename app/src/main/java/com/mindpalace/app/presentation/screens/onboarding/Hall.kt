package com.mindpalace.app.presentation.screens.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import com.mindpalace.app.presentation.theme.HallColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Arch after arch, towards a door with light behind it. The sizes are for a hall 300 wide.
 * [door] is how near the door is: 1 is as wide as the hall. [floor] is the height of the floor.
 * [through] goes from 0 to 1 on the way through the door.
 */
@Composable
fun Hall(
    seconds: () -> Float,
    door: () -> Float,
    floor: () -> Float,
    through: () -> Float,
    modifier: Modifier = Modifier
) {
    val arch = remember { archPath() }
    Canvas(modifier.clipToBounds()) {
        val unit = size.width / 300f
        val time = seconds()
        val ground = size.height - floor() * unit
        val passed = through()

        drawRect(HallColors.arches.last())
        // The nearest first, so that the ones further away are drawn over it.
        val first = time / WALK_SECONDS
        List(ARCHES) { (first + it / ARCHES.toFloat()) % 1f }.sortedDescending().forEach { way ->
            arch(arch, unit * archScale(way), ground, archColor(way))
        }

        val nearness = door()
        glow(unit * nearness, ground, (0.42f + 0.13f * sin(time * 2f * PI.toFloat() / 10f)) * (1f - passed))
        if (floor() > 0f) {
            drawRect(
                Brush.verticalGradient(
                    listOf(HallColors.floorFar, HallColors.floorNear), ground, size.height
                ),
                Offset(0f, ground)
            )
            drawRect(
                Brush.radialGradient(
                    listOf(HallColors.light.copy(alpha = 0.42f * (1f - passed)), HallColors.light.copy(alpha = 0f)),
                    Offset(size.width / 2, ground), size.width * 0.6f
                ),
                Offset(0f, ground)
            )
        }
        arch(arch, unit * nearness, ground, lerp(HallColors.light, HallColors.beyond, passed))
        if (passed < 1f) motes.forEach { mote(it, time, unit, ground, 1f - passed) }
    }
}

private fun DrawScope.arch(path: Path, scale: Float, ground: Float, color: Color) {
    translate(size.width / 2, ground) {
        scale(scale, scale, Offset.Zero) { drawPath(path, color) }
    }
}

private fun DrawScope.glow(scale: Float, ground: Float, strength: Float) {
    if (strength <= 0f) return
    val center = Offset(size.width / 2, ground - 170f * scale)
    val radius = 390f * scale
    drawCircle(
        Brush.radialGradient(
            0f to HallColors.light.copy(alpha = strength),
            0.35f to HallColors.light.copy(alpha = strength),
            1f to HallColors.light.copy(alpha = 0f),
            center = center, radius = radius
        ),
        radius, center
    )
}

/** A speck in the light, which rises and fades. */
private class Mote(val x: Float, val start: Float, val seconds: Float)

private val motes = listOf(
    Mote(114f, 0f, 9f), Mote(138f, 3f, 11f), Mote(165f, 6f, 8f), Mote(186f, 2f, 12f),
    Mote(150f, 8f, 10f), Mote(99f, 5f, 13f), Mote(201f, 7f, 9f)
)

private fun DrawScope.mote(mote: Mote, time: Float, unit: Float, ground: Float, strength: Float) {
    val way = ((time + mote.start) / mote.seconds) % 1f
    val shown = if (way < 0.25f) way / 0.25f else 1f - (way - 0.25f) / 0.75f
    drawCircle(
        HallColors.light,
        2f * unit,
        Offset((mote.x + 18f * way) * unit, ground - (18f + 170f * way) * unit),
        alpha = 0.9f * shown * strength
    )
}

private const val ARCHES = 6
private const val WALK_SECONDS = 18f
private val scales = listOf(0.13f, 0.28f, 0.5f, 0.8f, 1.5f)

private fun archScale(way: Float): Float {
    val part = (way * 4f).toInt().coerceAtMost(3)
    return lerp(scales[part], scales[part + 1], way * 4f - part)
}

private fun archColor(way: Float): Color {
    val part = (way * 4f).toInt().coerceAtMost(3)
    return lerp(HallColors.arches[part], HallColors.arches[part + 1], way * 4f - part)
}

/** 330 wide and 340 high, standing on the middle of its base. */
private fun archPath() = Path().apply {
    addRoundRect(
        RoundRect(
            Rect(Offset(-165f, -340f), Size(330f, 340f)),
            topLeft = CornerRadius(165f), topRight = CornerRadius(165f)
        )
    )
}
