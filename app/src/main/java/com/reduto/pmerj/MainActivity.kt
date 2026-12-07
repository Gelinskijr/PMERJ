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
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Noir.Primary)
            )

            Spacer(Modifier.width(8.dp))

            Text(
                "REDUTO ONLINE",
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
            Image(
                painter = painterResource(R.drawable.pmerj_logo),
                contentDescription = "Brasão PMERJ",
                modifier = Modifier
                    .size(175.dp)
                    .scale(scale.value)
                    .alpha(opacity.value)
            )

            Spacer(Modifier.height(26.dp))

            Column(
                modifier = Modifier.alpha(textOpacity.value),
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
                        .background(Noir.Primary)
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
