package com.reduto.pmerj.ui.service

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

@Composable
fun ServiceAdminScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val blue = Color(0xFF007BFF)
    val silver = Color(0xFFC0CCD9)

    var jornadas by remember {
        mutableStateOf<List<JornadaAdministrativa>>(emptyList())
    }

    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var filtro by remember { mutableStateOf("todos") }
    var pesquisa by remember { mutableStateOf("") }
    var pagina by remember { mutableStateOf(0) }
    var reload by remember { mutableStateOf(0) }

    var selecionada by remember {
        mutableStateOf<JornadaAdministrativa?>(null)
    }

    var acao by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }
    var actionError by remember {
        mutableStateOf<String?>(null)
    }

    val limite = 30

    LaunchedEffect(filtro, pagina, reload) {
        loading = true
        error = null
        jornadas = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            error = "Sessão expirada."
        } else {
            val result =
                ServiceService.listarJornadasAdministrativas(
                    token = token,
                    situacao = filtro.takeUnless {
                        it == "todos"
                    },
                    limite = limite,
                    offset = pagina * limite
                )

            if (result.success) {
                jornadas = result.data.orEmpty()
            } else {
                error = result.message
            }
        }

        loading = false
    }

    val filtradas = jornadas.filter {
        pesquisa.isBlank() ||
            it.policialNome.contains(pesquisa, true) ||
            it.matricula.contains(pesquisa, true) ||
            it.patente.contains(pesquisa, true) ||
            it.protocolo.contains(pesquisa, true)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "CONTROLE ADMINISTRATIVO",
            color = blue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Gerenciamento de jornadas",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Fiscalização dos registros de serviço da PMERJ.",
            color = silver,
            fontSize = 14.sp
        )

        OutlinedButton(
            onClick = onBack,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }

        OutlinedTextField(
            value = pesquisa,
            onValueChange = { pesquisa = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Nome, matrícula ou protocolo") }
        )

        val filtros = listOf(
            "todos" to "Todas",
            "em_servico" to "Patrulhando",
            "encerrado" to "Encerradas",
            "cancelado" to "Canceladas"
        )

        filtros.chunked(2).forEach { grupo ->
            Row(
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp)
            ) {
                grupo.forEach { item ->
                    FilterChip(
                        selected = filtro == item.first,
                        enabled = !busy,
                        onClick = {
                            filtro = item.first
                            pagina = 0
                            feedback = null
                        },
                        label = { Text(item.second) }
                    )
                }
            }
        }

        OutlinedButton(
            onClick = {
                feedback = null
                reload++
            },
            enabled = !loading && !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Atualizar jornadas")
        }

        feedback?.let {
            Text(
                it,
                color = Color(0xFF4ADE80),
                fontSize = 13.sp
            )
        }

        if (loading) {
            CircularProgressIndicator(color = blue)
        } else if (error != null) {
            Text(
                error.orEmpty(),
                color = Color(0xFFF87171)
            )
        } else {
            Text(
                "Página ${pagina + 1} • ${filtradas.size} registros",
                color = silver,
                fontSize = 12.sp
            )

            if (filtradas.isEmpty()) {
                Text(
                    "Nenhuma jornada encontrada.",
                    color = silver
                )
            }

            filtradas.forEach { jornada ->
                key(jornada.id) {
                    AdminJourneyCard(
                        jornada = jornada,
                        enabled = !busy,
                        onDetails = {
                            selecionada = jornada
                            acao = ""
                            motivo = ""
                            actionError = null
                        },
                        onAction = { novaAcao ->
                            selecionada = jornada
                            acao = novaAcao
                            motivo = ""
                            actionError = null
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement =
                Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                enabled = pagina > 0 &&
                    !loading && !busy,
                onClick = { pagina-- }
            ) {
                Text("Anterior")
            }

            OutlinedButton(
                enabled = !loading && !busy &&
                    error == null &&
                    jornadas.size == limite,
                onClick = { pagina++ }
            ) {
                Text("Próxima")
            }
        }

        Text(
            "A pesquisa textual considera a página atual.",
            color = silver,
            fontSize = 12.sp
        )

        Text(
            "Intervenções administrativas são registradas na auditoria.",
            color = silver,
            fontSize = 12.sp
        )
    }

    selecionada?.let { jornada ->
        AlertDialog(
            onDismissRequest = {
                if (!busy) selecionada = null
            },
            title = {
                Text(
                    when (acao) {
                        "encerrar" -> "Encerrar jornada"
                        "cancelar" -> "Cancelar jornada"
                        else -> jornada.protocolo
                    }
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(
                            rememberScrollState()
                        ),
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    Text(jornada.protocolo)
                    Text("Policial: ${jornada.policialNome}")
                    Text("Matrícula: ${jornada.matricula}")
                    Text("Patente: ${jornada.patente}")
                    Text("Situação: ${jornada.situacaoFormatada}")
                    Text(
                        "Início: " +
                            formatServiceDate(jornada.inicioEm)
                    )
                    Text(
                        "Fim: " +
                            formatServiceDate(jornada.fimEm)
                    )
                    Text(
                        "Duração: " +
                            ServiceTimeFormatter.cronometro(
                                jornada.duracaoSegundos
                            )
                    )

                    jornada.responsavelNome?.let {
                        Text("Responsável: $it")
                    }

                    jornada.motivoEncerramento?.let {
                        Text("Motivo registrado: $it")
                    }

                    if (acao.isNotEmpty()) {
                        HorizontalDivider()

                        Text(
                            if (acao == "cancelar")
                                "As horas desta jornada serão invalidadas."
                            else
                                "A jornada será encerrada pelo comando.",
                            color = Color(0xFFF87171),
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = motivo,
                            onValueChange = {
                                if (it.length <= 2000) {
                                    motivo = it
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text("Justificativa obrigatória")
                            },
                            minLines = 3,
                            maxLines = 5,
                            supportingText = {
                                Text(
                                    "${motivo.length}/2000 • mínimo 10"
                                )
                            }
                        )

                        actionError?.let {
                            Text(
                                it,
                                color = Color(0xFFF87171)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (acao.isEmpty()) {
                    TextButton(
                        onClick = { selecionada = null }
                    ) {
                        Text("Fechar")
                    }
                } else {
                    TextButton(
                        enabled = !busy &&
                            motivo.trim().length >= 10 &&
                            motivo.trim().length <= 2000,
                        onClick = {
                            val acaoAtual = acao
                            val motivoAtual = motivo.trim()

                            busy = true
                            actionError = null
                            feedback = null

                            scope.launch {
                                try {
                                    val token =
                                        SessionManager.getAccessToken(
                                            context
                                        )

                                    if (token.isNullOrBlank()) {
                                        actionError =
                                            "Sessão expirada."
                                    } else {
                                        val result =
                                            ServiceService.gerenciarJornada(
                                                token = token,
                                                servicoId = jornada.id,
                                                acao = acaoAtual,
                                                motivo = motivoAtual
                                            )

                                        if (result.success) {
                                            feedback =
                                                if (acaoAtual == "cancelar")
                                                    "Jornada cancelada."
                                                else
                                                    "Jornada encerrada."

                                            selecionada = null
                                            acao = ""
                                            motivo = ""
                                            reload++
                                        } else {
                                            actionError = result.message
                                        }
                                    }
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                "Confirmar",
                                color = Color(0xFFF87171)
                            )
                        }
                    }
                }
            },
            dismissButton = {
                if (acao.isNotEmpty()) {
                    TextButton(
                        enabled = !busy,
                        onClick = { selecionada = null }
                    ) {
                        Text("Voltar")
                    }
                }
            }
        )
    }
}

@Composable
private fun AdminJourneyCard(
    jornada: JornadaAdministrativa,
    enabled: Boolean,
    onDetails: () -> Unit,
    onAction: (String) -> Unit
) {
    val silver = Color(0xFFC0CCD9)

    val accent = when (jornada.situacao) {
        "em_servico" -> Color(0xFF4ADE80)
        "cancelado" -> Color(0xFFF87171)
        else -> Color(0xFF60A5FA)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF101F35)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    jornada.protocolo,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    if (jornada.situacao == "em_servico")
                        "PATRULHANDO"
                    else jornada.situacaoFormatada,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                jornada.policialNome,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "${jornada.patente} • ${jornada.matricula}",
                color = silver,
                fontSize = 12.sp
            )

            Text(
                ServiceTimeFormatter.cronometro(
                    jornada.duracaoSegundos
                ),
                color = accent,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Início: ${formatServiceDate(jornada.inicioEm)}",
                color = silver,
                fontSize = 12.sp
            )

            Text(
                "Fim: ${formatServiceDate(jornada.fimEm)}",
                color = silver,
                fontSize = 12.sp
            )

            HorizontalDivider(
                color = Color(0xFF263C55)
            )

            OutlinedButton(
                onClick = onDetails,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Consultar detalhes")
            }

            if (jornada.podeEncerrar) {
                Button(
                    onClick = { onAction("encerrar") },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF007BFF)
                    )
                ) {
                    Text("Encerrar jornada")
                }
            }

            if (jornada.podeCancelar) {
                Button(
                    onClick = { onAction("cancelar") },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB52F40)
                    )
                ) {
                    Text("Cancelar jornada")
                }
            }
        }
    }
}
