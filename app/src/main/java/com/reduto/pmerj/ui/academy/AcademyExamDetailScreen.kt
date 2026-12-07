package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun AcademyExamDetailScreen(
    provaId: String,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var prova by remember(provaId) {
        mutableStateOf<JSONObject?>(null)
    }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var acao by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(provaId, reload) {
        loading = true
        erro = null
        prova = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = AcademyExamService.consultarProva(
                token, provaId
            )
            if (result.success) prova = result.data
            else erro = result.message
        }

        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Central da avaliação",
            "Gerenciamento e aplicação de provas."
        )

        val item = prova

        if (loading) {
            AcademyLoading()
        } else if (item == null) {
            AcademyError(erro ?: "Prova indisponível.") { reload++ }
        } else {
            val status = item.optString("situacao")
            val editavel = item.optBoolean("pode_editar") &&
                status == "rascunho"

            val questoes = academyExamObjects(item, "questoes")
            val turmas = academyExamObjects(item, "turmas")
            val quantidade = item.optInt("quantidade_questoes")

            AcademyCard {
                Text(
                    item.optString("titulo"),
                    fontWeight = FontWeight.Bold
                )
                AcademyStatus(status)
                Text(item.optString("descricao"))
                HorizontalDivider()
                Text("Questões: ${questoes.size}/$quantidade")
                Text("Turmas vinculadas: ${turmas.size}")
                Text("Duração: ${item.optInt("duracao_minutos")} min")
                Text("Nota mínima: ${item.optDouble("nota_minima")}")
                Text("Tentativas: ${item.optInt("max_tentativas")}")
                Text(
                    "Abertura: " + academyLessonDate(
                        item.optString("disponivel_de")
                    )
                )
                Text(
                    "Encerramento: " + academyLessonDate(
                        item.optString("disponivel_ate")
                    )
                )
            }

            if (editavel) {
                AcademySection("Montagem da avaliação")

                AcademyExamAction("Configurar avaliação", !saving) {
                    onNavigate("academia_prova_config")
                }

                AcademyExamAction("Selecionar questões", !saving) {
                    onNavigate("academia_prova_questoes")
                }

                AcademyExamAction("Distribuir para turmas", !saving) {
                    onNavigate("academia_prova_turmas")
                }

                if (item.optString("tipo") == "recuperacao") {
                    AcademyExamAction("Vincular prova original", !saving) {
                        onNavigate("academia_prova_recuperacao")
                    }
                }

                Button(
                    enabled = !saving &&
                        questoes.size == quantidade &&
                        turmas.isNotEmpty(),
                    onClick = { acao = "publicar" },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Publicar avaliação")
                }
            }

            AcademySection("Questões vinculadas")

            questoes.forEachIndexed { index, q ->
                AcademyCard {
                    Text("Questão ${index + 1}", color = AcademyBlue)
                    Text(q.optString("enunciado"))
                }
            }

            AcademySection("Turmas autorizadas")

            turmas.forEach {
                AcademyCard {
                    Text(it.optString("nome"))
                }
            }

            if (status == "publicada") {
                AcademyExamAction("Encerrar avaliação", !saving) {
                    acao = "encerrada"
                }
            }

            if (status in setOf("rascunho", "publicada")) {
                AcademyExamAction("Cancelar avaliação", !saving) {
                    motivo = ""
                    acao = "cancelada"
                }
            }

            if (status in setOf("encerrada", "cancelada")) {
                AcademyExamAction("Arquivar avaliação", !saving) {
                    acao = "arquivada"
                }
            }

            erro?.let { Text(it, color = AcademyRed) }

            AcademyExamAction("Atualizar informações", !saving) {
                reload++
            }
        }

        AcademyExamAction("Voltar", !saving, onBack)
    }

    if (acao.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { if (!saving) acao = "" },
            title = { Text("Confirmar operação") },
            text = {
                Column {
                    Text(
                        when (acao) {
                            "publicar" ->
                                "A prova ficará disponível conforme o período configurado."
                            "encerrada" ->
                                "O encerramento depende do prazo definido no servidor."
                            "cancelada" ->
                                "A avaliação será cancelada."
                            else ->
                                "A avaliação será arquivada."
                        }
                    )

                    if (acao == "cancelada") {
                        OutlinedTextField(
                            value = motivo,
                            onValueChange = { motivo = it.take(2000) },
                            label = { Text("Justificativa") },
                            enabled = !saving
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving &&
                        (acao != "cancelada" || motivo.trim().length >= 10),
                    onClick = {
                        val operacao = acao
                        saving = true
                        erro = null

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    erro = "Sessão expirada."
                                } else {
                                    val result = if (operacao == "publicar") {
                                        AcademyExamService.publicarProva(
                                            token, provaId
                                        )
                                    } else {
                                        AcademyExamService.alterarSituacaoProva(
                                            token, provaId,
                                            operacao, motivo.trim()
                                        )
                                    }

                                    if (result.success) reload++
                                    else erro = result.message
                                }
                                acao = ""
                            } finally {
                                saving = false
                            }
                        }
                    }
                ) {
                    Text(if (saving) "Processando..." else "Confirmar")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !saving,
                    onClick = { acao = "" }
                ) { Text("Voltar") }
            }
        )
    }
}

internal fun academyExamObjects(
    item: JSONObject,
    campo: String
): List<JSONObject> {
    val array = item.optJSONArray(campo) ?: return emptyList()
    return (0 until array.length()).mapNotNull {
        array.optJSONObject(it)
    }
}

@Composable
internal fun AcademyExamAction(
    titulo: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    OutlinedButton(
        enabled = enabled,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(titulo)
    }
}
