package com.reduto.pmerj.ui.components

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.reduto.pmerj.ui.theme.Noir

@Composable
fun Modifier.noirGlow(
    color: Color = Noir.Primary,
    intensity: Float = 0.12f,
    duration: Float = 1800f,
    animated: Boolean = true
): Modifier {

    val clock = rememberNoirClock(
        infinite = true,
        enabled = animated
    )

    return this.drawBehind {

        val strength = if (animated) {
            NoirMotion.pulse(
                time = clock.value,
                duration = duration,
                from = intensity * 0.35f,
                to = intensity
            )
        } else {
            intensity
        }

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(
                        alpha = strength.coerceIn(0f, 1f)
                    ),
                    Color.Transparent
                ),
                center = center,
                radius = size.maxDimension
                    .coerceAtLeast(1f) * 0.65f
            )
        )
    }
}

@Composable
fun Modifier.noirBreathing(
    minScale: Float = 0.98f,
    maxScale: Float = 1.02f,
    duration: Float = 2000f,
    animated: Boolean = true
): Modifier {

    val clock = rememberNoirClock(
        infinite = true,
        enabled = animated
    )

    return this.graphicsLayer {

        val scale = if (animated) {
            NoirMotion.pulse(
                time = clock.value,
                duration = duration,
                from = minScale,
                to = maxScale
            )
        } else {
            1f
        }

        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun Modifier.noirPulseAlpha(
    minAlpha: Float = 0.45f,
    maxAlpha: Float = 1f,
    duration: Float = 1000f,
    animated: Boolean = true
): Modifier {

    val clock = rememberNoirClock(
        infinite = true,
        enabled = animated
    )

    return this.graphicsLayer {

        alpha = if (animated) {
            NoirMotion.pulse(
                time = clock.value,
                duration = duration,
                from = minAlpha,
                to = maxAlpha
            ).coerceIn(0f, 1f)
        } else {
            1f
        }
    }
}
