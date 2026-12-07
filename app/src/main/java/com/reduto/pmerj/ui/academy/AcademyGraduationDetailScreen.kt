package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun AcademyGraduationDetailScreen(
    matriculaId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var boletim by remember {
        mutableStateOf<AcademyReport?>(null)
    }
    var analise by remember {
        mutableStateOf<JSONObject?>(null)
    }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var acao by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(matriculaId, reload) {
        loading = true
        erro = null
        boletim = null
        analise = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val report = AcademyService.consultarBoletim(
                token, matriculaId
            )
            val check = AcademyService.consultarAprovacao(
                token, matriculaId
            )

            if (report.success && check.success) {
                boletim = report.data
                analise = check.data
            } else {
                erro = if (!report.success)
                    report.message else check.message
            }
        }
        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Análise de formação",
            "Validação dos requisitos acadêmicos."
        )

        val aluno = boletim
        val requisitos = analise

        if (loading) {
            AcademyLoading()
        } else if (aluno == null || requisitos == null) {
            AcademyError(
                erro ?: "Análise indisponível."
            ) { reload++ }
        } else {
            val apto = requisitos.optBoolean("apto")
            val status = aluno.situacao

            AcademyCard {
                Text(aluno.policialNome)
                Text(aluno.turmaNome)
                AcademyStatus(status)

                Text(
                    "Média: ${academyGrade(aluno.mediaGeral)}"
                )
                Text(
                    "Frequência: ${academyGrade(aluno.frequencia)}%"
                )
            }

            AcademyCard {
                Text(
                    if (apto) "REQUISITOS ATENDIDOS"
                    else "REQUISITOS NÃO ATENDIDOS",
                    color = if (apto) AcademyGreen else AcademyRed
                )

                Text(
                    "Média exigida: ${requisitos.optDouble("media_minima")}"
                )
                Text(
                    "Frequência exigida: ${requisitos.optDouble("frequencia_minima")}%"
                )

                val pendencias =
                    requisitos.optJSONArray("pendencias")

                if (pendencias != null) {
                    for (i in 0 until pendencias.length()) {
                        Text(
                            "• ${pendencias.optString(i)}",
                            color = AcademyYellow
                        )
                    }
                }
            }

            if (status in setOf("em_formacao", "em_recuperacao")) {
                AcademyExamAction("Aprovar aluno", apto && !saving) {
                    motivo = ""
                    acao = "aprovado"
                }

                AcademyExamAction("Reprovar aluno", !saving) {
                    motivo = ""
                    acao = "reprovado"
                }

                if (status == "em_formacao") {
                    AcademyExamAction("Encaminhar para recuperação", !saving) {
                        motivo = ""
                        acao = "em_recuperacao"
                    }
                } else {
                    AcademyExamAction("Retornar à formação", !saving) {
                        motivo = ""
                        acao = "em_formacao"
                    }
                }
            }

            if (status == "aprovado") {
                Button(
                    enabled = apto && !saving,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { acao = "formar" }
                ) {
                    Text("Concluir formação e emitir certificado")
                }
            }

            erro?.let { Text(it, color = AcademyRed) }

            AcademyExamAction("Atualizar análise", !saving) {
                reload++
            }
        }

        AcademyExamAction("Voltar", !saving, onBack)
    }

    if (acao.isNotBlank()) {
        val formando = acao == "formar"

        AlertDialog(
            onDismissRequest = {
                if (!saving) acao = ""
            },
            title = {
                Text(
                    if (formando) "Concluir formação?"
                    else "Alterar situação acadêmica?"
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (formando) {
                        Text(
                            "Será emitido um certificado digital de conclusão."
                        )
                        Text(
                            "A patente do policial não será alterada automaticamente.",
                            color = AcademyYellow
                        )
                    } else {
                        Text("Nova situação:")
                        AcademyStatus(acao)

                        OutlinedTextField(
                            value = motivo,
                            onValueChange = {
                                motivo = it.take(2000)
                            },
                            enabled = !saving,
                            label = { Text("Justificativa") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving &&
                        (formando || motivo.trim().length >= 10),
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
                                    val result = if (operacao == "formar") {
                                        AcademyService.formarAluno(
                                            token, matriculaId
                                        )
                                    } else {
                                        AcademyService.definirSituacaoAluno(
                                            token,
                                            matriculaId,
                                            operacao,
                                            motivo.trim()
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
                    Text(
                        if (saving) "Processando..."
                        else "Confirmar"
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !saving,
                    onClick = { acao = "" }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
