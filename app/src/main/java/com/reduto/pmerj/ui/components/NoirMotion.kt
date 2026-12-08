package com.reduto.pmerj.ui.components

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive

object NoirMotion {

    const val FAST = 180f
    const val NORMAL = 350f
    const val SLOW = 650f
    const val CINEMATIC = 1300f

    fun tween(
        time: Float,
        duration: Float,
        from: Float = 0f,
        to: Float = 1f,
        delay: Float = 0f,
        easing: Easing = FastOutSlowInEasing
    ): Float {
        val fraction = ((time - delay) /
            duration.coerceAtLeast(1f))
            .coerceIn(0f, 1f)

        return from + (to - from) *
            easing.transform(fraction)
    }

    fun pulse(
        time: Float,
        duration: Float,
        from: Float = 0f,
        to: Float = 1f,
        easing: Easing = FastOutSlowInEasing
    ): Float {
        val safeDuration = duration.coerceAtLeast(1f)

        val phase = (time % (safeDuration * 2f)) /
            safeDuration

        val fraction = if (phase <= 1f) {
            phase
        } else {
            2f - phase
        }

        return from + (to - from) *
            easing.transform(fraction)
    }

    fun loop(
        time: Float,
        duration: Float,
        from: Float = 0f,
        to: Float = 1f,
        easing: Easing = LinearEasing
    ): Float {
        val safeDuration = duration.coerceAtLeast(1f)
        val fraction = (time % safeDuration) / safeDuration

        return from + (to - from) *
            easing.transform(fraction)
    }
}

@Composable
fun rememberNoirClock(
    duration: Float = NoirMotion.CINEMATIC,
    infinite: Boolean = false,
    enabled: Boolean = true
): State<Float> {

    val elapsed = remember(duration, infinite, enabled) {
        mutableStateOf(
            if (enabled) 0f else duration
        )
    }

    LaunchedEffect(duration, infinite, enabled) {

        if (!enabled) {
            elapsed.value = duration
            return@LaunchedEffect
        }

        val start = withFrameNanos { it }

        while (
            isActive &&
            (infinite || elapsed.value < duration)
        ) {
            withFrameNanos { frame ->

                val time =
                    (frame - start) / 1_000_000f

                elapsed.value = if (infinite) {
                    time
                } else {
                    time.coerceAtMost(duration)
                }
            }
        }
    }

    return elapsed
}

fun Modifier.noirEntrance(
    elapsed: Float,
    delay: Float = 0f,
    duration: Float = NoirMotion.SLOW,
    distance: Float = 16f
): Modifier = graphicsLayer {

    val progress = NoirMotion.tween(
        time = elapsed,
        duration = duration,
        delay = delay
    )

    alpha = progress
    translationY = ((1f - progress) * distance)
        .dp.toPx()
}

fun Modifier.noirScaleEntrance(
    elapsed: Float,
    delay: Float = 0f,
    duration: Float = NoirMotion.SLOW,
    initialScale: Float = 0.92f
): Modifier = graphicsLayer {

    val progress = NoirMotion.tween(
        time = elapsed,
        duration = duration,
        delay = delay
    )

    val scale = initialScale +
        (1f - initialScale) * progress

    scaleX = scale
    scaleY = scale
    alpha = progress
}
