package com.reduto.pmerj.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.ui.theme.Noir

@Composable
fun NoirLoadingRing(
    modifier: Modifier = Modifier,
    color: Color = Noir.Primary,
    size: Dp = 28.dp,
    strokeWidth: Dp = 2.dp,
    animated: Boolean = true
) {
    val clock = rememberNoirClock(
        infinite = true,
        enabled = animated
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics {
                progressBarRangeInfo =
                    ProgressBarRangeInfo.Indeterminate
            }
    ) {
        val rotation = if (animated) {
            NoirMotion.loop(
                time = clock.value,
                duration = 1000f,
                to = 360f
            )
        } else {
            0f
        }

        val stroke = strokeWidth.toPx()

        drawCircle(
            color = color.copy(alpha = 0.12f),
            radius = (this.size.minDimension - stroke) / 2f,
            style = Stroke(width = stroke)
        )

        drawArc(
            color = color,
            startAngle = rotation - 90f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = androidx.compose.ui.geometry.Size(
                this.size.width - stroke,
                this.size.height - stroke
            ),
            style = Stroke(
                width = stroke,
                cap = StrokeCap.Round
            )
        )
    }
}

@Composable
fun NoirLoadingDots(
    modifier: Modifier = Modifier,
    color: Color = Noir.Primary,
    animated: Boolean = true
) {
    val clock = rememberNoirClock(
        infinite = true,
        enabled = animated
    )

    Canvas(
        modifier = modifier
            .size(48.dp, 18.dp)
            .semantics {
                progressBarRangeInfo =
                    ProgressBarRangeInfo.Indeterminate
            }
    ) {
        repeat(3) { index ->

            val pulse = if (animated) {
                NoirMotion.pulse(
                    time = clock.value + index * 180f,
                    duration = 450f,
                    from = 0.30f,
                    to = 1f
                )
            } else {
                1f
            }

            drawCircle(
                color = color.copy(alpha = pulse),
                radius = 3.dp.toPx() * (0.8f + pulse * 0.2f),
                center = Offset(
                    x = size.width * (index + 1) / 4f,
                    y = size.height / 2f
                )
            )
        }
    }
}

@Composable
fun NoirLoadingLine(
    modifier: Modifier = Modifier,
    color: Color = Noir.Primary,
    animated: Boolean = true
) {
    val clock = rememberNoirClock(
        infinite = true,
        enabled = animated
    )

    Canvas(
        modifier = modifier
            .size(120.dp, 4.dp)
            .semantics {
                progressBarRangeInfo =
                    ProgressBarRangeInfo.Indeterminate
            }
    ) {
        val position = if (animated) {
            NoirMotion.pulse(
                time = clock.value,
                duration = 850f
            )
        } else {
            0.5f
        }

        val segment = size.width * 0.30f
        val start = (size.width - segment) * position

        drawLine(
            color = color.copy(alpha = 0.12f),
            start = Offset(0f, center.y),
            end = Offset(size.width, center.y),
            strokeWidth = size.height,
            cap = StrokeCap.Round
        )

        drawLine(
            color = color,
            start = Offset(start, center.y),
            end = Offset(start + segment, center.y),
            strokeWidth = size.height,
            cap = StrokeCap.Round
        )
    }
}
