package com.reduto.pmerj.ui.auth

import androidx.compose.foundation.Image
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
import com.reduto.pmerj.data.CivilAuthService
import com.reduto.pmerj.ui.civil.CivilScreen
import androidx.compose.ui.platform.LocalContext
import com.reduto.pmerj.data.SessionManager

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

    val blue = Color(0xFF007BFF)
    val silver = Color(0xFFC0CCD9)

    if (restoring || loggingOut) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF050D19)),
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF102B50),
                        Color(0xFF050D19),
                        Color(0xFF050D19)
                    )
                )
            )
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(Modifier.height(32.dp))

        Image(
            painter = painterResource(R.drawable.pmerj_logo),
            contentDescription = "Brasão PMERJ",
            modifier = Modifier.size(160.dp)
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = "PMERJ",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 5.sp,
            color = Color.White
        )

        Text(
            text = "SISTEMA INTEGRADO DE GESTÃO POLICIAL",
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            color = silver,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(40.dp))

        Text(
            text = "Acesso Institucional",
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Informe suas credenciais para continuar.",
            fontSize = 13.sp,
            color = silver,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("E-mail") },
            leadingIcon = {
                Icon(Icons.Default.Person, null)
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(14.dp))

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
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(24.dp))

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
                containerColor = blue,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(12.dp))
                Text("AUTENTICANDO...")
            } else {
                Text(
                    text = "ACESSAR SISTEMA",
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }


        Spacer(Modifier.height(24.dp))

        Text(
            text = "Não faz parte da corporação?",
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
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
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
                    "ENTRAR COMO CIVIL",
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

        Spacer(Modifier.height(40.dp))

        HorizontalDivider(
            color = Color(0xFF20334D)
        )

        Spacer(Modifier.height(20.dp))

        Text(
            text = "AMBIENTE DE ACESSO RESTRITO",
            fontSize = 10.sp,
            letterSpacing = 1.5.sp,
            color = silver
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Reduto Online",
            fontSize = 11.sp,
            color = Color.Gray
        )

        Text(
            text = "Versão 1.0.0",
            fontSize = 10.sp,
            color = Color.Gray
        )

        Spacer(Modifier.height(24.dp))
    }
}
