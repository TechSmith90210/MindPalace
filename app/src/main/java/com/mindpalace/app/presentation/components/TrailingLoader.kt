package com.mindpalace.app.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val TAIL_DEGREES = 300f

/** A round head going in a circle, with a tail that fades out behind it. */
@Composable
fun TrailingLoader(color: Color, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    val turn by rememberInfiniteTransition(label = "loader").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1_000, easing = LinearEasing)),
        label = "turn"
    )
    Canvas(
        modifier
            .progressSemantics()
            .size(size)
            .graphicsLayer { rotationZ = turn - TAIL_DEGREES - 90f }
    ) {
        val width = this.size.minDimension / 10
        val inset = width / 2
        drawArc(
            brush = Brush.sweepGradient(
                0f to color.copy(alpha = 0f),
                TAIL_DEGREES / 360 to color,
                1f to color
            ),
            startAngle = 2f,
            sweepAngle = TAIL_DEGREES - 2f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(this.size.width - width, this.size.height - width),
            style = Stroke(width)
        )
        val radius = this.size.minDimension / 2 - inset
        val head = Math.toRadians(TAIL_DEGREES.toDouble())
        drawCircle(
            color = color,
            radius = inset,
            center = center + Offset(
                (radius * kotlin.math.cos(head)).toFloat(),
                (radius * kotlin.math.sin(head)).toFloat()
            )
        )
    }
}
