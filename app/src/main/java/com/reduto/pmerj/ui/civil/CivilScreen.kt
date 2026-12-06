package com.reduto.pmerj.ui.civil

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.R
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.BackHandler
import com.reduto.pmerj.data.SessionManager
import com.reduto.pmerj.data.NotificationService
import com.reduto.pmerj.data.NotificationRealtime
import com.reduto.pmerj.ui.notifications.NotificationScreen
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel

private val Navy = Color(0xFF050D19)
private val Panel = Color(0xFF101F35)
private val Blue = Color(0xFF007BFF)
private val Silver = Color(0xFFC0CCD9)

@Composable
fun CivilScreen(
    destinatarioId: String,
    onExit: () -> Unit
) {

    var selected by remember { mutableStateOf(0) }
    var module by remember { mutableStateOf("") }

    var denunciaDestino by remember {
        mutableStateOf<String?>(null)
    }

    var chatDestino by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(module) {
        if (module != "Procedimento") {
            denunciaDestino = null
            chatDestino = false
        }
    }

    BackHandler(module == "Procedimento") {
        module = "Notificações"
    }

    val context = LocalContext.current
    val notificationScope = rememberCoroutineScope()

    var notificacoesNaoLidas by remember(destinatarioId) {
        mutableStateOf(0L)
    }

    val notificationUpdates = remember(destinatarioId) {
        Channel<Unit>(Channel.CONFLATED)
    }

    LaunchedEffect(destinatarioId) {

        notificationUpdates.trySend(Unit)

        for (sinal in notificationUpdates) {

            val token =
                SessionManager.getCivilAccessToken(context)

            if (!token.isNullOrBlank()) {

                val result =
                    NotificationService.contarNaoLidas(token)

                if (result.success) {
                    notificacoesNaoLidas =
                        result.data ?: 0L
                }

            } else {
                notificacoesNaoLidas = 0L
            }
        }
    }

    LaunchedEffect(destinatarioId) {
        while (isActive) {
            delay(15000)
            notificationUpdates.trySend(Unit)
        }
    }

    DisposableEffect(destinatarioId) {

        val realtime = NotificationRealtime(
            scope = notificationScope,
            tokenProvider = {
                SessionManager.getCivilAccessToken(context)
            },
            destinatarioId = destinatarioId,
            onState = {},
            onNotification = {
                notificationUpdates.trySend(Unit)
            }
        )

        realtime.connect()

        onDispose {
            realtime.disconnect()
        }
    }

    BackHandler(module == "Notificações") {
        module = ""
    }


    Scaffold(
        containerColor = Navy,
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                listOf(
                    "Início" to Icons.Default.Home,
                    "Portal" to Icons.Default.Apps,
                    "Atendimento" to Icons.Default.Chat,
                    "Sobre" to Icons.Default.Info
                ).forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = {
                            selected = index
                            module = ""
                        },
                        icon = {
                            Icon(item.second, null)
                        },
                        label = {
                            Text(item.first, fontSize = 10.sp)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Blue,
                            indicatorColor = Blue,
                            unselectedIconColor = Silver,
                            unselectedTextColor = Silver
                        )
                    )
                }
            }
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.pmerj_logo),
                    contentDescription = "PMERJ",
                    modifier = Modifier.size(52.dp)
                )

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "PMERJ",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        "Portal do Cidadão",
                        color = Silver,
                        fontSize = 12.sp
                    )
                }

                IconButton(
                    onClick = {
                        module = "Notificações"
                    }
                ) {
                    BadgedBox(
                        badge = {
                            if (notificacoesNaoLidas > 0) {
                                Badge(
                                    containerColor = Color(0xFFE53935),
                                    contentColor = Color.White
                                ) {
                                    Text(
                                        if (notificacoesNaoLidas > 99)
                                            "99+"
                                        else
                                            notificacoesNaoLidas.toString()
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "Notificações",
                            tint = Silver
                        )
                    }
                }

                IconButton(onClick = onExit) {
                    Icon(
                        Icons.Default.ExitToApp,
                        contentDescription = "Sair do portal",
                        tint = Silver
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            if (module.isNotEmpty()) {

                TextButton(onClick = {
                    module = if (module == "Procedimento")
                        "Notificações"
                    else
                        ""
                }) {
                    Text("Voltar ao portal")
                }

                Text(
                    module,
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(16.dp))

                when (module) {

                    "Notificações" -> {
                        NotificationScreen(
                            destinatarioId = destinatarioId,
                            civil = true,
                            onOpenNotification = { aviso ->

                                val destino = aviso.referenciaId

                                if (
                                    !destino.isNullOrBlank() &&
                                    aviso.referenciaTipo in listOf(
                                        "denuncia",
                                        "denuncia_chat"
                                    )
                                ) {
                                    denunciaDestino = destino

                                    chatDestino =
                                        aviso.referenciaTipo == "denuncia_chat"

                                    module = "Procedimento"
                                }
                            }
                        )
                    }

                    "Denunciar policial" -> {
                        CivilDenunciaScreen(
                            onFinish = {
                                module = "Minhas denúncias"
                            }
                        )
                    }

                    "Minhas denúncias" -> {
                        CivilMinhasDenunciasScreen()
                    }

                    "Procedimento" -> {
                        CivilMinhasDenunciasScreen(
                            initialDenunciaId = denunciaDestino,
                            initialChat = chatDestino
                        )
                    }

                    else -> {
                        Text(
                            "Módulo em desenvolvimento.",
                            color = Silver
                        )
                    }
                }

            } else if (selected == 0 || selected == 1) {

                Text(
                    "Bem-vindo, cidadão.",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "Aproxime-se da corporação e acompanhe nossas atividades no Reduto Online.",
                    color = Silver,
                    fontSize = 14.sp
                )

                Spacer(Modifier.height(24.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Blue
                    )
                ) {
                    Column(Modifier.padding(22.dp)) {

                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            "Portal institucional",
                            color = Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            "Transparência, segurança e compromisso com a comunidade.",
                            color = Color.White,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(Modifier.height(26.dp))

                Text(
                    "Serviços ao cidadão",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CivilCard(
                        "Denunciar policial",
                        "Corregedoria",
                        Icons.Default.Report,
                        Modifier.weight(1f)
                    ) { module = "Denunciar policial" }

                    CivilCard(
                        "Minhas denúncias",
                        "Acompanhar protocolos",
                        Icons.Default.Assignment,
                        Modifier.weight(1f)
                    ) { module = "Minhas denúncias" }
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CivilCard(
                        "Notícias",
                        "Ações da corporação",
                        Icons.Default.Article,
                        Modifier.weight(1f)
                    ) { module = "Notícias" }

                    CivilCard(
                        "Comunicados",
                        "Informações públicas",
                        Icons.Default.Campaign,
                        Modifier.weight(1f)
                    ) { module = "Comunicados públicos" }
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CivilCard(
                        "Recrutamento",
                        "Faça parte da PMERJ",
                        Icons.Default.PersonAdd,
                        Modifier.weight(1f)
                    ) { module = "Recrutamento" }

                    CivilCard(
                        "Sobre a PMERJ",
                        "Conheça a instituição",
                        Icons.Default.Info,
                        Modifier.weight(1f)
                    ) { selected = 3 }
                }

            } else if (selected == 2) {

                Text(
                    "Central de atendimento",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "Acompanhe seus futuros atendimentos com a Corregedoria.",
                    color = Silver
                )

            } else {

                Text(
                    "Sobre a PMERJ",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(16.dp))

                Text(
                    "Polícia Militar do Estado do Rio de Janeiro — Reduto Online.",
                    color = Silver
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "Disciplina, honra e lealdade.",
                    color = Blue,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(24.dp))

                Text(
                    "Aplicativo destinado ao universo fictício de roleplay do Reduto Online, sem vínculo com órgãos públicos reais.",
                    color = Silver,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun CivilCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(146.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Panel
        )
    ) {
        Column(Modifier.padding(15.dp)) {

            Icon(
                icon,
                contentDescription = null,
                tint = Blue,
                modifier = Modifier.size(28.dp)
            )

            Spacer(Modifier.height(12.dp))

            Text(
                title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(5.dp))

            Text(
                subtitle,
                color = Silver,
                fontSize = 11.sp
            )
        }
    }
}
