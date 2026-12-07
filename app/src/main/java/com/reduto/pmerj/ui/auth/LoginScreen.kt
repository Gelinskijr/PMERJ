package com.reduto.pmerj.ui.auth

import com.reduto.pmerj.ui.theme.Noir
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.R
import com.reduto.pmerj.data.AuthService
import com.reduto.pmerj.ui.dashboard.DashboardScreen
import com.reduto.pmerj.data.Policial
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.reduto.pmerj.data.SessionRenewal
import com.reduto.pmerj.data.CivilAuthService
import com.reduto.pmerj.ui.civil.CivilScreen
import androidx.compose.ui.platform.LocalContext
import com.reduto.pmerj.data.SessionManager

private fun Modifier.noirEntrance(
    elapsed: Float,
    delay: Float,
    duration: Float = 550f,
    distance: Float = 16f
): Modifier = graphicsLayer {
    val fraction = ((elapsed - delay) / duration)
        .coerceIn(0f, 1f)

    val eased = FastOutSlowInEasing.transform(fraction)

    alpha = eased
    translationY = ((1f - eased) * distance).dp.toPx()
}

@Composable
fun LoginScreen() {

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var policial by remember { mutableStateOf<Policial?>(null) }
    var civil by remember { mutableStateOf(false) }
    var civilId by remember { mutableStateOf("") }
    var civilLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current.applicationContext
    var restoring by remember { mutableStateOf(true) }
    var loggingOut by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            val refresh = SessionManager.getRefreshToken(context)

            if (refresh != null) {
                val result = AuthService.restoreSession(refresh)

                val access = result.accessToken
                val renewed = result.refreshToken

                if (access != null && renewed != null) {
                    SessionManager.save(context, access, renewed)
                }

                if (result.success) {
                    policial = result.policial
                } else {
                    message = result.message
                }
            }
        } catch (e: Exception) {
            message = "Não foi possível recuperar a sessão."
        } finally {
            restoring = false
        }
    }


    LaunchedEffect(policial?.id, civil, civilId, loggingOut) {
        if (loggingOut) return@LaunchedEffect

        val policeId = policial?.id
        val citizenId = civilId

        while (isActive) {
            if (civil && citizenId.isNotBlank()) {
                SessionRenewal.renewCivil(context)
            } else if (policeId != null) {
                val result = SessionRenewal.renewPolice(context)

                if (result?.success == true &&
                    result.policial?.id == policeId &&
                    !loggingOut
                ) {
                    policial = result.policial
                }
            } else {
                break
            }

            delay(30000L)
        }
    }

    val blue = Noir.Primary
    val silver = Noir.Secondary

    if (restoring || loggingOut) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Noir.Background),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = blue)
                Spacer(Modifier.height(16.dp))
                Text(
                    if (loggingOut)
                        "Encerrando sessão..."
                    else
                        "Verificando sessão...",
                    color = silver
                )
            }
        }
        return
    }

    if (civil && civilId.isNotBlank()) {
        CivilScreen(
            destinatarioId = civilId,
            onExit = {
                civil = false
                civilId = ""
                message = ""
            }
        )
        return
    }

    if (policial != null) {
        DashboardScreen(
            policial = policial!!,
            onLogout = {
                loggingOut = true
                scope.launch {
                    try {
                        val token = SessionManager.getAccessToken(context)
                        val revoked = token != null && AuthService.logout(token)
                        message = if (revoked) "" else
                            "Sessão local encerrada. Revogação remota não confirmada."
                    } finally {
                        SessionManager.clear(context)
                        policial = null
                        password = ""
                        loggingOut = false
                    }
                }
            }
        )
        return
    }

    var entrance by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }

        while (entrance < 1300f) {
            withFrameNanos { frame ->
                entrance = ((frame - start) / 1_000_000f)
                    .coerceAtMost(1300f)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Noir.Background)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)

    ) {
        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .noirEntrance(entrance, 0f, 750f, 12f)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.radialGradient(
                        listOf(Noir.Elevated, Noir.Background)
                    )
                )
                .border(1.dp, Noir.Border, RoundedCornerShape(24.dp))
        ) {
            Image(
                painter = painterResource(R.drawable.pmerj_logo),
                contentDescription = "Brasão PMERJ",
                modifier = Modifier
                    .size(138.dp)
                    .align(Alignment.Center)
            )
        }

        Spacer(Modifier.height(18.dp))

        Text(
            "IDENTIDADE FUNCIONAL",
            modifier = Modifier.noirEntrance(
                entrance, 120f, 600f
            ),
            color = Noir.Secondary,
            fontSize = 10.sp,
            letterSpacing = 2.sp
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "Acesso institucional.",
            modifier = Modifier.noirEntrance(
                entrance, 220f, 600f
            ),
            fontSize = 30.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-1).sp,
            color = Noir.Primary
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "Entre na sua central operacional.",
            modifier = Modifier.noirEntrance(
                entrance, 270f, 550f
            ),
            color = Noir.Secondary,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("E-mail") },
            leadingIcon = {
                Icon(Icons.Default.Person, null)
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Noir.Elevated,
                unfocusedContainerColor = Noir.Surface,
                focusedBorderColor = Noir.Secondary,
                unfocusedBorderColor = Noir.Border
            ),
            modifier = Modifier
                .fillMaxWidth()
                .noirEntrance(entrance, 340f)
        )

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Senha de acesso") },
            leadingIcon = {
                Icon(Icons.Default.Lock, null)
            },
            trailingIcon = {
                IconButton(
                    onClick = { visible = !visible }
                ) {
                    Icon(
                        if (visible)
                            Icons.Default.VisibilityOff
                        else
                            Icons.Default.Visibility,
                        contentDescription = "Exibir ou ocultar senha"
                    )
                }
            },
            visualTransformation =
                if (visible)
                    VisualTransformation.None
                else
                    PasswordVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Noir.Elevated,
                unfocusedContainerColor = Noir.Surface,
                focusedBorderColor = Noir.Secondary,
                unfocusedBorderColor = Noir.Border
            ),
            modifier = Modifier
                .fillMaxWidth()
                .noirEntrance(entrance, 440f)
        )

        Spacer(Modifier.height(18.dp))

        Button(
            onClick = {
                if (email.isBlank() || password.isBlank()) {
                    message = "Preencha todos os campos."
                } else {
                    loading = true
                    message = ""

                    scope.launch {
                        try {
                            val result = AuthService.login(email, password)

                            if (result.success) {
                                val access = result.accessToken
                                val refresh = result.refreshToken

                                if (access != null && refresh != null) {
                                    SessionManager.save(
                                        context,
                                        access,
                                        refresh
                                    )
                                }

                                policial = result.policial
                                password = ""
                                message = "Acesso autorizado."
                            } else {
                                message = result.message
                            }
                        } catch (e: Exception) {
                            message = "Não foi possível salvar a sessão."
                        } finally {
                            loading = false
                        }
                    }
                }
            },
            enabled = !loading && !civilLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = Noir.Primary,
                contentColor = Noir.Background
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .noirEntrance(entrance, 540f)
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Noir.Background,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(12.dp))
                Text("AUTENTICANDO...")
            } else {
                Text(
                    text = "Acessar plataforma",
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                )
            }
        }


        Spacer(Modifier.height(18.dp))

        Text(
            text = "PORTAL DO CIDADÃO",
            modifier = Modifier.noirEntrance(
                entrance, 640f
            ),
            color = silver,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                civilLoading = true
                message = ""

                scope.launch {
                    try {
                        val saved =
                            SessionManager.getCivilRefreshToken(context)

                        val result = if (saved != null) {
                            CivilAuthService.restoreSession(saved)
                        } else {
                            CivilAuthService.login()
                        }

                        val access = result.accessToken
                        val refresh = result.refreshToken

                        if (result.success &&
                            access != null &&
                            refresh != null &&
                            !result.id.isNullOrBlank()
                        ) {
                            SessionManager.saveCivil(
                                context,
                                access,
                                refresh
                            )

                            email = ""
                            password = ""
                            civilId = result.id.orEmpty()
                            civil = true
                        } else {
                            message = result.message
                        }

                    } catch (e: Exception) {
                        message = "Não foi possível acessar o portal."
                    } finally {
                        civilLoading = false
                    }
                }
            },
            enabled = !loading && !civilLoading,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .noirEntrance(entrance, 640f)
        ) {
            if (civilLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = blue,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text("CONECTANDO...")
            } else {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    tint = blue
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Entrar como cidadão",
                    color = blue,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (message.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = message,
                color = silver,
                fontSize = 12.sp
            )
        }

        Spacer(Modifier.height(20.dp))

        HorizontalDivider(
            modifier = Modifier.noirEntrance(
                entrance, 780f, 520f
            ),
            color = Noir.Border
        )

        Spacer(Modifier.height(20.dp))

        Text(
            text = "PMERJ / VERSÃO 1.0.0",
            modifier = Modifier.noirEntrance(
                entrance, 780f, 520f
            ),
            fontSize = 10.sp,
            letterSpacing = 1.5.sp,
            color = Noir.Secondary
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = "Ambiente fictício de roleplay.",
            modifier = Modifier.noirEntrance(
                entrance, 780f, 520f
            ),
            fontSize = 10.sp,
            color = Noir.Secondary
        )

        Spacer(Modifier.height(18.dp))
    }
}
