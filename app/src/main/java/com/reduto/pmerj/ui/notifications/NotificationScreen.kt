package com.reduto.pmerj.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val Navy = Color(0xFF050D19)
private val Panel = Color(0xFF101F35)
private val Blue = Color(0xFF007BFF)
private val Silver = Color(0xFFC0CCD9)
private val LightBlue = Color(0xFF419CFF)

@Composable
fun NotificationScreen(
    destinatarioId: String,
    civil: Boolean = false,
    onOpenNotification: (Notificacao) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var notificacoes by remember(destinatarioId) {
        mutableStateOf<List<Notificacao>>(emptyList())
    }

    var naoLidas by remember(destinatarioId) {
        mutableStateOf(0L)
    }

    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf("") }
    var erroAcao by remember { mutableStateOf("") }
    var somenteNaoLidas by remember { mutableStateOf(false) }
    var pagina by remember { mutableStateOf(0) }

    var conexao by remember {
        mutableStateOf(
            NotificationConnectionState.DESCONECTADO
        )
    }

    val atualizacoes = remember(destinatarioId) {
        Channel<Unit>(Channel.CONFLATED)
    }

    val limite = 30

    fun tokenAtual(): String? {
        return if (civil) {
            SessionManager.getCivilAccessToken(context)
        } else {
            SessionManager.getAccessToken(context)
        }
    }

    suspend fun atualizar(
        filtro: Boolean,
        paginaAtual: Int
    ) {
        val token = tokenAtual()

        if (token.isNullOrBlank()) {
            notificacoes = emptyList()
            naoLidas = 0
            erro = "Sessão expirada."
            loading = false
            return
        }

        val lista = NotificationService.listarNotificacoes(
            token = token,
            limite = limite,
            offset = paginaAtual * limite,
            somenteNaoLidas = filtro
        )

        val contador =
            NotificationService.contarNaoLidas(token)

        if (lista.success && contador.success) {
            notificacoes = lista.data.orEmpty()
            naoLidas = contador.data ?: 0L
            erro = ""
        } else {
            notificacoes = emptyList()
            naoLidas = 0
            erro = if (!lista.success) {
                lista.message
            } else {
                contador.message
            }
        }

        loading = false
    }

    LaunchedEffect(
        destinatarioId,
        civil,
        somenteNaoLidas,
        pagina
    ) {
        loading = true
        notificacoes = emptyList()

        atualizacoes.trySend(Unit)

        for (sinal in atualizacoes) {
            atualizar(somenteNaoLidas, pagina)
        }
    }

    LaunchedEffect(destinatarioId, civil) {
        while (isActive) {
            delay(15000)
            atualizacoes.trySend(Unit)
        }
    }

    DisposableEffect(destinatarioId, civil) {

        val realtime = NotificationRealtime(
            scope = scope,
            tokenProvider = { tokenAtual() },
            destinatarioId = destinatarioId,
            onState = { conexao = it },
            onNotification = {
                atualizacoes.trySend(Unit)
            }
        )

        realtime.connect()

        onDispose {
            realtime.disconnect()
        }
    }

    fun abrirNotificacao(notificacao: Notificacao) {

        if (busy) return

        erroAcao = ""

        if (notificacao.lida) {
            onOpenNotification(notificacao)
            return
        }

        val token = tokenAtual()

        if (token.isNullOrBlank()) {
            erroAcao = "Sessão expirada."
            return
        }

        busy = true

        scope.launch {
            try {
                val resultado =
                    NotificationService.marcarComoLida(
                        token,
                        notificacao.id
                    )

                if (resultado.success) {
                    onOpenNotification(notificacao)
                } else {
                    erroAcao = resultado.message
                }

                atualizacoes.trySend(Unit)

            } finally {
                busy = false
            }
        }
    }

    fun marcarTodas() {

        if (busy || naoLidas == 0L) return

        erroAcao = ""

        val token = tokenAtual()

        if (token.isNullOrBlank()) {
            erroAcao = "Sessão expirada."
            return
        }

        busy = true

        scope.launch {
            try {
                val resultado =
                    NotificationService
                        .marcarTodasComoLidas(token)

                if (resultado.success) {
                    pagina = 0
                } else {
                    erroAcao = resultado.message
                }

                atualizacoes.trySend(Unit)

            } finally {
                busy = false
            }
        }
    }


    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    "NOTIFICAÇÕES",
                    color = Color.White,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    if (civil)
                        "Central de informações do cidadão"
                    else
                        "Central de informações institucionais",
                    color = Silver,
                    fontSize = 12.sp
                )
            }

            Icon(
                Icons.Default.Notifications,
                contentDescription = null,
                tint = LightBlue,
                modifier = Modifier.size(32.dp)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NotificationIndicator(
                titulo = "NESTA PÁGINA",
                valor = if (loading || erro.isNotEmpty())
                    "—"
                else
                    notificacoes.size.toString(),
                cor = Color.White,
                modifier = Modifier.weight(1f)
            )

            NotificationIndicator(
                titulo = "NÃO LIDAS",
                valor = if (loading || erro.isNotEmpty())
                    "—"
                else
                    naoLidas.toString(),
                cor = LightBlue,
                modifier = Modifier.weight(1f)
            )
        }

        val statusConexao = when (conexao) {
            NotificationConnectionState.CONECTADO ->
                "Conectado em tempo real"

            NotificationConnectionState.CONECTANDO ->
                "Conectando..."

            NotificationConnectionState.RECONECTANDO ->
                "Reconectando..."

            else ->
                "Atualização periódica"
        }

        val corConexao =
            if (conexao == NotificationConnectionState.CONECTADO)
                Color(0xFF43D17D)
            else
                Color(0xFFFFC107)

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        corConexao,
                        RoundedCornerShape(50)
                    )
            )

            Spacer(Modifier.width(8.dp))

            Text(
                statusConexao,
                color = corConexao,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = {
                    atualizacoes.trySend(Unit)
                },
                enabled = !busy
            ) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = "Atualizar",
                    tint = LightBlue
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            FilterChip(
                selected = !somenteNaoLidas,
                onClick = {
                    somenteNaoLidas = false
                    pagina = 0
                },
                label = { Text("Todas") }
            )

            FilterChip(
                selected = somenteNaoLidas,
                onClick = {
                    somenteNaoLidas = true
                    pagina = 0
                },
                label = { Text("Não lidas") }
            )
        }

        OutlinedButton(
            onClick = { marcarTodas() },
            enabled = !busy && !loading && naoLidas > 0,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.Default.DoneAll,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )

            Spacer(Modifier.width(8.dp))

            Text("Marcar todas como lidas")
        }

        if (busy) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = Blue
            )
        }

        if (erroAcao.isNotEmpty()) {
            Text(
                erroAcao,
                color = Color(0xFFFF7777),
                fontSize = 13.sp
            )
        }

        HorizontalDivider(
            color = Color(0xFF20334D)
        )

        when {

            loading -> {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(30.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Blue
                    )
                }
            }

            erro.isNotEmpty() -> {

                Text(
                    erro,
                    color = Color(0xFFFF7777),
                    fontSize = 14.sp
                )

                OutlinedButton(
                    onClick = {
                        loading = true
                        atualizacoes.trySend(Unit)
                    }
                ) {
                    Text("Tentar novamente")
                }
            }

            notificacoes.isEmpty() -> {

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Panel
                    )
                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(30.dp),
                        horizontalAlignment =
                            Alignment.CenterHorizontally
                    ) {

                        Icon(
                            Icons.Default.NotificationsNone,
                            contentDescription = null,
                            tint = LightBlue,
                            modifier = Modifier.size(48.dp)
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            if (somenteNaoLidas)
                                "Tudo em dia!"
                            else
                                "Nenhuma notificação",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            if (somenteNaoLidas)
                                "Nenhum aviso não lido nesta página."
                            else
                                "Nenhum aviso nesta página.",
                            color = Silver,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            else -> {

                notificacoes.forEach { notificacao ->

                    NotificationCard(
                        notificacao = notificacao,
                        enabled = !busy,
                        onClick = {
                            abrirNotificacao(notificacao)
                        }
                    )
                }
            }
        }

        if (!loading && erro.isEmpty()) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween,
                verticalAlignment =
                    Alignment.CenterVertically
            ) {

                OutlinedButton(
                    onClick = { pagina-- },
                    enabled = pagina > 0 && !busy
                ) {
                    Text("Anterior")
                }

                Text(
                    "Página ${pagina + 1}",
                    color = Silver,
                    fontSize = 12.sp
                )

                OutlinedButton(
                    onClick = { pagina++ },
                    enabled =
                        notificacoes.size == limite && !busy
                ) {
                    Text("Próxima")
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}


@Composable
private fun NotificationIndicator(
    titulo: String,
    valor: String,
    cor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Panel
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Text(
                titulo,
                color = Silver,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(8.dp))

            Text(
                valor,
                color = cor,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun NotificationCard(
    notificacao: Notificacao,
    enabled: Boolean,
    onClick: () -> Unit
) {

    val icone = when (notificacao.categoria) {
        "corregedoria" -> Icons.Default.Shield
        "mensagem" -> Icons.Default.Chat
        "promocao" -> Icons.Default.EmojiEvents
        "comunicado" -> Icons.Default.Campaign
        "servico" -> Icons.Default.Schedule
        "ocorrencia" -> Icons.Default.Warning
        "academia" -> Icons.Default.School
        "efetivo" -> Icons.Default.Groups
        else -> Icons.Default.Notifications
    }

    val corPrioridade = when (notificacao.prioridade) {
        "urgente" -> Color(0xFFFF5252)
        "importante" -> Color(0xFFFFC107)
        else -> LightBlue
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = enabled,
                onClick = onClick
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (notificacao.lida)
                Panel
            else
                Color(0xFF142B47)
        )
    ) {

        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        Color(0xFF203B5D),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {

                Icon(
                    icone,
                    contentDescription = null,
                    tint = if (notificacao.lida)
                        Silver
                    else
                        LightBlue,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    notificacao.categoriaFormatada.uppercase(),
                    color = LightBlue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    notificacao.titulo,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = if (notificacao.lida)
                        FontWeight.Medium
                    else
                        FontWeight.Bold
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    notificacao.mensagem,
                    color = Silver,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    formatarDataNotificacao(
                        notificacao.criadoEm
                    ),
                    color = Silver,
                    fontSize = 10.sp
                )

                if (notificacao.prioridade != "normal") {

                    Spacer(Modifier.height(8.dp))

                    Text(
                        if (notificacao.urgente)
                            "URGENTE"
                        else
                            "IMPORTANTE",
                        color = corPrioridade,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!notificacao.lida) {

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Toque para marcar como lida",
                        color = LightBlue,
                        fontSize = 10.sp
                    )
                }
            }

            if (!notificacao.lida) {

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .padding(top = 5.dp)
                        .size(9.dp)
                        .background(
                            Blue,
                            RoundedCornerShape(50)
                        )
                )
            }
        }
    }
}

private fun formatarDataNotificacao(
    data: String
): String {

    return try {

        val entrada = SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss",
            Locale.US
        )

        entrada.timeZone = TimeZone.getTimeZone("UTC")
        entrada.isLenient = false

        val instante = entrada.parse(data.take(19))
            ?: return data

        val saida = SimpleDateFormat(
            "dd/MM/yyyy '•' HH:mm",
            Locale("pt", "BR")
        )

        saida.timeZone = TimeZone.getDefault()

        saida.format(instante)

    } catch (e: Exception) {
        data
    }
}
