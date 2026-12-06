package com.reduto.pmerj.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import kotlinx.coroutines.launch
import com.reduto.pmerj.ui.chat.DenunciaChatScreen
import androidx.activity.compose.BackHandler

private val CorBlue = Color(0xFF007BFF)
private val CorPanel = Color(0xFF101F35)
private val CorSilver = Color(0xFFC0CCD9)

@Composable
fun CorregedoriaScreen(
    policial: Policial,
    initialDenunciaId: String? = null,
    initialChat: Boolean = false
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var chatAberto by remember(initialDenunciaId, initialChat) {
        mutableStateOf(false)
    }

    var abrirChatInicial by remember(initialDenunciaId, initialChat) {
        mutableStateOf(initialChat)
    }

    var denunciaDireta by remember(initialDenunciaId) {
        mutableStateOf<Denuncia?>(null)
    }

    BackHandler(enabled = chatAberto) {
        chatAberto = false
    }

    var denuncias by remember {
        mutableStateOf<List<Denuncia>>(emptyList())
    }

    var allowed by remember {
        mutableStateOf<Set<String>>(emptySet())
    }

    var selecionadaId by remember(initialDenunciaId) {
        mutableStateOf<String?>(initialDenunciaId)
    }

    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var mensagem by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf("") }
    var pesquisa by remember { mutableStateOf("") }
    var filtro by remember { mutableStateOf("todas") }
    var expanded by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var pagina by remember { mutableStateOf(0) }
    var parecer by remember { mutableStateOf("") }
    var confirmacao by remember {
        mutableStateOf<String?>(null)
    }

    val filtros = linkedMapOf(
        "todas" to "Todas as situações",
        "pendente" to "Pendentes",
        "em_analise" to "Em análise",
        "em_atendimento" to "Em atendimento",
        "concluida" to "Concluídas",
        "arquivada" to "Arquivadas"
    )

    LaunchedEffect(policial.id, reload, pagina, initialDenunciaId, initialChat) {

        loading = true
        erro = ""
        allowed = emptySet()
        denuncias = emptyList()
        denunciaDireta = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão indisponível."
        } else {

            val permissoes =
                PermissionService.minhasPermissoes(token)

            if (!permissoes.success) {
                erro = permissoes.message
            } else {

                allowed = permissoes.data.orEmpty()
                    .filter { it.permitido == true }
                    .map { it.codigo }
                    .toSet()

                if ("corregedoria.ver" !in allowed) {
                    erro = "Acesso não autorizado."
                } else {

                    val resultado =
                        DenunciaService.listarDenuncias(
                            token,
                            limite = 50,
                            offset = pagina * 50
                        )

                    if (resultado.success) {
                        denuncias = resultado.data.orEmpty()
                    } else if (selecionadaId == null) {
                        erro = resultado.message
                    }

                    val destino = selecionadaId

                    if (destino != null) {

                        val uuid = runCatching {
                            java.util.UUID.fromString(destino)
                        }.getOrNull()

                        if (uuid == null) {
                            erro = "Identificador de procedimento inválido."
                        } else {

                            val consulta =
                                DenunciaService.consultarDenuncia(
                                    token,
                                    uuid.toString()
                                )

                            val procedimento = consulta.data

                            if (!consulta.success || procedimento == null) {
                                erro = "Procedimento indisponível ou acesso não autorizado."
                            } else {

                                denunciaDireta = procedimento

                                if (abrirChatInicial) {

                                    abrirChatInicial = false

                                    val acesso = ChatService.podeAcessar(
                                        token,
                                        procedimento.id
                                    )

                                    if (acesso.success && acesso.data == true) {
                                        chatAberto = true
                                    } else {
                                        mensagem = "Conversa indisponível ou acesso não autorizado."
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        loading = false
    }

    fun executarAcao(acao: String, id: String) {

        if (busy) return

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            mensagem = "Sessão indisponível."
            return
        }

        busy = true
        mensagem = ""

        scope.launch {
            try {

                val resultado = if (acao == "assumir") {
                    DenunciaService.assumirDenuncia(token, id)
                } else {
                    DenunciaService.atualizarSituacao(
                        token,
                        id,
                        acao,
                        if (acao == "concluida") parecer else null
                    )
                }

                mensagem = resultado.message

                if (resultado.success) {
                    parecer = ""
                }

                reload++

            } finally {
                busy = false
            }
        }
    }

    Text(
        "CORREGEDORIA DIGITAL",
        color = CorBlue,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp
    )

    Spacer(Modifier.height(8.dp))

    Text(
        "Central de investigações",
        color = Color.White,
        fontSize = 25.sp,
        fontWeight = FontWeight.Bold
    )

    Text(
        "${policial.patente} ${policial.nome}",
        color = CorSilver,
        fontSize = 13.sp
    )

    Spacer(Modifier.height(20.dp))

    if (loading) {
        CircularProgressIndicator(color = CorBlue)
        Text("Consultando procedimentos...", color = CorSilver)
        return
    }

    if (erro.isNotEmpty()) {
        Text(erro, color = Color(0xFFFF8585))

        TextButton(onClick = { reload++ }) {
            Text("Tentar novamente")
        }

        return
    }

    if (mensagem.isNotEmpty()) {
        Text(mensagem, color = CorSilver)
        Spacer(Modifier.height(12.dp))
    }

    val detalhe = denunciaDireta?.takeIf {
        it.id == selecionadaId
    } ?: denuncias.firstOrNull {
        it.id == selecionadaId
    }

    if (chatAberto && detalhe != null) {
        DenunciaChatScreen(
            denuncia = detalhe,
            civil = false,
            onBack = {
                chatAberto = false
                reload++
            }
        )
        return
    }

    if (detalhe == null) {

        Text(
            "Indicadores desta página",
            color = CorSilver,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CorIndicador(
                "Pendentes",
                denuncias.count { it.situacao == "pendente" },
                Color(0xFFE9C46A),
                Modifier.weight(1f)
            )

            CorIndicador(
                "Em análise",
                denuncias.count { it.situacao == "em_analise" },
                CorBlue,
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CorIndicador(
                "Atendimento",
                denuncias.count { it.situacao == "em_atendimento" },
                Color(0xFFB69CFF),
                Modifier.weight(1f)
            )

            CorIndicador(
                "Concluídas",
                denuncias.count { it.situacao == "concluida" },
                Color(0xFF42D392),
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = pesquisa,
            onValueChange = { pesquisa = it },
            label = { Text("Pesquisar nesta página") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedLabelColor = CorBlue,
                unfocusedLabelColor = CorSilver
            )
        )

        Spacer(Modifier.height(10.dp))

        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(filtros[filtro] ?: "Todas")
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                filtros.forEach { (codigo, nome) ->
                    DropdownMenuItem(
                        text = { Text(nome) },
                        onClick = {
                            filtro = codigo
                            expanded = false
                        }
                    )
                }
            }
        }

        OutlinedButton(
            onClick = { reload++ },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Atualizar procedimentos")
        }

        Spacer(Modifier.height(12.dp))

        val filtradas = denuncias.filter {
            val statusOk =
                filtro == "todas" || it.situacao == filtro

            val pesquisaOk =
                pesquisa.isBlank() ||
                it.protocolo.contains(pesquisa, true) ||
                it.nomeCidadao.contains(pesquisa, true) ||
                it.policialDenunciado.contains(pesquisa, true) ||
                it.motivo.contains(pesquisa, true)

            statusOk && pesquisaOk
        }

        if (filtradas.isEmpty()) {
            Text(
                "Nenhum procedimento encontrado nesta página.",
                color = CorSilver
            )
        }

        filtradas.forEach { denuncia ->

            Card(
                onClick = {
                    selecionadaId = denuncia.id
                    parecer = ""
                    mensagem = ""
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CorPanel
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        denuncia.protocolo,
                        color = CorBlue,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        denuncia.motivo,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Denunciado: ${denuncia.policialDenunciado}",
                        color = CorSilver,
                        fontSize = 13.sp
                    )

                    Text(
                        denuncia.situacaoFormatada.uppercase(),
                        color = corSituacao(denuncia.situacao),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    HorizontalDivider(
                        color = CorSilver.copy(alpha = 0.15f)
                    )

                    Text(
                        "Abrir investigação",
                        color = CorBlue,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = { pagina-- },
                enabled = pagina > 0
            ) {
                Text("Anterior")
            }

            Text(
                "Página ${pagina + 1}",
                color = CorSilver
            )

            TextButton(
                onClick = { pagina++ },
                enabled = denuncias.size == 50
            ) {
                Text("Próxima")
            }
        }

    } else {

        TextButton(
            enabled = !busy,
            onClick = {
                selecionadaId = null
                denunciaDireta = null
                abrirChatInicial = false
                reload++
                parecer = """
                mensagem = ""
            }
        ) {
            Text("Voltar aos procedimentos")
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = CorPanel
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    detalhe.protocolo,
                    color = CorBlue,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    detalhe.situacaoFormatada.uppercase(),
                    color = corSituacao(detalhe.situacao),
                    fontWeight = FontWeight.Bold
                )

                HorizontalDivider(
                    color = CorSilver.copy(alpha = 0.2f)
                )

                CorCampo("Denunciante", detalhe.nomeCidadao)

                CorCampo("RG no servidor", detalhe.rgCidadao)

                CorCampo(
                    "Policial denunciado",
                    detalhe.policialDenunciado
                )

                CorCampo("Natureza", detalhe.motivo)

                CorCampo(
                    "Descrição da ocorrência",
                    detalhe.descricao
                )

                CorCampo(
                    "Evidências",
                    detalhe.evidencias ?: "Não informadas"
                )

                CorCampo("Data de registro", detalhe.criadoEm)

                CorCampo(
                    "Última atualização",
                    detalhe.atualizadoEm
                )

                CorCampo(
                    "Investigador responsável",
                    when {
                        detalhe.responsavelId == null ->
                            "Não designado"

                        detalhe.responsavelId == policial.id ->
                            "${policial.patente} ${policial.nome}"

                        else ->
                            "Outro investigador"
                    }
                )

                detalhe.parecerFinal?.let {
                    CorCampo("Parecer final", it)
                }

                HorizontalDivider(
                    color = CorSilver.copy(alpha = 0.2f)
                )

                if (
                    detalhe.responsavelId == policial.id &&
                    "corregedoria.ver" in allowed &&
                    "corregedoria.analisar" in allowed &&
                    detalhe.situacao in listOf(
                        "em_atendimento",
                        "concluida",
                        "arquivada"
                    )
                ) {
                    Button(
                        onClick = { chatAberto = true },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CorBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            if (detalhe.situacao == "em_atendimento")
                                "Abrir conversa"
                            else
                                "Consultar histórico da conversa"
                        )
                    }

                    HorizontalDivider(
                        color = CorSilver.copy(alpha = 0.2f)
                    )
                }

                Text(
                    "AÇÕES ADMINISTRATIVAS",
                    color = CorBlue,
                    fontWeight = FontWeight.Bold
                )

                if (
                    detalhe.situacao == "pendente" &&
                    "corregedoria.analisar" in allowed
                ) {
                    Button(
                        onClick = {
                            confirmacao = "assumir"
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Assumir investigação")
                    }
                }

                if (
                    detalhe.situacao == "em_analise" &&
                    "corregedoria.analisar" in allowed
                ) {
                    OutlinedButton(
                        onClick = {
                            confirmacao = "em_atendimento"
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Iniciar atendimento")
                    }
                }

                if (
                    detalhe.situacao in listOf(
                        "em_analise",
                        "em_atendimento"
                    ) &&
                    "corregedoria.concluir" in allowed
                ) {

                    OutlinedTextField(
                        value = parecer,
                        onValueChange = {
                            if (it.length <= 5000) {
                                parecer = it
                            }
                        },
                        enabled = !busy,
                        label = { Text("Parecer final") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = CorBlue,
                            unfocusedLabelColor = CorSilver
                        )
                    )

                    Text(
                        "${parecer.length}/5000 caracteres",
                        color = CorSilver,
                        fontSize = 11.sp
                    )

                    Button(
                        onClick = {
                            confirmacao = "concluida"
                        },
                        enabled = !busy &&
                            parecer.trim().length >= 20,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Concluir investigação")
                    }
                }

                if (
                    detalhe.situacao == "concluida" &&
                    "corregedoria.arquivar" in allowed
                ) {
                    OutlinedButton(
                        onClick = {
                            confirmacao = "arquivada"
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Arquivar procedimento")
                    }
                }

                if (detalhe.situacao == "arquivada") {
                    Text(
                        "Procedimento arquivado.",
                        color = CorSilver
                    )
                }

                if (busy) {
                    CircularProgressIndicator(color = CorBlue)
                }
            }
        }

        OutlinedButton(
            onClick = { reload++ },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Atualizar investigação")
        }

        val acao = confirmacao

        if (acao != null) {

            val titulo = when (acao) {
                "assumir" -> "Assumir investigação"
                "em_atendimento" -> "Iniciar atendimento"
                "concluida" -> "Concluir investigação"
                "arquivada" -> "Arquivar procedimento"
                else -> "Confirmar operação"
            }

            AlertDialog(
                onDismissRequest = {
                    confirmacao = null
                },
                title = { Text(titulo) },
                text = {
                    Text(
                        "Confirma esta operação no protocolo ${detalhe.protocolo}? A ação será registrada na auditoria."
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            confirmacao = null
                            executarAcao(acao, detalhe.id)
                        }
                    ) {
                        Text("Confirmar")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            confirmacao = null
                        }
                    ) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Composable
private fun CorCampo(
    titulo: String,
    valor: String
) {
    Column {
        Text(
            titulo,
            color = CorSilver,
            fontSize = 11.sp
        )

        Spacer(Modifier.height(4.dp))

        Text(
            valor,
            color = Color.White,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun CorIndicador(
    titulo: String,
    quantidade: Int,
    cor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = CorPanel
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                quantidade.toString().padStart(2, '0'),
                color = cor,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                titulo,
                color = CorSilver,
                fontSize = 12.sp
            )
        }
    }
}

private fun corSituacao(situacao: String): Color {
    return when (situacao) {
        "pendente" -> Color(0xFFE9C46A)
        "em_analise" -> CorBlue
        "em_atendimento" -> Color(0xFFB69CFF)
        "concluida" -> Color(0xFF42D392)
        "arquivada" -> CorSilver
        else -> Color.Gray
    }
}
