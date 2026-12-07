package com.reduto.pmerj.ui.academy

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

@Composable
fun AcademyExamAttemptScreen(
    tentativaId: String,
    onFinished: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tentativa by remember(tentativaId) {
        mutableStateOf<AcademyExamAttempt?>(null)
    }
    var clock by remember {
        mutableStateOf<AcademyExamClock?>(null)
    }
    var respostas by remember {
        mutableStateOf<Map<String, String>>(emptyMap())
    }
    var indice by remember { mutableStateOf(0) }
    var segundos by remember { mutableStateOf(0L) }
    var tempo by remember { mutableStateOf("--:--") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var encerrada by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var dialogo by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    BackHandler {
        if (!saving && !loading) {
            if (encerrada) onFinished()
            else dialogo = "sair"
        }
    }

    LaunchedEffect(tentativaId, reload) {
        loading = true
        erro = null
        clock = null
        tentativa = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val inicio = SystemClock.elapsedRealtime()

            val result = AcademyExamService.consultarTentativa(
                token, tentativaId
            )

            val latencia = SystemClock.elapsedRealtime() - inicio
            val item = result.data

            if (result.success && item != null) {
                when (item.optString("situacao")) {
                    "em_andamento" -> {
                        try {
                            val atual =
                                AcademyExamService.interpretarTentativa(item)

                            tentativa = atual

                            respostas = atual.questoes.mapNotNull { q ->
                                q.respostaId?.let { q.id to it }
                            }.toMap()

                            indice = indice.coerceIn(
                                0, (atual.questoes.size - 1)
                                    .coerceAtLeast(0)
                            )

                            val novoClock = AcademyExamClock(
                                atual.tempoRestanteSegundos,
                                latencia
                            )

                            segundos = novoClock.segundosRestantes()
                            tempo = novoClock.formatado()
                            clock = novoClock

                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            erro = "Não foi possível interpretar a prova."
                        }
                    }

                    "prazo_esgotado" -> {
                        segundos = 0
                        tempo = "00:00"
                        encerrada = true
                    }

                    "entregue", "corrigida", "expirada", "cancelada" -> {
                        encerrada = true
                    }

                    else -> {
                        erro = "Tentativa indisponível."
                    }
                }
            } else {
                erro = result.message
            }
        }
        loading = false
    }

    LaunchedEffect(clock) {
        val atual = clock ?: return@LaunchedEffect

        while (!atual.expirado()) {
            segundos = atual.segundosRestantes()
            tempo = atual.formatado()
            delay(250)
        }

        segundos = 0
        tempo = "00:00"
        dialogo = ""
    }

    fun responder(
        questaoId: String,
        alternativaId: String?
    ) {
        if (saving || loading || encerrada ||
            clock?.expirado() != false
        ) return

        saving = true
        erro = null

        scope.launch {
            try {
                val token = SessionManager.getAccessToken(context)

                if (token.isNullOrBlank()) {
                    erro = "Sessão expirada."
                } else {
                    val result = if (alternativaId == null) {
                        AcademyExamService.limparResposta(
                            token, tentativaId, questaoId
                        )
                    } else {
                        AcademyExamService.salvarResposta(
                            token, tentativaId,
                            questaoId, alternativaId
                        )
                    }

                    if (result.success) {
                        respostas = if (alternativaId == null)
                            respostas - questaoId
                        else
                            respostas + (questaoId to alternativaId)
                    } else {
                        erro = result.message
                    }
                }
            } finally {
                saving = false
            }
        }
    }

    fun entregar() {
        if (saving || loading) return

        saving = true
        erro = null
        dialogo = ""

        scope.launch {
            try {
                val token = SessionManager.getAccessToken(context)

                if (token.isNullOrBlank()) {
                    erro = "Sessão expirada."
                } else {
                    val result =
                        AcademyExamService.entregarTentativa(
                            token, tentativaId
                        )

                    if (result.success) {
                        encerrada = true
                        clock = null
                        tentativa = null
                        onFinished()
                    } else {
                        erro = result.message
                    }
                }
            } finally {
                saving = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Avaliação digital",
            "Academia Policial PMERJ"
        )

        val atual = tentativa

        if (loading) {
            AcademyLoading("Carregando avaliação...")
        } else if (encerrada) {
            AcademyCard {
                Text(
                    "Tentativa encerrada",
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Consulte o histórico para acompanhar a situação e o resultado da avaliação."
                )
            }

            AcademyExamAction("Consultar histórico", !saving) {
                onFinished()
            }
        } else if (atual == null) {
            AcademyError(
                erro ?: "Avaliação indisponível."
            ) { reload++ }

            AcademyExamAction("Voltar", !saving, onBack)
        } else {
            val expirado = segundos == 0L
            val total = atual.questoes.size
            val questao = atual.questoes.getOrNull(indice)

            AcademyCard {
                Text(
                    atual.titulo,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Tentativa ${atual.tentativa}",
                    color = AcademySilver
                )

                HorizontalDivider()

                Text("Tempo restante", color = AcademySilver)

                Text(
                    tempo,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        segundos <= 60L -> AcademyRed
                        segundos <= 300L -> AcademyYellow
                        else -> AcademyBlue
                    }
                )

                if (expirado) {
                    Text(
                        "Tempo esgotado. Não é mais possível alterar respostas.",
                        color = AcademyRed
                    )
                }
            }

            if (atual.instrucoes.isNotBlank()) {
                AcademyCard {
                    Text("Instruções", fontWeight = FontWeight.Bold)
                    Text(atual.instrucoes)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Questão ${indice + 1} de $total")
                Text(
                    "${respostas.size} respondidas",
                    color = AcademyGreen
                )
            }

            LinearProgressIndicator(
                progress = {
                    if (total > 0)
                        (respostas.size.toFloat() / total)
                            .coerceIn(0f, 1f)
                    else 0f
                },
                modifier = Modifier.fillMaxWidth()
            )

            AcademySection("Navegação")

            atual.questoes.chunked(5).forEachIndexed { linha, grupo ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    grupo.forEachIndexed { coluna, q ->
                        val posicao = linha * 5 + coluna
                        val marcada = q.id in respostas

                        OutlinedButton(
                            enabled = !saving,
                            onClick = { indice = posicao },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (indice == posicao)
                                    AcademyBlue else AcademyPanel,
                                contentColor = when {
                                    indice == posicao ->
                                        androidx.compose.ui.graphics.Color.White
                                    marcada -> AcademyGreen
                                    else -> AcademySilver
                                }
                            )
                        ) {
                            Text("${posicao + 1}")
                        }
                    }

                    repeat(5 - grupo.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            if (questao != null) {
                AcademyCard {
                    Text(
                        "QUESTÃO ${indice + 1}",
                        color = AcademyBlue,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        questao.enunciado,
                        fontSize = 17.sp
                    )
                }

                questao.alternativas.forEachIndexed { posicao, alternativa ->
                    val marcada =
                        respostas[questao.id] == alternativa.id

                    AcademyCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = marcada,
                                enabled = !saving && !expirado,
                                onClick = {
                                    responder(
                                        questao.id,
                                        alternativa.id
                                    )
                                }
                            )

                            Text(
                                "${('A'.code + posicao).toChar()}. ${alternativa.texto}",
                                modifier = Modifier.weight(1f),
                                color = if (marcada)
                                    AcademyBlue
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (saving) {
                    Text(
                        "Processando operação...",
                        color = AcademySilver
                    )
                } else if (questao.id in respostas) {
                    Text(
                        "Resposta salva no servidor.",
                        color = AcademyGreen
                    )
                }

                AcademyExamAction(
                    "Limpar resposta",
                    !saving && !expirado &&
                        questao.id in respostas
                ) {
                    responder(questao.id, null)
                }
            }

            erro?.let { Text(it, color = AcademyRed) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    enabled = !saving && indice > 0,
                    onClick = { indice-- },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Anterior")
                }

                Button(
                    enabled = !saving && indice < total - 1,
                    onClick = { indice++ },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Próxima")
                }
            }

            HorizontalDivider()

            Button(
                enabled = !saving,
                onClick = {
                    if (expirado) entregar()
                    else dialogo = "entregar"
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (expirado) "Finalizar tentativa"
                    else "Entregar avaliação"
                )
            }

            AcademyExamAction("Sincronizar avaliação", !saving) {
                reload++
            }

            AcademyExamAction("Sair da avaliação", !saving) {
                dialogo = "sair"
            }
        }
    }

    if (dialogo.isNotBlank()) {
        val sair = dialogo == "sair"

        AlertDialog(
            onDismissRequest = { dialogo = "" },
            title = {
                Text(
                    if (sair) "Sair da avaliação?"
                    else "Entregar avaliação?"
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (sair) {
                        Text(
                            "As respostas salvas permanecerão registradas."
                        )
                        Text(
                            "O cronômetro continuará contando mesmo fora do aplicativo.",
                            color = AcademyYellow
                        )
                    } else {
                        val total = tentativa?.questoes?.size ?: 0
                        val pendentes =
                            (total - respostas.size).coerceAtLeast(0)

                        Text(
                            "Questões respondidas: ${respostas.size}/$total"
                        )

                        if (pendentes > 0) {
                            Text(
                                "Existem $pendentes questões sem resposta.",
                                color = AcademyYellow
                            )
                        }

                        Text(
                            "Após a entrega, não será possível alterar suas respostas."
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        dialogo = ""
                        if (sair) onBack()
                        else entregar()
                    }
                ) {
                    Text(
                        if (sair) "Sair"
                        else "Confirmar entrega"
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { dialogo = "" }
                ) {
                    Text("Continuar prova")
                }
            }
        )
    }
}
