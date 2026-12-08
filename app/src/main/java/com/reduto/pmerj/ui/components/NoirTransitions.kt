package com.reduto.pmerj.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

enum class NoirTransition {
    FADE,
    SLIDE_UP,
    SLIDE_LEFT,
    SCALE
}

@Composable
fun NoirAnimatedScreen(
    screenKey: Any,
    modifier: Modifier = Modifier,
    transition: NoirTransition = NoirTransition.SLIDE_UP,
    duration: Float = 450f,
    animated: Boolean = true,
    content: @Composable () -> Unit
) {
    key(screenKey) {

        val clock = rememberNoirClock(
            duration = duration,
            enabled = animated
        )

        Box(
            modifier = modifier.graphicsLayer {

                val progress = if (animated) {
                    NoirMotion.tween(
                        time = clock.value,
                        duration = duration
                    )
                } else {
                    1f
                }

                alpha = progress

                when (transition) {

                    NoirTransition.FADE -> {
                        translationX = 0f
                        translationY = 0f
                        scaleX = 1f
                        scaleY = 1f
                    }

                    NoirTransition.SLIDE_UP -> {
                        translationY =
                            ((1f - progress) * 24f)
                                .dp.toPx()
                    }

                    NoirTransition.SLIDE_LEFT -> {
                        translationX =
                            ((1f - progress) * 32f)
                                .dp.toPx()
                    }

                    NoirTransition.SCALE -> {
                        val scale =
                            0.96f + 0.04f * progress

                        scaleX = scale
                        scaleY = scale
                    }
                }
            }
        ) {
            content()
        }
    }
}
