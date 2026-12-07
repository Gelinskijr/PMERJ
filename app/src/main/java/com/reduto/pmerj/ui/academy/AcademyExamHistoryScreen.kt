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

@Composable
fun AcademyExamHistoryScreen(
    policial: Policial,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var registros by remember {
        mutableStateOf<List<AcademyExamHistory>>(emptyList())
    }
    var loading by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf<String?>(null) }
    var pagina by remember { mutableStateOf(0) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(policial.id, pagina, reload) {
        loading = true
        erro = null
        registros = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = AcademyExamService.meuHistorico(
                token,
                limite = 30,
                offset = pagina * 30
            )

            if (result.success) {
                registros = result.data.orEmpty()
            } else {
                erro = result.message
            }
        }
        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Histórico de avaliações",
            "Resultados e desempenho acadêmico."
        )

        if (loading) {
            AcademyLoading()
        } else if (erro != null) {
            AcademyError(erro.orEmpty()) { reload++ }
        } else {
            if (registros.isEmpty()) {
                AcademyEmpty(
                    "Nenhuma tentativa",
                    "Seu histórico aparecerá aqui."
                )
            }

            registros.forEach { item ->
                AcademyCard {
                    Text(
                        item.provaTitulo,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Tentativa ${item.tentativa}",
                        color = AcademySilver
                    )

                    AcademyStatus(item.situacao)

                    HorizontalDivider()

                    Text(
                        "Respondidas: ${item.respondidas}/${item.totalQuestoes}"
                    )

                    val nota = item.nota

                    if (nota != null) {
                        Text(
                            String.format(
                                Locale("pt", "BR"),
                                "%.2f", nota
                            ),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (item.aprovado) {
                                true -> AcademyGreen
                                false -> AcademyRed
                                null -> AcademySilver
                            }
                        )

                        item.totalAcertos?.let {
                            Text("Acertos: $it/${item.totalQuestoes}")
                        }

                        item.aprovado?.let {
                            Text(
                                if (it) "APROVADO"
                                else "REPROVADO",
                                color = if (it)
                                    AcademyGreen else AcademyRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            "Resultado ainda indisponível.",
                            color = AcademySilver
                        )
                    }

                    item.entregueEm?.let {
                        Text(
                            "Entrega: ${academyLessonDate(it)}",
                            color = AcademySilver
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    enabled = pagina > 0,
                    onClick = { pagina-- }
                ) { Text("Anterior") }

                Text("Página ${pagina + 1}")

                TextButton(
                    enabled = registros.size == 30,
                    onClick = { pagina++ }
                ) { Text("Próxima") }
            }

            AcademyExamAction("Atualizar resultados") {
                reload++
            }
        }

        AcademyExamAction("Voltar", true, onBack)
    }
}
