package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import java.util.Locale

internal fun academyGrade(value: Double?): String {
    return value?.let {
        String.format(Locale("pt", "BR"), "%.2f", it)
    } ?: "—"
}

@Composable
fun AcademyReportScreen(
    policial: Policial,
    matriculaId: String? = null,
    administrativo: Boolean = false,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var boletim by remember {
        mutableStateOf<AcademyReport?>(null)
    }
    var loading by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(policial.id, matriculaId, administrativo, reload) {
        loading = true
        erro = null
        boletim = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else if (administrativo && matriculaId == null) {
            erro = "Matrícula não informada."
        } else {
            val result = if (administrativo) {
                AcademyService.consultarBoletim(
                    token, matriculaId!!
                )
            } else {
                AcademyService.meuBoletim(
                    token, matriculaId
                )
            }

            if (result.success) boletim = result.data
            else erro = result.message
        }
        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Boletim acadêmico",
            "Desempenho e acompanhamento da formação."
        )

        val item = boletim

        if (loading) {
            AcademyLoading()
        } else if (item == null) {
            AcademyError(
                erro ?: "Boletim indisponível."
            ) { reload++ }
        } else {
            AcademyCard {
                Text(
                    item.policialNome,
                    fontWeight = FontWeight.Bold
                )
                Text(item.turmaNome, color = AcademySilver)
                AcademyStatus(item.situacao)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    AcademyCard {
                        Text("Média geral")
                        Text(
                            academyGrade(item.mediaGeral),
                            fontSize = 30.sp,
                            color = AcademyBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(Modifier.weight(1f)) {
                    AcademyCard {
                        Text("Frequência")
                        Text(
                            item.frequencia?.let {
                                academyGrade(it) + "%"
                            } ?: "—",
                            fontSize = 26.sp,
                            color = AcademyGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (item.resultadosBloqueados) {
                AcademyCard {
                    Text(
                        "Resultados temporariamente indisponíveis.",
                        color = AcademyYellow
                    )
                    Text(
                        "As notas serão liberadas conforme as regras da Academia."
                    )
                }
            }

            AcademySection("Desempenho acadêmico")

            AcademyCard {
                Text("Total de avaliações: ${item.totalProvas}")
                Text("Realizadas: ${item.provasRealizadas ?: "—"}")
                Text(
                    "Aprovadas: ${item.provasAprovadas ?: "—"}",
                    color = AcademyGreen
                )
                Text(
                    "Reprovadas: ${item.provasReprovadas ?: "—"}",
                    color = AcademyRed
                )
                Text(
                    "Pendentes: ${item.provasPendentes ?: "—"}",
                    color = AcademyYellow
                )
            }

            AcademySection("Frequência")

            AcademyCard {
                Text("Presenças: ${item.presencas}")
                Text("Atrasos: ${item.atrasos}")
                Text("Ausências: ${item.ausencias}")
                Text("Justificadas: ${item.justificadas}")
                Text(
                    "Registros pendentes: ${item.frequenciasPendentes}"
                )
            }

            AcademySection("Avaliações individuais")

            if (item.avaliacoes.isEmpty()) {
                AcademyEmpty(
                    "Nenhuma avaliação",
                    "As avaliações aparecerão neste boletim."
                )
            }

            item.avaliacoes.forEach { prova ->
                AcademyCard {
                    Text(
                        prova.titulo,
                        fontWeight = FontWeight.Bold
                    )

                    AcademyStatus(prova.situacao)
                    HorizontalDivider()

                    Text(
                        "Nota mínima: ${academyGrade(prova.notaMinima)}"
                    )
                    Text(
                        "Nota original: ${academyGrade(prova.notaOriginal)}"
                    )
                    Text(
                        "Recuperação: ${academyGrade(prova.notaRecuperacao)}"
                    )
                    Text("Tentativas: ${prova.tentativas}")

                    Text(
                        "Nota final: ${academyGrade(prova.melhorNota)}",
                        color = AcademyBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            AcademyExamAction("Atualizar boletim") {
                reload++
            }
        }

        AcademyExamAction("Voltar", true, onBack)
    }
}
