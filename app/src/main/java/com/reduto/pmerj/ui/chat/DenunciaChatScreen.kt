package com.reduto.pmerj.ui.chat

import androidx.compose.foundation.*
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

private val ChatNavy = Color(0xFF050D19)
private val ChatPanel = Color(0xFF101F35)
private val ChatBlue = Color(0xFF007BFF)
private val ChatSilver = Color(0xFFC0CCD9)
private val ChatGreen = Color(0xFF42D392)

@Composable
fun DenunciaChatScreen(
    denuncia: Denuncia,
    civil: Boolean,
    onBack: () -> Unit
) {

    key(denuncia.id, civil) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val tokenProvider: () -> String? = {
        if (civil) {
            SessionManager.getCivilAccessToken(context)
        } else {
            SessionManager.getAccessToken(context)
        }
    }

    var mensagens by remember {
        mutableStateOf<List<ChatMensagem>>(emptyList())
    }

    var texto by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var enviando by remember { mutableStateOf(false) }
    var autorizado by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf("") }
    var situacao by remember {
        mutableStateOf(denuncia.situacao)
    }

    var conexao by remember {
        mutableStateOf(ChatConnectionState.DESCONECTADO)
    }

    val atualizacoes = remember {
        Channel<Unit>(Channel.CONFLATED)
    }

    suspend fun atualizar() {

        val token = tokenProvider()

        if (token.isNullOrBlank()) {
            autorizado = false
            mensagens = emptyList()
            erro = "Sessão expirada. Entre novamente."
            loading = false
            return
        }

        val acesso = ChatService.podeAcessar(
            token,
            denuncia.id
        )

        if (!acesso.success || acesso.data != true) {
            autorizado = false
            mensagens = emptyList()
            erro = if (acesso.success) {
                "Acesso à conversa indisponível."
            } else {
                acesso.message
            }
            loading = false
            return
        }

        val procedimento = DenunciaService.consultarDenuncia(
            token,
            denuncia.id
        )

        val atual = procedimento.data

        if (!procedimento.success || atual == null) {
            autorizado = false
            mensagens = emptyList()
            erro = "Não foi possível validar o procedimento."
            loading = false
            return
        }

        situacao = atual.situacao

        val resultado = ChatService.listarMensagens(
            token,
            denuncia.id,
            limite = 100
        )

        if (resultado.success) {
            mensagens = resultado.data.orEmpty()
            autorizado = true
            erro = ""
        } else {
            autorizado = false
            mensagens = emptyList()
            erro = resultado.message
        }

        loading = false
    }

    LaunchedEffect(Unit) {

        atualizacoes.trySend(Unit)

        for (evento in atualizacoes) {
            atualizar()
        }
    }

    LaunchedEffect(Unit) {

        while (isActive) {
            delay(15000)
            atualizacoes.trySend(Unit)
        }
    }

    DisposableEffect(Unit) {

        val realtime = ChatRealtime(
            scope = scope,
            tokenProvider = tokenProvider,
            denunciaId = denuncia.id,
            onState = {
                conexao = it
            },
            onMessage = {
                atualizacoes.trySend(Unit)
            }
        )

        realtime.connect()

        onDispose {
            realtime.disconnect()
        }
    }

    fun enviar() {

        if (enviando || !autorizado) return
        if (situacao != "em_atendimento") return

        val conteudo = texto.trim()

        if (conteudo.isEmpty() || conteudo.length > 3000) {
            return
        }

        val token = tokenProvider()

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
            return
        }

        enviando = true

        scope.launch {

            try {

                val resultado = ChatService.enviarMensagem(
                    token,
                    denuncia.id,
                    conteudo
                )

                if (resultado.success) {
                    texto = ""
                    erro = ""
                } else {
                    erro = resultado.message
                }

                atualizacoes.trySend(Unit)

            } finally {
                enviando = false
            }
        }
    }


    val statusConexao = when (conexao) {
        ChatConnectionState.CONECTADO -> "Conectado"
        ChatConnectionState.CONECTANDO -> "Conectando..."
        ChatConnectionState.RECONECTANDO -> "Reconectando..."
        ChatConnectionState.DESCONECTADO -> "Desconectado"
        ChatConnectionState.ERRO -> "Falha na conexão"
    }

    val corConexao = when (conexao) {
        ChatConnectionState.CONECTADO -> ChatGreen
        ChatConnectionState.ERRO -> Color(0xFFFF7777)
        else -> ChatSilver
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Voltar",
                    tint = ChatSilver
                )
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    "CORREGEDORIA DIGITAL",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                Text(
                    statusConexao,
                    color = corConexao,
                    fontSize = 12.sp
                )
            }

            Icon(
                Icons.Default.Lock,
                contentDescription = "Conversa restrita",
                tint = ChatSilver
            )
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = ChatPanel
            ),
            modifier = Modifier.fillMaxWidth()
        ) {

            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text(
                    denuncia.protocolo,
                    color = ChatBlue,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    "Canal privado de atendimento",
                    color = Color.White,
                    fontSize = 14.sp
                )

                Text(
                    "Acesso restrito aos participantes autorizados.",
                    color = ChatSilver,
                    fontSize = 12.sp
                )
            }
        }

        if (loading) {

            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = ChatBlue
            )
        }

        if (erro.isNotBlank()) {

            Text(
                erro,
                color = Color(0xFFFF9999),
                fontSize = 13.sp
            )
        }

        if (autorizado) {

            val scroll = rememberScrollState()

            LaunchedEffect(mensagens.lastOrNull()?.id) {
                scroll.scrollTo(scroll.maxValue)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .background(
                        ChatNavy,
                        RoundedCornerShape(16.dp)
                    )
                    .verticalScroll(scroll)
                    .padding(12.dp),
                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {

                if (mensagens.isEmpty()) {

                    Text(
                        "Nenhuma mensagem neste procedimento.",
                        color = ChatSilver,
                        fontSize = 13.sp,
                        modifier = Modifier.align(
                            Alignment.CenterHorizontally
                        )
                    )
                }

                mensagens.forEach { mensagem ->

                    val minha = if (civil) {
                        mensagem.autorTipo == "civil"
                    } else {
                        mensagem.autorTipo == "investigador"
                    }

                    ChatBalao(
                        mensagem = mensagem,
                        minha = minha
                    )
                }
            }


            if (situacao == "em_atendimento") {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    OutlinedTextField(
                        value = texto,
                        onValueChange = {
                            if (it.length <= 3000) {
                                texto = it
                            }
                        },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                "Digite sua mensagem...",
                                fontSize = 13.sp
                            )
                        },
                        enabled = !enviando,
                        maxLines = 4,
                        shape = RoundedCornerShape(18.dp),
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = ChatBlue,
                                unfocusedBorderColor = ChatSilver,
                                cursorColor = ChatBlue
                            )
                    )

                    FilledIconButton(
                        onClick = { enviar() },
                        enabled = !enviando &&
                            texto.isNotBlank(),
                        colors =
                            IconButtonDefaults.filledIconButtonColors(
                                containerColor = ChatBlue,
                                contentColor = Color.White
                            )
                    ) {

                        if (enviando) {

                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )

                        } else {

                            Icon(
                                Icons.Default.Send,
                                contentDescription = "Enviar"
                            )
                        }
                    }
                }

                Text(
                    "${texto.length}/3000",
                    color = ChatSilver,
                    fontSize = 10.sp
                )

            } else {

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = ChatPanel
                    )
                ) {

                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {

                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = ChatSilver
                        )

                        Spacer(Modifier.width(12.dp))

                        Text(
                            "Atendimento encerrado. Histórico disponível somente para leitura.",
                            color = ChatSilver,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                atualizacoes.trySend(Unit)
            },
            modifier = Modifier.fillMaxWidth()
        ) {

            Icon(
                Icons.Default.Refresh,
                contentDescription = null
            )

            Spacer(Modifier.width(8.dp))

            Text("Atualizar conversa")
        }
    }
    }
}


@Composable
private fun ChatBalao(
    mensagem: ChatMensagem,
    minha: Boolean
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (minha) {
            Arrangement.End
        } else {
            Arrangement.Start
        }
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .background(
                    if (minha) {
                        Color(0xFF16477D)
                    } else {
                        ChatPanel
                    },
                    RoundedCornerShape(16.dp)
                )
                .padding(12.dp)
        ) {

            Text(
                mensagem.autorNome,
                color = Color(0xFF8FC8FF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                if (mensagem.investigador) {
                    "Investigador"
                } else {
                    "Cidadão"
                },
                color = ChatSilver,
                fontSize = 10.sp
            )

            Spacer(Modifier.height(6.dp))

            Text(
                mensagem.mensagem,
                color = Color.White,
                fontSize = 14.sp
            )

            Spacer(Modifier.height(6.dp))

            Text(
                formatarHorarioChat(mensagem.criadoEm),
                color = ChatSilver,
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

private fun formatarHorarioChat(valor: String): String {

    return runCatching {

        val entrada = java.text.SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss",
            java.util.Locale.US
        )

        entrada.timeZone =
            java.util.TimeZone.getTimeZone("UTC")

        val data = entrada.parse(valor.take(19))
            ?: return valor

        val saida = java.text.SimpleDateFormat(
            "dd/MM/yyyy - HH:mm",
            java.util.Locale("pt", "BR")
        )

        saida.format(data)

    }.getOrDefault(valor)
}
