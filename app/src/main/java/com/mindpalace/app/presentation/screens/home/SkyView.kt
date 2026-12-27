package com.mindpalace.app.presentation.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import com.mindpalace.app.presentation.theme.Moon
import com.mindpalace.app.presentation.theme.MoonMark
import com.mindpalace.app.presentation.theme.OnGround
import com.mindpalace.app.presentation.theme.SkyColors
import com.mindpalace.app.presentation.theme.SkyPlaces
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** The view is drawn on a sheet of this size, in units, and scaled to the screen. */
const val SKY_WIDTH = 328f
const val SKY_HEIGHT = 214f

/**
 * One tall scene: a palace by the sea, clouds above it and stars above those. The time of day
 * decides which part of it shows. It rests on the lower edge, and extra height is more sky.
 *
 * [seconds] moves the scene. It is read only while drawing, and the view has its own layer, so a
 * new frame redraws nothing else.
 */
@Composable
fun SkyView(
    colors: SkyColors,
    places: SkyPlaces,
    seconds: () -> Float,
    modifier: Modifier = Modifier
) {
    val shapes = remember { SkyShapes() }
    Canvas(
        modifier
            .graphicsLayer()
            .clipToBounds()
    ) {
        val time = seconds()
        drawRect(Brush.verticalGradient(listOf(colors.top, colors.low)))
        val unit = size.width / SKY_WIDTH
        withTransform({
            translate(top = size.height - SKY_HEIGHT * unit)
            scale(unit, unit, Offset.Zero)
        }) {
            stars(shapes.stars, places.stars, time)
            val glow = 1.75f + 0.09f * swing(time, 6f)
            glowing(Offset(150f, places.sunY), 25f, colors.sun, halo = 0.22f, glow)
            moon(places.moonY, glow)
            translate(top = places.climb) {
                clouds.forEachIndexed { index, cloud ->
                    // Each at its own pace, and those further away move less.
                    val drift = (if (cloud.shaded) 5f else 9f) * swing(time, 22f + index * 3, index * 0.3f)
                    translate(left = drift) {
                        cloud(
                            shapes,
                            cloud,
                            if (cloud.shaded) colors.cloudShade else colors.cloud,
                            cloud.visibility(places.climb)
                        )
                    }
                }
                birds(shapes, colors, time)
                sea(shapes, colors, time)
                palace(shapes, colors, time)
            }
            translate(left = 3f * swing(time, 13f)) {
                balloon(shapes, colors, places.balloonY + 4f * swing(time, 7f))
            }
            drawPath(shapes.shore, colors.ground)
        }
    }
}

/** The soft upper edge of the page, which slides over the ground. [flat] 1 is a straight line. */
@Composable
fun PageEdge(page: Color, flat: () -> Float, modifier: Modifier = Modifier) {
    val edge = remember { path("M0 8C24 4 54 15 96 20C170 28 250 -8 328 2V25H0Z") }
    Canvas(modifier) {
        val curve = size.height * (1f - flat())
        if (curve > 0f) {
            scale(size.width / SKY_WIDTH, curve / 24f, Offset.Zero) { drawPath(edge, page) }
        }
        drawRect(page, Offset(0f, curve), Size(size.width, size.height - curve))
    }
}

/**
 * The balloon over two hills, all in lighter shades of the [ground]. As [lift] goes to 1 the balloon
 * rises, and then [seconds] sways it.
 */
@Composable
fun BalloonScene(
    ground: Color,
    lift: () -> Float,
    seconds: () -> Float,
    modifier: Modifier = Modifier
) {
    val shapes = remember { SkyShapes() }
    val farHill = remember { path("M96 84C160 84 196 56 244 58C284 60 300 48 328 42V84Z") }
    val nearHill = remember { path("M40 84C120 84 168 70 224 73C270 76 300 66 328 64V84Z") }
    Canvas(modifier) {
        val up = lift()
        val time = seconds()
        fun shade(light: Float) = lerp(ground, OnGround, light)
        val unit = size.height / 84f
        val end = size.width / unit
        fun at(x: Float, y: Float, scale: Float, draw: DrawScope.() -> Unit) = withTransform({
            scale(unit, unit, Offset.Zero)
            translate(end - x, y)
            scale(scale, scale, Offset.Zero)
        }) { draw() }
        at(24f + 12f * up, 30f, 0.4f) { drawPath(shapes.cloud, shade(0.16f)) }
        at(102f + 16f * up, 52f, 0.52f) { drawPath(shapes.cloud, shade(0.22f)) }
        scale(size.width / SKY_WIDTH, unit, Offset.Zero) {
            // The hills sink a little, which makes the balloon seem to go higher.
            translate(top = 5f * up) { drawPath(farHill, shade(0.10f)) }
            translate(top = 9f * up) { drawPath(nearHill, shade(0.17f)) }
        }
        val x = 66f - 5f * up * swing(time, 2.6f)
        at(x, 39f - 4f * up + 1.5f * up * swing(time, 1.7f), 0.74f - 0.06f * up) {
            rotate(5f * up * swing(time, 2.6f, 0.1f), Offset(0f, -10f)) {
                litBalloon(shapes, ::shade)
            }
        }
    }
}

/**
 * The lower edge of the fragment page: two hills with the balloon resting over them, in lighter
 * shades of the [page]. [bob] moves the balloon by -1 to 1.
 */
@Composable
fun RestingHills(
    page: Color, modifier: Modifier = Modifier, balloon: Boolean = false, bob: () -> Float = { 0f }
) {
    val shapes = remember { SkyShapes() }
    val farHill = remember { path("M0 165V95C70 71 130 103 190 91C240 81 270 59 300 53V165Z") }
    val nearHill = remember { path("M0 165V131C80 109 150 135 210 125C250 118 280 107 300 109V165Z") }
    Canvas(modifier) {
        fun shade(light: Float) = lerp(page, OnGround, light)
        val unit = size.height / 165f
        scale(size.width / 300f, unit, Offset.Zero) { drawPath(farHill, shade(FAR_HILL)) }
        if (balloon) {
            withTransform({
                scale(unit, unit, Offset.Zero)
                translate(size.width / unit - 64f, 47f + 2.5f * bob())
                scale(0.86f, 0.86f, Offset.Zero)
                rotate(1.5f * bob(), Offset(0f, -10f))
            }) {
                litBalloon(shapes, ::shade)
            }
        }
        scale(size.width / 300f, unit, Offset.Zero) { drawPath(nearHill, shade(NEAR_HILL)) }
    }
}

/** The colour of the near hill of [RestingHills], to carry on below it. */
fun nearHill(page: Color): Color = lerp(page, OnGround, NEAR_HILL)

private const val FAR_HILL = 0.07f
private const val NEAR_HILL = 0.15f

private fun DrawScope.litBalloon(shapes: SkyShapes, shade: (Float) -> Color) {
    drawLine(shade(0.7f), Offset(-8f, 22f), Offset(-6f, 35f), 1.6f)
    drawLine(shade(0.7f), Offset(8f, 22f), Offset(6f, 35f), 1.6f)
    drawPath(shapes.balloon, shade(0.92f))
    // The far side of the balloon is a little darker.
    clipPath(shapes.balloon) {
        drawCircle(shade(0.74f), 46f, Offset(48f, -4f))
    }
    drawPath(shapes.stripe, shade(0.5f))
    drawRoundRect(shade(0.8f), Offset(-8f, 34f), Size(16f, 11f), CornerRadius(3f))
    drawRoundRect(shade(0.5f), Offset(-9f, 33f), Size(18f, 3.4f), CornerRadius(1.7f))
}

/** Moves between -1 and 1, once every [period] seconds. */
private fun swing(time: Float, period: Float, start: Float = 0f): Float =
    sin(2 * PI.toFloat() * (time / period + start))

internal fun path(data: String): Path = PathParser().parsePathString(data).toPath()

/** Everything under a wave. Wider than the view, so that it can move sideways. */
private fun wave(y: Float, height: Float, length: Float, start: Float, ripple: Float = 0f) =
    Path().apply {
        moveTo(-WAVE_ROOM, SKY_HEIGHT + 60f)
        for (x in -WAVE_ROOM.toInt()..(SKY_WIDTH + WAVE_ROOM).toInt() step 4) {
            lineTo(x.toFloat(), y + height * sin(x / length + start) + ripple * sin(x / 23f + 1f))
        }
        lineTo(SKY_WIDTH + WAVE_ROOM, SKY_HEIGHT + 60f)
        close()
    }

private const val WAVE_ROOM = 12f

// Where the title is, in units.
private const val TITLE_TOP = 4f
private const val TITLE_BOTTOM = 40f
private const val TITLE_RIGHT = 165f

private class SkyShapes {
    val shore = wave(y = 208f, height = 4f, length = 46f, start = 0.6f, ripple = 2f)
    val midSea = wave(y = 176f, height = 2.2f, length = 17f, start = 0.4f)
    val nearSea = wave(y = 192f, height = 2.6f, length = 20f, start = 2f)

    val cloud = Path().apply {
        addOval(Rect(Offset(-30f, -13f), 15f))
        addOval(Rect(Offset(-8f, -20f), 22f))
        addOval(Rect(Offset(19f, -15f), 17f))
        addOval(Rect(Offset(37f, -8f), 10f))
        addRoundRect(RoundRect(Rect(-47f, -14f, 49f, 2f), CornerRadius(8f)))
    }

    val rightSail = path("M203 124C219 140 223 156 223 173H203Z")
    val leftSail = path("M197 133C186 146 182 160 182 173H197Z")
    val hull = path("M174 178H229Q223 193 213 193H189Q179 193 174 178Z")

    val cliff = path("M0 230V186Q50 172 104 180Q132 186 146 230Z")
    val dome = path("M40 122A22 22 0 0 1 84 122Z")
    val flag = path("M62 90L74 94L62 98Z")

    val balloon =
        path("M0 -46C27 -46 36 -26 31 -8C27 6 12 16 9 24H-9C-12 16 -27 6 -31 -8C-36 -26 -27 -46 0 -46Z")
    val stripe =
        path("M0 -46C12 -46 15 -26 13 -8C11 6 5 16 4 24H-4C-5 16 -11 6 -13 -8C-15 -26 -12 -46 0 -46Z")
    val bird = path("M0 0q5 -5 9 0q4 -5 9 0")

    val stars = Random(5).let { random ->
        List(46) {
            Star(
                Offset(6 + random.nextFloat() * 316, -30 + random.nextFloat() * 220),
                0.7f + random.nextFloat() * 0.9f
            )
        }.filterNot { it.at.x < TITLE_RIGHT && it.at.y < TITLE_BOTTOM }
    }
}

private class Star(val at: Offset, val radius: Float)

private class Cloud(val x: Float, val y: Float, val size: Float, val shaded: Boolean)

/** From the stars down to the sea. */
private val clouds = listOf(
    Cloud(306f, -506f, 0.7f, shaded = true),
    Cloud(290f, -404f, 1.1f, shaded = true),
    Cloud(40f, -372f, 1.25f, shaded = true),
    Cloud(320f, -352f, 1f, shaded = true),
    Cloud(88f, -318f, 1.3f, shaded = true),
    Cloud(30f, -150f, 1.5f, shaded = true),
    Cloud(300f, -196f, 1.6f, shaded = true),
    Cloud(212f, -178f, 1.15f, shaded = false),
    Cloud(250f, -262f, 0.9f, shaded = false),
    Cloud(24f, -236f, 1.1f, shaded = false),
    Cloud(40f, -6f, 0.95f, shaded = true),
    Cloud(290f, -40f, 1.2f, shaded = true),
    Cloud(66f, -76f, 0.8f, shaded = false),
    Cloud(300f, 64f, 0.7f, shaded = false)
)

private fun DrawScope.stars(stars: List<Star>, strength: Float, time: Float) {
    if (strength <= 0f) return
    stars.forEachIndexed { index, star ->
        val twinkle = 0.75f + 0.25f * swing(time, 3f + index % 5, index * 0.37f)
        drawCircle(OnGround, star.radius, star.at, alpha = strength * twinkle)
    }
}

private fun DrawScope.glowing(at: Offset, radius: Float, color: Color, halo: Float, glow: Float) {
    drawCircle(color, radius * glow, at, alpha = halo)
    drawCircle(color, radius, at)
}

private fun DrawScope.moon(y: Float, glow: Float) {
    glowing(Offset(150f, y), 22f, Moon, halo = 0.14f, glow)
    drawCircle(MoonMark, 4f, Offset(143f, y - 5))
    drawCircle(MoonMark, 3f, Offset(157f, y + 6))
}

/** Clouds are gone before they reach the title, so that it is readable at every hour. */
private fun Cloud.visibility(climb: Float): Float {
    if (x - 56 * size > TITLE_RIGHT) return 1f
    val top = y + climb - 42 * size
    val bottom = y + climb + 2 * size
    return (maxOf(top - TITLE_BOTTOM, TITLE_TOP - bottom) / 14f).coerceIn(0f, 1f)
}

private fun DrawScope.cloud(shapes: SkyShapes, cloud: Cloud, color: Color, alpha: Float) =
    withTransform({
        translate(cloud.x, cloud.y)
        scale(cloud.size, cloud.size, Offset.Zero)
    }) { drawPath(shapes.cloud, color, alpha) }

private fun DrawScope.birds(shapes: SkyShapes, colors: SkyColors, time: Float) {
    val line = Stroke(width = 1.8f, cap = StrokeCap.Round)
    fun bird(x: Float, y: Float, size: Float, start: Float) = withTransform({
        translate(x + 8f * swing(time, 17f, start), y + 2f * swing(time, 5f, start))
        scale(size, size * (0.8f + 0.35f * swing(time, 1.6f, start)), Offset.Zero)
    }) { drawPath(shapes.bird, colors.stone, style = line) }
    bird(196f, 40f, 1f, start = 0f)
    bird(214f, 52f, 0.75f, start = 0.15f)
}

private fun DrawScope.sea(shapes: SkyShapes, colors: SkyColors, time: Float) {
    drawRect(colors.farSea, Offset(0f, 156f), Size(SKY_WIDTH, 120f))
    translate(left = 8f * swing(time, 11f)) { drawPath(shapes.midSea, colors.midSea) }
    withTransform({
        translate(26f + 3f * swing(time, 15f), 36f + 0.8f * swing(time, 4f))
        scale(0.8f, 0.8f, Offset.Zero)
        rotate(2.5f * swing(time, 5f), Offset(200f, 186f))
    }) {
        drawLine(colors.ground, Offset(200f, 122f), Offset(200f, 182f), 2.4f, StrokeCap.Round)
        drawPath(shapes.rightSail, colors.sun)
        drawPath(shapes.leftSail, colors.roof)
        drawPath(shapes.hull, colors.ground)
    }
    translate(left = -10f * swing(time, 9f)) { drawPath(shapes.nearSea, colors.nearSea) }
}

private fun DrawScope.palace(shapes: SkyShapes, colors: SkyColors, time: Float) {
    drawPath(shapes.cliff, colors.stone)
    drawRect(colors.wall, Offset(16f, 122f), Size(92f, 60f))
    drawPath(shapes.dome, colors.roof)
    drawLine(colors.stone, Offset(62f, 100f), Offset(62f, 90f), 2.4f, StrokeCap.Round)
    scale(0.85f + 0.15f * swing(time, 2.2f), 1f, Offset(62f, 94f)) {
        drawPath(shapes.flag, colors.stone)
    }
    drawRoundRect(colors.roof, Offset(11f, 117f), Size(102f, 7f), CornerRadius(2f))
    listOf(24f, 53f, 82f).forEach { x ->
        archway(colors.stone, Offset(x, 136f), Size(18f, 46f))
        archway(colors.sun, Offset(x + 3, 140f), Size(12f, 42f))
    }
    drawRoundRect(colors.roof, Offset(6f, 180f), Size(112f, 5f), CornerRadius(2f))
}

private fun DrawScope.archway(color: Color, at: Offset, size: Size) {
    val radius = size.width / 2
    drawCircle(color, radius, Offset(at.x + radius, at.y + radius))
    drawRect(color, Offset(at.x, at.y + radius), Size(size.width, size.height - radius))
}

private fun DrawScope.balloon(shapes: SkyShapes, colors: SkyColors, y: Float) = translate(268f, y) {
    drawPath(shapes.balloon, colors.balloon)
    drawPath(shapes.stripe, colors.balloonStripe)
    drawLine(colors.balloon, Offset(-8f, 24f), Offset(-6f, 34f), 1.5f)
    drawLine(colors.balloon, Offset(8f, 24f), Offset(6f, 34f), 1.5f)
    drawRoundRect(colors.balloon, Offset(-8f, 34f), Size(16f, 11f), CornerRadius(3f))
}
