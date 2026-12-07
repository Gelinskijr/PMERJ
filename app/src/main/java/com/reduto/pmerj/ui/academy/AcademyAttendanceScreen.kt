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
import org.json.JSONObject
import java.util.Locale

@Composable
fun AcademyAttendanceScreen(
    policial: Policial,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var registros by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }

    var boletim by remember {
        mutableStateOf<AcademyReport?>(null)
    }

    var loading by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf<String?>(null) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var filtro by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(policial.id, reload) {
        loading = true
        erro = null
        aviso = null
        registros = emptyList()
        boletim = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result =
                AcademyAttendanceService.minhaFrequencia(token)

            if (result.success) {
                registros = result.data.orEmpty()

                val report = AcademyService.meuBoletim(token)

                if (report.success) {
                    boletim = report.data
                } else {
                    aviso = "Resumo acadêmico indisponível."
                }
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
            "Minha frequência",
            "Acompanhamento das atividades acadêmicas."
        )

        if (loading) {
            AcademyLoading()
        } else if (erro != null) {
            AcademyError(erro.orEmpty()) { reload++ }
        } else {
            boletim?.let { report ->
                AcademyCard {
                    Text(
                        report.turmaNome,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        report.frequencia?.let {
                            String.format(
                                Locale("pt", "BR"), "%.1f%%", it
                            )
                        } ?: "Sem frequência calculada",
                        color = AcademyBlue,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text("Frequência oficial da matrícula")

                    HorizontalDivider()

                    Text(
                        "Presenças: ${report.presencas}",
                        color = AcademyGreen
                    )

                    Text(
                        "Ausências: ${report.ausencias}",
                        color = AcademyRed
                    )

                    Text(
                        "Atrasos: ${report.atrasos}",
                        color = AcademyYellow
                    )

                    Text("Justificadas: ${report.justificadas}")

                    Text(
                        "Registros pendentes: ${report.frequenciasPendentes}",
                        color = AcademySilver
                    )
                }
            }

            aviso?.let { Text(it, color = AcademyYellow) }

            AcademySection("Histórico de frequência")

            AcademySelectField(
                label = "Filtrar registros",
                selected = filtro,
                options = listOf(
                    "" to "Todos",
                    "presente" to "Presenças",
                    "ausente" to "Ausências",
                    "atrasado" to "Atrasos",
                    "justificado" to "Justificadas"
                ),
                onSelected = { filtro = it }
            )

            val filtrados = registros.filter {
                filtro.isBlank() ||
                    it.optString("situacao") == filtro
            }

            if (filtrados.isEmpty()) {
                AcademyEmpty(
                    "Nenhum registro",
                    "Não existem registros para o filtro selecionado."
                )
            }

            filtrados.forEach { registro ->
                AcademyCard {
                    Text(
                        registro.optString("titulo"),
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        registro.optString("turma_nome"),
                        color = AcademySilver
                    )

                    Text(
                        academyLessonDate(
                            registro.optString("inicio_previsto")
                        )
                    )

                    val status = registro.optString("situacao")

                    Text(
                        academyAttendanceLabel(status),
                        fontWeight = FontWeight.Bold,
                        color = when (status) {
                            "presente" -> AcademyGreen
                            "ausente" -> AcademyRed
                            "atrasado" -> AcademyYellow
                            else -> AcademyBlue
                        }
                    )

                    val observacao = registro.optString("observacao")
                        .takeUnless { it == "null" }
                        .orEmpty()

                    if (observacao.isNotBlank()) {
                        Text(
                            "Observação: $observacao",
                            color = AcademySilver
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { reload++ },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Atualizar frequência")
            }
        }

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }
    }
}
