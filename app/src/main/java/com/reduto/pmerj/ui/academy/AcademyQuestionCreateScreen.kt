package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch

@Composable
fun AcademyQuestionCreateScreen(
    policial: Policial,
    onCreated: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var turmas by remember {
        mutableStateOf<List<Pair<String, String>>>(emptyList())
    }

    var turmaId by remember { mutableStateOf("") }
    var enunciado by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("") }
    var dificuldade by remember { mutableStateOf("media") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var geral by remember { mutableStateOf(false) }

    LaunchedEffect(policial.id) {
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
            } else if (
                "academia.ver" !in allowed ||
                "academia.questoes" !in allowed
            ) {
                erro = "Acesso negado."
            } else {
                geral = "academia.gerenciar" in allowed

                val result =
                    AcademyClassService.listarTurmas(token, false)

                if (result.success) {
                    turmas = result.data.orEmpty().filter {
                        it.optString("situacao") in setOf(
                            "planejamento", "em_formacao"
                        )
                    }.map {
                        it.optString("id") to it.optString("nome")
                    }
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
            "Nova questão",
            "Cadastro de conteúdo avaliativo."
        )

        if (loading) {
            AcademyLoading()
        } else {
            AcademySelectField(
                label = "Destinação",
                selected = turmaId,
                options = (
                    if (geral)
                        listOf("" to "Banco institucional")
                    else emptyList()
                ) + turmas,
                enabled = !saving,
                onSelected = { turmaId = it }
            )

            OutlinedTextField(
                value = enunciado,
                onValueChange = { enunciado = it.take(4000) },
                label = { Text("Enunciado da questão") },
                minLines = 5,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = categoria,
                onValueChange = { categoria = it.take(100) },
                label = { Text("Categoria ou disciplina") },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            AcademySelectField(
                label = "Dificuldade",
                selected = dificuldade,
                options = listOf(
                    "facil" to "Fácil",
                    "media" to "Média",
                    "dificil" to "Difícil"
                ),
                enabled = !saving,
                onSelected = { dificuldade = it }
            )

            Text(
                "As alternativas e o gabarito serão definidos na próxima tela.",
                color = AcademySilver
            )

            Button(
                enabled = !saving &&
                    enunciado.trim().length >= 10 &&
                    categoria.isNotBlank() &&
                    (geral || turmaId.isNotBlank()),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    saving = true
                    erro = null

                    scope.launch {
                        try {
                            val token =
                                SessionManager.getAccessToken(context)

                            if (token.isNullOrBlank()) {
                                erro = "Sessão expirada."
                            } else {
                                val result =
                                    AcademyQuestionService.criarQuestao(
                                        token,
                                        turmaId.ifBlank { null },
                                        enunciado.trim(),
                                        categoria.trim(),
                                        dificuldade
                                    )

                                val id = result.data

                                if (result.success && id != null) {
                                    onCreated(id)
                                } else {
                                    erro = result.message
                                }
                            }
                        } finally {
                            saving = false
                        }
                    }
                }
            ) {
                Text(
                    if (saving) "Criando..."
                    else "Criar questão"
                )
            }
        }

        erro?.let { Text(it, color = AcademyRed) }

        OutlinedButton(
            enabled = !saving,
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }
    }
}
