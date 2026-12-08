package com.reduto.pmerj.ui.components

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

@Composable
fun Modifier.noirPress(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
    animated: Boolean = true,
    haptic: Boolean = true
): Modifier {

    val pressed by interactionSource.collectIsPressedAsState()
    val feedback = LocalHapticFeedback.current

    var scale by remember {
        mutableStateOf(1f)
    }

    LaunchedEffect(pressed, animated, pressedScale) {

        val target = if (pressed && animated) {
            pressedScale.coerceIn(0.8f, 1f)
        } else {
            1f
        }

        if (!animated) {
            scale = 1f
            return@LaunchedEffect
        }

        val initial = scale

        if (initial == target) {
            return@LaunchedEffect
        }

        val duration = if (pressed) 100f else 180f
        val start = withFrameNanos { it }

        var elapsed = 0f

        while (elapsed < duration) {
            withFrameNanos { frame ->

                elapsed = ((frame - start) / 1_000_000f)
                    .coerceAtMost(duration)

                scale = NoirMotion.tween(
                    time = elapsed,
                    duration = duration,
                    from = initial,
                    to = target
                )
            }
        }

        scale = target
    }

    LaunchedEffect(pressed) {
        if (pressed && haptic) {
            feedback.performHapticFeedback(
                HapticFeedbackType.TextHandleMove
            )
        }
    }

    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
