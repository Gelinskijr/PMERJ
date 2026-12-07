package com.reduto.pmerj

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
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
import kotlinx.coroutines.delay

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

@Composable
fun PMERJApp() {
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(3200)
        loading = false
    }

    Crossfade(
        targetState = loading,
        animationSpec = tween(650),
        label = "NoirTransition"
    ) { splash ->
        if (splash) SplashScreen()
        else LoginScreen()
    }
}

@Composable
fun SplashScreen() {
    val opacity = remember { Animatable(0f) }
    val scale = remember { Animatable(0.88f) }
    val progress = remember { Animatable(0f) }
    val textOpacity = remember { Animatable(0f) }
    val crestBlur = remember { Animatable(12f) }
    val textOffset = remember { Animatable(18f) }
    val headerOpacity = remember { Animatable(0f) }

    val motion = rememberInfiniteTransition(
        label = "NoirMotion"
    )

    val glow by motion.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.40f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AmbientGlow"
    )

    val pulse by motion.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "StatusPulse"
    )

    val shimmer by motion.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "LoadingShimmer"
    )

    LaunchedEffect(Unit) {
        crestBlur.animateTo(
            0f,
            tween(1400, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(Unit) {
        delay(500)
        textOffset.animateTo(
            0f,
            tween(1000, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(Unit) {
        headerOpacity.animateTo(1f, tween(800))
    }

    LaunchedEffect(Unit) {
        opacity.animateTo(1f, tween(1100))
    }

    LaunchedEffect(Unit) {
        scale.animateTo(
            1f,
            tween(1800, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(Unit) {
        delay(500)
        textOpacity.animateTo(1f, tween(900))
    }

    LaunchedEffect(Unit) {
        delay(350)
        progress.animateTo(
            1f,
            tween(2650, easing = LinearEasing)
        )
    }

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
                .alpha(headerOpacity.value),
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
                        .alpha(opacity.value)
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
                        .scale(scale.value)
                        .alpha(opacity.value)
                        .blur(crestBlur.value.dp)
                )
            }

            Spacer(Modifier.height(26.dp))

            Column(
                modifier = Modifier
                    .alpha(textOpacity.value)
                    .graphicsLayer {
                        translationY = textOffset.value.dp.toPx()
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
                .alpha(textOpacity.value)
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
                    "${(progress.value * 100).toInt()}%",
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
                        .fillMaxWidth(progress.value)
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
