package com.reduto.pmerj

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.ui.auth.LoginScreen
import com.reduto.pmerj.ui.theme.Noir
import com.reduto.pmerj.ui.theme.NoirTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            NoirTheme {
                PMERJApp()
            }
        }
    }
}

private fun noirTween(
    time: Float,
    duration: Float,
    from: Float = 0f,
    to: Float = 1f,
    delay: Float = 0f,
    easing: Easing = FastOutSlowInEasing
): Float {
    val fraction = ((time - delay) / duration)
        .coerceIn(0f, 1f)
    return from + (to - from) * easing.transform(fraction)
}

private fun noirPulse(
    time: Float,
    duration: Float,
    from: Float,
    to: Float
): Float {
    val phase = (time % (duration * 2f)) / duration
    val fraction = if (phase <= 1f) phase else 2f - phase
    return from + (to - from) *
        FastOutSlowInEasing.transform(fraction)
}

@Composable
fun PMERJApp() {
    var elapsed by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }

        while (elapsed < 3850f) {
            withFrameNanos { frame ->
                elapsed = ((frame - start) / 1_000_000f)
                    .coerceAtMost(3850f)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (elapsed >= 3200f) {
            LoginScreen()
        }

        if (elapsed < 3850f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = noirTween(
                            elapsed, 650f,
                            from = 1f,
                            to = 0f,
                            delay = 3200f
                        )
                    }
            ) {
                SplashScreen(elapsed)
            }
        }
    }
}

@Composable
fun SplashScreen(elapsed: Float) {
    val opacity = noirTween(elapsed, 1100f)
    val scale = noirTween(elapsed, 1800f, 0.88f, 1f)
    val progress = noirTween(
        elapsed, 2650f,
        delay = 350f,
        easing = LinearEasing
    )
    val textOpacity = noirTween(
        elapsed, 900f, delay = 500f
    )
    val crestBlur = noirTween(
        elapsed, 1400f, 12f, 0f
    )
    val textOffset = noirTween(
        elapsed, 1000f, 18f, 0f,
        delay = 500f
    )
    val headerOpacity = noirTween(elapsed, 800f)

    val glow = noirPulse(
        elapsed, 1600f, 0.15f, 0.40f
    )
    val pulse = noirPulse(
        elapsed, 900f, 0.4f, 1f
    )
    val shimmer = -0.4f +
        ((elapsed % 1400f) / 1400f) * 1.8f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(
                        Color(0xFF242428),
                        Noir.Background,
                        Color.Black
                    )
                )
            )
            .systemBarsPadding()
            .padding(28.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(headerOpacity),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .alpha(pulse)
                    .clip(RoundedCornerShape(50))
                    .background(Noir.Primary)
            )

            Spacer(Modifier.width(8.dp))

            Text(
                "PMERJ",
                color = Noir.Secondary,
                fontSize = 10.sp,
                letterSpacing = 3.sp
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(175.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(opacity)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = glow * 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Image(
                    painter = painterResource(R.drawable.pmerj_logo),
                    contentDescription = "Brasão PMERJ",
                    modifier = Modifier
                        .size(175.dp)
                        .scale(scale)
                        .alpha(opacity)
                        .blur(crestBlur.dp)
                )
            }

            Spacer(Modifier.height(26.dp))

            Column(
                modifier = Modifier
                    .alpha(textOpacity)
                    .graphicsLayer {
                        translationY = textOffset.dp.toPx()
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "PMERJ",
                    color = Noir.Primary,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 9.sp
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    "GESTÃO POLICIAL INTEGRADA",
                    color = Noir.Secondary,
                    fontSize = 9.sp,
                    letterSpacing = 2.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .alpha(textOpacity)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "INICIALIZANDO",
                    color = Noir.Secondary,
                    fontSize = 9.sp,
                    letterSpacing = 2.sp
                )

                Text(
                    "${(progress * 100).toInt()}%",
                    color = Noir.Primary,
                    fontSize = 11.sp
                )
            }

            Spacer(Modifier.height(12.dp))

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Noir.Border)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Noir.Primary.copy(alpha = 0.75f),
                                    Color.White,
                                    Noir.Primary.copy(alpha = 0.75f)
                                ),
                                start = Offset(
                                    shimmer * 800f - 180f, 0f
                                ),
                                end = Offset(
                                    shimmer * 800f + 180f, 0f
                                )
                            )
                        )
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "DISCIPLINA / HONRA / LEALDADE",
                color = Noir.Muted,
                fontSize = 9.sp,
                letterSpacing = 1.5.sp
            )
        }
    }
}
