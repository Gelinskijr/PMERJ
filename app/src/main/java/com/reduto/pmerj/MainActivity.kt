package com.reduto.pmerj

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.ui.auth.LoginScreen
import kotlinx.coroutines.delay

private val Navy = Color(0xFF050D19)
private val Blue = Color(0xFF007BFF)
private val Silver = Color(0xFFC0CCD9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Blue,
                    background = Navy,
                    surface = Navy,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                PMERJApp()
            }
        }
    }
}

@Composable
fun PMERJApp() {
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(3500)
        loading = false
    }

    Crossfade(
        targetState = loading,
        animationSpec = tween(600),
        label = "screen"
    ) { splash ->
        if (splash) {
            SplashScreen()
        } else {
            LoginScreen()
        }
    }
}

@Composable
fun SplashScreen() {
    val opacity = remember { Animatable(0f) }
    val scale = remember { Animatable(0.75f) }

    LaunchedEffect(Unit) {
        opacity.animateTo(1f, tween(900))
    }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, tween(1200))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(
                        Color(0xFF123E70),
                        Navy,
                        Color.Black
                    )
                )
            )
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .alpha(opacity.value)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.pmerj_logo),
                contentDescription = "Brasão PMERJ",
                modifier = Modifier
                    .size(210.dp)
                    .scale(scale.value)
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "PMERJ",
                color = Color.White,
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 5.sp
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "SISTEMA INTEGRADO DE GESTÃO POLICIAL",
                color = Silver,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Reduto Online",
                color = Blue,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(40.dp))

            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = Blue,
                strokeWidth = 2.dp
            )

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Inicializando sistema...",
                color = Silver,
                fontSize = 12.sp
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "DISCIPLINA • HONRA • LEALDADE",
                color = Silver,
                fontSize = 10.sp,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "VERSÃO 1.0.0",
                color = Color.Gray,
                fontSize = 10.sp
            )
        }
    }
}
