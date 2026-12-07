package com.reduto.pmerj.ui.dashboard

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
import com.reduto.pmerj.data.Policial
import com.reduto.pmerj.data.PermissionService
import com.reduto.pmerj.data.SessionManager
import com.reduto.pmerj.data.NotificationService
import com.reduto.pmerj.data.NotificationRealtime
import com.reduto.pmerj.ui.notifications.NotificationScreen
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import com.reduto.pmerj.ui.admin.*
import com.reduto.pmerj.ui.promotions.*
import com.reduto.pmerj.ui.service.*
import com.reduto.pmerj.ui.occurrences.*
import com.reduto.pmerj.ui.academy.AcademyNavigation
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.BackHandler

private val Navy = Color(0xFF050D19)
private val Panel = Color(0xFF101F35)
private val Blue = Color(0xFF007BFF)
private val Silver = Color(0xFFC0CCD9)

@Composable
fun DashboardScreen(
    policial: Policial,
    onLogout: () -> Unit
) {
    var selected by remember { mutableStateOf(0) }
    var module by remember { mutableStateOf("") }

    var ocorrenciaDestino by remember {
        mutableStateOf<String?>(null)
    }

    val academiaAberta = module == "Academia"

    val ocorrenciaAberta =
        module == "ocorrencias_detalhe"

    var denunciaDestino by remember {
        mutableStateOf<String?>(null)
    }

    var chatDestino by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(module) {
        if (module != "notificacao_corregedoria") {
            denunciaDestino = null
            chatDestino = false
        }
    }

    val context = LocalContext.current
    val notificationScope = rememberCoroutineScope()

    var notificacoesNaoLidas by remember(policial.id) {
        mutableStateOf(0L)
    }

    val notificationUpdates = remember(policial.id) {
        Channel<Unit>(Channel.CONFLATED)
    }

    LaunchedEffect(policial.id) {

        notificationUpdates.trySend(Unit)

        for (sinal in notificationUpdates) {

            val token = SessionManager.getAccessToken(context)

            if (!token.isNullOrBlank()) {

                val result =
                    NotificationService.contarNaoLidas(token)

                notificacoesNaoLidas =
                    if (result.success)
                        result.data ?: 0L
                    else
                        0L

            } else {
                notificacoesNaoLidas = 0L
            }
        }
    }

    LaunchedEffect(policial.id) {
        while (isActive) {
            delay(15000)
            notificationUpdates.trySend(Unit)
        }
    }

    DisposableEffect(policial.id) {

        val realtime = NotificationRealtime(
            scope = notificationScope,
            tokenProvider = {
                SessionManager.getAccessToken(context)
            },
            destinatarioId = policial.id,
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


    var allowed by remember(policial.id) {
        mutableStateOf<Set<String>>(emptySet())
    }

    var permissionError by remember {
        mutableStateOf("")
    }

    var permissionReload by remember {
        mutableStateOf(0)
    }

    LaunchedEffect(policial.id, permissionReload, module, selected) {
        allowed = emptySet()
        permissionError = ""

        val token = SessionManager.getAccessToken(context)

        if (!token.isNullOrBlank()) {
            val result = PermissionService.minhasPermissoes(token)

            if (result.success) {
                allowed = result.data.orEmpty()
                    .filter { it.permitido == true }
                    .map { it.codigo }
                    .toSet()
            } else {
                permissionError = result.message
            }
        } else {
            permissionError = "Sessao expirada."
        }
    }

    fun voltarModulo() {
        module = when {
            module == "ocorrencias_detalhe" -> {
                ocorrenciaDestino = null
                "Ocorrencias"
            }

            module.startsWith("servico_") -> {
                "Servico"
            }

            module.startsWith("promocoes_") -> {
                "Promocoes"
            }

            module.startsWith("admin_contas_") -> {
                "admin_contas"
            }

            module.startsWith("admin_") -> {
                "Comando-Geral"
            }

            else -> ""
        }
    }

    BackHandler(
        enabled = module.isNotEmpty() &&
            !ocorrenciaAberta && !academiaAberta
    ) {
        voltarModulo()
    }

    Scaffold(
        modifier = Modifier.systemBarsPadding(),
        containerColor = Navy,
        bottomBar = {
            if (!ocorrenciaAberta && !academiaAberta) {
            NavigationBar(
                containerColor = Panel
            ) {
                val labels = listOf(
                    "Inicio", "Modulos", "Avisos", "Perfil"
                )

                val icons = listOf(
                    Icons.Default.Home,
                    Icons.Default.GridView,
                    Icons.Default.Notifications,
                    Icons.Default.Person
                )

                labels.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = {
                            selected = index
                            module = ""
                        },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (index == 2 && notificacoesNaoLidas > 0) {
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
                                Icon(icons[index], label)
                            }
                        },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Blue,
                            selectedTextColor = Blue,
                            indicatorColor = Color(0xFF17395F),
                            unselectedIconColor = Silver,
                            unselectedTextColor = Silver
                        )
                    )
                }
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
                    painterResource(R.drawable.pmerj_logo),
                    contentDescription = "Brasao PMERJ",
                    modifier = Modifier.size(58.dp)
                )

                Spacer(Modifier.width(14.dp))

                Column(Modifier.weight(1f)) {
                    Text(
                        "PMERJ",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                        color = Color.White
                    )

                    Text(
                        "Reduto Online",
                        color = Silver,
                        fontSize = 12.sp
                    )
                }

                IconButton(
                    enabled = !ocorrenciaAberta && !academiaAberta,
                    onClick = {
                        selected = 2
                        module = ""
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
                            "Avisos",
                            tint = Silver
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = Panel)
            Spacer(Modifier.height(24.dp))

            if (module.isNotEmpty()) {

                if (module !in listOf(
                    "admin_efetivo",
                    "Efetivo",
                    "admin_contas_vinculadas",
                    "admin_contas_arquivadas",
                    "admin_contas_incompletas",
                    "ocorrencias_detalhe",
                    "Academia"
                )) {
                    TextButton(onClick = { voltarModulo() }) {
                        Icon(Icons.Default.ArrowBack, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Voltar")
                    }
                }

                when (module) {
                    "Academia" -> AcademyNavigation(policial) { module = "" }


                    "Ocorrencias" -> {
                        OccurrenceScreen(
                            onOpenOccurrence = { id ->
                                ocorrenciaDestino = id
                                module = "ocorrencias_detalhe"
                            }
                        )
                    }

                    "ocorrencias_detalhe" -> {
                        val id = ocorrenciaDestino

                        if (id != null) {
                            OccurrenceDetailScreen(
                                ocorrenciaId = id,
                                onBack = { voltarModulo() }
                            )
                        } else {
                            Text(
                                "Ocorrência indisponível.",
                                color = Silver
                            )

                            TextButton(
                                onClick = { voltarModulo() }
                            ) {
                                Text("Voltar ao mural")
                            }
                        }
                    }


                    "Servico" -> {
                        ServiceScreen(
                            policial = policial,
                            onNavigate = { module = it }
                        )
                    }

                    "servico_historico",
                    "notificacao_servico" -> {
                        ServiceHistoryScreen(
                            onBack = { voltarModulo() }
                        )
                    }

                    "servico_efetivo" -> {
                        ActiveServiceScreen(
                            onBack = { voltarModulo() }
                        )
                    }

                    "servico_ranking" -> {
                        ServiceRankingScreen(
                            policial = policial,
                            onBack = { voltarModulo() }
                        )
                    }

                    "servico_admin" -> {
                        ServiceAdminScreen(
                            onBack = { voltarModulo() }
                        )
                    }

                    "servico_config" -> {
                        ServiceConfigScreen(
                            onBack = { voltarModulo() }
                        )
                    }


                    "Promocoes" -> {
                        PromotionScreen(
                            policial = policial,
                            onNavigate = { module = it }
                        )
                    }

                    "promocoes_promover" -> {
                        ChangeRankScreen(
                            policial = policial,
                            promocao = true,
                            onBack = { voltarModulo() }
                        )
                    }

                    "promocoes_rebaixar" -> {
                        ChangeRankScreen(
                            policial = policial,
                            promocao = false,
                            onBack = { voltarModulo() }
                        )
                    }

                    "promocoes_historico" -> {
                        PromotionHistoryScreen(
                            policial = policial,
                            pessoal = false,
                            onBack = { voltarModulo() }
                        )
                    }

                    "promocoes_pessoal",
                    "notificacao_promocao" -> {
                        PromotionHistoryScreen(
                            policial = policial,
                            pessoal = true,
                            onBack = { voltarModulo() }
                        )
                    }

                    "promocoes_hierarquia" -> {
                        RankHierarchyScreen(
                            policial = policial,
                            onBack = { voltarModulo() }
                        )
                    }

                    "Comando-Geral" -> {
                        AdminScreen(
                            policial = policial,
                            onNavigate = { module = it }
                        )
                    }

                    "admin_efetivo", "Efetivo" -> {
                        EfetivoScreen(onExit = { voltarModulo() })
                    }

                    "admin_contas" -> {
                        AccountManagementScreen(
                            onNavigate = { module = it }
                        )
                    }

                    "admin_contas_vinculadas" -> {
                        LinkedAccountsScreen(
                            policialAtualId = policial.id,
                            onBack = { voltarModulo() }
                        )
                    }

                    "admin_contas_arquivadas" -> {
                        ArchivedAccountsScreen(
                            onBack = { voltarModulo() }
                        )
                    }

                    "admin_contas_incompletas" -> {
                        IncompleteAccountsScreen(
                            onBack = { voltarModulo() }
                        )
                    }

                    "admin_patentes" -> {
                        RankPermissionScreen()
                    }

                    "admin_individual" -> {
                        OfficerPermissionScreen()
                    }

                    "admin_auditoria" -> {
                        AuditScreen()
                    }

                    "admin_corregedoria" -> {
                        CorregedoriaScreen(policial)
                    }

                    "notificacao_corregedoria" -> {
                        CorregedoriaScreen(
                            policial = policial,
                            initialDenunciaId = denunciaDestino,
                            initialChat = chatDestino
                        )
                    }

                    else -> {
                        Text(
                            module,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Spacer(Modifier.height(16.dp))

                        Text(
                            "Modulo em desenvolvimento.",
                            color = Silver
                        )
                    }
                }

            } else if (selected == 0 || selected == 1) {

                if (selected == 0) {

                    Text(
                        "BEM-VINDO AO SISTEMA",
                        fontSize = 11.sp,
                        letterSpacing = 2.sp,
                        color = Silver
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        policial.patente + " " + policial.nome,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Text(
                        policial.divisao,
                        color = Blue,
                        fontSize = 14.sp
                    )

                    Spacer(Modifier.height(24.dp))

                    Card(
                        onClick = { selected = 3 },
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF102B50)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Badge,
                                null,
                                tint = Blue,
                                modifier = Modifier.size(36.dp)
                            )

                            Spacer(Modifier.width(16.dp))

                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Identidade funcional",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    policial.matricula,
                                    color = Silver,
                                    fontSize = 12.sp
                                )
                            }

                            Text(
                                "ATIVO",
                                color = Color(0xFF42D392),
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(28.dp))
                }

                Text(
                    "Central operacional",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(16.dp))

                val modules = mutableListOf(
                    "Efetivo" to Icons.Default.Groups,
                    "Servico" to Icons.Default.AccessTime,
                    "Ocorrencias" to Icons.Default.Assignment,
                    "Promocoes" to Icons.Default.MilitaryTech,
                    "Academia" to Icons.Default.School,
                    "Comunicados" to Icons.Default.Campaign,
                    "Regulamentos" to Icons.Default.MenuBook
                )

                if (
                    "ocorrencias.ver" !in allowed &&
                    "ocorrencias.registrar" !in allowed
                ) {
                    modules.removeAll {
                        it.first == "Ocorrencias"
                    }
                }

                if ("academia.ver" !in allowed) {
                    modules.removeAll { it.first == "Academia" }
                }

                if ("efetivo.ver" !in allowed) {
                    modules.removeAll { it.first == "Efetivo" }
                }

                if (permissionError.isNotEmpty()) {
                    Text(permissionError, color = Silver)

                    TextButton(onClick = { permissionReload++ }) {
                        Text("Atualizar autorizacoes", color = Blue)
                    }
                }

                if (allowed.any {
                    it in setOf(
                        "efetivo.ver",
                        "permissoes.gerenciar",
                        "auditoria.ver",
                        "corregedoria.ver"
                    )
                }) {
                    modules.add(
                        "Comando-Geral" to Icons.Default.AdminPanelSettings
                    )
                }

                modules.chunked(2).forEach { items ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items.forEach { item ->
                            ModuleCard(
                                name = item.first,
                                icon = item.second,
                                modifier = Modifier.weight(1f),
                                onClick = { module = item.first }
                            )
                        }

                        if (items.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                }

            } else if (selected == 2) {

                NotificationScreen(
                    destinatarioId = policial.id,
                    civil = false,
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

                            module = "notificacao_corregedoria"

                        } else if (
                            !destino.isNullOrBlank() &&
                            aviso.referenciaTipo == "promocao"
                        ) {
                            module = "notificacao_promocao"

                        } else if (
                            !destino.isNullOrBlank() &&
                            aviso.referenciaTipo == "servico"
                        ) {
                            module = "notificacao_servico"
                        }
                    }
                )

            } else {

                Text(
                    "Identidade funcional",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(Modifier.height(24.dp))

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Panel
                    ),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painterResource(R.drawable.pmerj_logo),
                            "Brasao",
                            modifier = Modifier.size(100.dp)
                        )

                        Spacer(Modifier.height(16.dp))

                        Text(
                            policial.nome,
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(policial.patente, color = Blue)

                        Spacer(Modifier.height(24.dp))

                        ProfileField("Matricula", policial.matricula)
                        ProfileField("RG", policial.rg)
                        ProfileField("Divisao", policial.divisao)
                        ProfileField("Situacao", policial.situacao)
                        ProfileField("Permissao", policial.permissao)

                        Spacer(Modifier.height(20.dp))

                        Text(
                            "Reduto Online - Identificacao virtual",
                            fontSize = 10.sp,
                            color = Silver
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Logout, null)
                    Spacer(Modifier.width(10.dp))
                    Text("ENCERRAR ACESSO")
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ModuleCard(
    name: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(112.dp),
        colors = CardDefaults.cardColors(
            containerColor = Panel
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                icon,
                contentDescription = name,
                tint = Blue,
                modifier = Modifier.size(30.dp)
            )

            Text(
                name,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ProfileField(
    label: String,
    value: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(label, color = Silver, fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 16.sp)
    }

    HorizontalDivider(color = Color(0xFF20334D))
}
