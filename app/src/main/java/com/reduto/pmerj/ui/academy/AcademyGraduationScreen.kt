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
fun AcademyGraduationScreen(
    policial: Policial,
    onOpenStudent: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var turmas by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }
    var alunos by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }
    var turmaId by remember { mutableStateOf("") }
    var busca by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var buscando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(policial.id, reload) {
        loading = true
        erro = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = AcademyClassService.listarTurmas(
                token, false
            )

            if (result.success) {
                turmas = result.data.orEmpty().filter {
                    it.optString("situacao") == "em_formacao"
                }

                if (turmas.none {
                    it.optString("id") == turmaId
                }) {
                    turmaId = turmas.firstOrNull()
                        ?.optString("id").orEmpty()
                }
            } else {
                turmas = emptyList()
                turmaId = ""
                erro = result.message
            }
        }
        loading = false
    }

    LaunchedEffect(turmaId, reload) {
        alunos = emptyList()

        if (turmaId.isBlank()) return@LaunchedEffect

        buscando = true
        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = AcademyClassService.listarAlunos(
                token, turmaId
            )

            if (result.success) {
                alunos = result.data.orEmpty()
            } else {
                erro = result.message
            }
        }
        buscando = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Central de formaturas",
            "Acompanhamento e conclusão da formação."
        )

        if (loading) {
            AcademyLoading()
        } else if (turmas.isEmpty()) {
            AcademyEmpty(
                "Nenhuma turma em formação",
                "As turmas disponíveis aparecerão aqui."
            )
        } else {
            AcademySelectField(
                label = "Selecionar turma",
                selected = turmaId,
                options = turmas.map {
                    it.optString("id") to it.optString("nome")
                },
                enabled = !buscando,
                onSelected = { turmaId = it }
            )

            OutlinedTextField(
                value = busca,
                onValueChange = { busca = it.take(100) },
                label = { Text("Pesquisar aluno") },
                modifier = Modifier.fillMaxWidth()
            )

            if (buscando) {
                AcademyLoading()
            } else {
                val filtrados = alunos.filter {
                    it.optString("nome").contains(busca, true) ||
                    it.optString("matricula_funcional")
                        .contains(busca, true)
                }

                AcademyCard {
                    Text("Total de alunos: ${alunos.size}")
                    Text(
                        "Em formação: " + alunos.count {
                            it.optString("situacao") == "em_formacao"
                        }
                    )
                    Text(
                        "Em recuperação: " + alunos.count {
                            it.optString("situacao") == "em_recuperacao"
                        },
                        color = AcademyYellow
                    )
                    Text(
                        "Aprovados: " + alunos.count {
                            it.optString("situacao") == "aprovado"
                        },
                        color = AcademyGreen
                    )
                    Text(
                        "Formados: " + alunos.count {
                            it.optString("situacao") == "formado"
                        }
                    )
                }

                filtrados.forEach { aluno ->
                    AcademyCard {
                        Text(
                            aluno.optString("nome"),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            aluno.optString("matricula_funcional")
                        )
                        AcademyStatus(
                            aluno.optString("situacao")
                        )

                        AcademyExamAction("Analisar formação") {
                            onOpenStudent(
                                aluno.optString("matricula_id")
                            )
                        }
                    }
                }

                if (filtrados.isEmpty()) {
                    AcademyEmpty(
                        "Nenhum aluno encontrado",
                        "Verifique a turma ou a pesquisa."
                    )
                }
            }
        }

        erro?.let { Text(it, color = AcademyRed) }

        AcademyExamAction("Atualizar informações") {
            reload++
        }

        AcademyExamAction("Voltar", true, onBack)
    }
}
