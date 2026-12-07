package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import org.json.JSONObject

@Composable
fun AcademyLessonsScreen(
    policial: Policial,
    administrativo: Boolean,
    onCreate: () -> Unit,
    onOpenLesson: (JSONObject) -> Unit
) {
    val context = LocalContext.current

    var aulas by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }

    var loading by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf<String?>(null) }
    var busca by remember { mutableStateOf("") }
    var filtro by remember { mutableStateOf("") }
    var podeCriar by remember { mutableStateOf(false) }
    var pagina by remember { mutableStateOf(0) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(policial.id, administrativo, pagina, reload) {
        loading = true
        erro = null
        aulas = emptyList()
        podeCriar = false

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val permissions =
                PermissionService.minhasPermissoes(token)

            val allowed = permissions.data.orEmpty()
                .filter { it.permitido == true }
                .map { it.codigo }.toSet()

            if (!permissions.success) {
                erro = permissions.message
            } else if ("academia.ver" !in allowed) {
                erro = "Acesso negado."
            } else if (
                administrativo &&
                allowed.intersect(
                    setOf("academia.aulas", "academia.frequencia")
                ).isEmpty()
            ) {
                erro = "Acesso administrativo negado."
            } else {
                podeCriar = administrativo &&
                    "academia.aulas" in allowed

                val result =
                    AcademyAttendanceService.listarAulas(
                        token,
                        limite = 30,
                        offset = pagina * 30
                    )

                if (result.success) {
                    aulas = result.data.orEmpty()
                } else {
                    erro = result.message
                }
            }
        }

        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            title = if (administrativo)
                "Gestão de aulas" else "Minhas aulas",
            description = "Calendário de formação policial."
        )

        if (podeCriar && !loading) {
            Button(
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Agendar nova aula")
            }
        }

        OutlinedTextField(
            value = busca,
            onValueChange = { busca = it },
            label = { Text("Pesquisar nesta página") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        AcademySelectField(
            label = "Situação",
            selected = filtro,
            options = listOf(
                "" to "Todas",
                "agendada" to "Agendadas",
                "em_andamento" to "Em andamento",
                "concluida" to "Concluídas",
                "cancelada" to "Canceladas"
            ),
            onSelected = { filtro = it }
        )

        if (loading) {
            AcademyLoading()
        } else if (erro != null) {
            AcademyError(erro.orEmpty()) { reload++ }
        } else {
            val filtradas = aulas.filter {
                (filtro.isBlank() ||
                    it.optString("situacao") == filtro) &&
                (
                    it.optString("titulo").contains(busca, true) ||
                    it.optString("turma_nome").contains(busca, true)
                )
            }

            if (filtradas.isEmpty()) {
                AcademyEmpty(
                    "Nenhuma aula encontrada",
                    "Não existem aulas nesta página para os filtros."
                )
            }

            filtradas.forEach { aula ->
                AcademyCard {
                    Text(
                        aula.optString("titulo"),
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        aula.optString("turma_nome"),
                        color = AcademyBlue
                    )

                    AcademyStatus(aula.optString("situacao"))

                    Text(
                        "Instrutor: ${aula.optString("instrutor_nome")}",
                        color = AcademySilver
                    )

                    Text(
                        academyLessonDate(
                            aula.optString("inicio_previsto")
                        )
                    )

                    Text(
                        "Duração: ${aula.optInt("duracao_minutos")} min",
                        color = AcademySilver
                    )

                    OutlinedButton(
                        onClick = { onOpenLesson(aula) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Consultar aula")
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
                    enabled = aulas.size == 30,
                    onClick = { pagina++ }
                ) { Text("Próxima") }
            }

            OutlinedButton(
                onClick = { reload++ },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Atualizar aulas")
            }
        }
    }
}

internal fun academyLessonDate(value: String): String {
    return try {
        val date = java.text.SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss",
            java.util.Locale.US
        ).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }

        val normalized = value.replace(
            Regex("\\.\\d+"),
            ""
        )

        val parser = java.text.SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            java.util.Locale.US
        )

        val parsed = parser.parse(normalized)
            ?: return value

        java.text.SimpleDateFormat(
            "dd/MM/yyyy 'às' HH:mm",
            java.util.Locale("pt", "BR")
        ).apply {
            timeZone = java.util.TimeZone.getTimeZone(
                "America/Sao_Paulo"
            )
        }.format(parsed)
    } catch (e: Exception) {
        value
    }
}
