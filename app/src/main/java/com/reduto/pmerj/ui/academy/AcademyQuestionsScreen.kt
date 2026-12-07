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
fun AcademyQuestionsScreen(
    policial: Policial,
    onCreate: () -> Unit,
    onOpenQuestion: (String) -> Unit
) {
    val context = LocalContext.current

    var questoes by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }

    var busca by remember { mutableStateOf("") }
    var pesquisa by remember { mutableStateOf("") }
    var dificuldade by remember { mutableStateOf("") }
    var arquivadas by remember { mutableStateOf(false) }
    var pagina by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(
        policial.id, pesquisa, dificuldade,
        arquivadas, pagina, reload
    ) {
        loading = true
        erro = null
        questoes = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = AcademyQuestionService.listarQuestoes(
                token = token,
                dificuldade = dificuldade.ifBlank { null },
                busca = pesquisa,
                incluirArquivadas = arquivadas,
                limite = 30,
                offset = pagina * 30
            )

            if (result.success) {
                questoes = result.data.orEmpty()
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
            "Banco de questões",
            "Gerenciamento das avaliações teóricas."
        )

        Button(
            enabled = !loading && erro == null,
            onClick = onCreate,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cadastrar questão")
        }

        OutlinedTextField(
            value = busca,
            onValueChange = { busca = it.take(150) },
            label = { Text("Pesquisar questões") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedButton(
            onClick = {
                pagina = 0
                pesquisa = busca.trim()
                reload++
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Pesquisar")
        }

        AcademySelectField(
            label = "Dificuldade",
            selected = dificuldade,
            options = listOf(
                "" to "Todas",
                "facil" to "Fácil",
                "media" to "Média",
                "dificil" to "Difícil"
            ),
            onSelected = {
                pagina = 0
                dificuldade = it
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Incluir arquivadas")

            Switch(
                checked = arquivadas,
                onCheckedChange = {
                    pagina = 0
                    arquivadas = it
                }
            )
        }

        if (loading) {
            AcademyLoading()
        } else if (erro != null) {
            AcademyError(erro.orEmpty()) { reload++ }
        } else {
            if (questoes.isEmpty()) {
                AcademyEmpty(
                    "Nenhuma questão",
                    "Cadastre questões para montar as avaliações."
                )
            }

            questoes.forEach { questao ->
                AcademyCard {
                    Text(
                        "Questão ${questao.optLong("numero")}",
                        color = AcademyBlue
                    )

                    Text(
                        questao.optString("enunciado"),
                        fontWeight = FontWeight.Bold,
                        maxLines = 4
                    )

                    Text(
                        questao.optString("categoria"),
                        color = AcademySilver
                    )

                    Text(
                        academyDifficultyLabel(
                            questao.optString("dificuldade")
                        )
                    )

                    AcademyStatus(
                        questao.optString("situacao")
                    )

                    OutlinedButton(
                        onClick = {
                            onOpenQuestion(
                                questao.optString("id")
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Consultar questão")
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
                    enabled = questoes.size == 30,
                    onClick = { pagina++ }
                ) { Text("Próxima") }
            }
        }
    }
}

internal fun academyDifficultyLabel(value: String): String {
    return when (value) {
        "facil" -> "Fácil"
        "media" -> "Média"
        "dificil" -> "Difícil"
        else -> value
    }
}
