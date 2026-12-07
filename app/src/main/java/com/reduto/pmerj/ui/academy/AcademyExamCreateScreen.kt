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
fun AcademyExamCreateScreen(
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
    var titulo by remember { mutableStateOf("") }
    var quantidade by remember { mutableStateOf("10") }
    var tipo by remember { mutableStateOf("regular") }
    var geral by remember { mutableStateOf(false) }
    var recuperacao by remember { mutableStateOf(false) }
    var autorizado by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(policial.id) {
        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val permissions = PermissionService.minhasPermissoes(token)
            val allowed = permissions.data.orEmpty()
                .filter { it.permitido == true }
                .map { it.codigo }.toSet()

            autorizado = permissions.success &&
                "academia.ver" in allowed &&
                "academia.provas" in allowed

            geral = autorizado &&
                "academia.gerenciar" in allowed

            recuperacao = autorizado &&
                "academia.recuperacao" in allowed

            if (!autorizado) {
                erro = "Acesso negado."
            } else {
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
            "Nova avaliação",
            "Criação de prova teórica digital."
        )

        if (loading) {
            AcademyLoading()
        } else if (autorizado) {
            OutlinedTextField(
                value = titulo,
                onValueChange = { titulo = it.take(150) },
                label = { Text("Título da prova") },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            AcademySelectField(
                label = "Tipo de avaliação",
                selected = tipo,
                options = listOf("regular" to "Regular") +
                    if (recuperacao)
                        listOf("recuperacao" to "Recuperação")
                    else emptyList(),
                enabled = !saving,
                onSelected = {
                    tipo = it
                    if (tipo == "recuperacao") turmaId = ""
                }
            )

            AcademySelectField(
                label = "Turma de origem",
                selected = turmaId,
                options = (
                    if (geral && tipo == "regular")
                        listOf("" to "Prova institucional")
                    else emptyList()
                ) + turmas,
                enabled = !saving,
                onSelected = { turmaId = it }
            )

            OutlinedTextField(
                value = quantidade,
                onValueChange = {
                    quantidade = it.filter(Char::isDigit).take(3)
                },
                label = { Text("Quantidade de questões") },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                "A prova será criada como rascunho.",
                color = AcademySilver
            )

            val total = quantidade.toIntOrNull()

            Button(
                enabled = !saving &&
                    titulo.trim().length >= 5 &&
                    total != null && total in 1..100 &&
                    (
                        turmaId.isNotBlank() ||
                        (geral && tipo == "regular")
                    ),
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
                                    AcademyExamService.criarProva(
                                        token,
                                        turmaId.ifBlank { null },
                                        titulo.trim(),
                                        total!!,
                                        tipo
                                    )

                                val id = result.data

                                if (result.success && id != null)
                                    onCreated(id)
                                else erro = result.message
                            }
                        } finally {
                            saving = false
                        }
                    }
                }
            ) {
                Text(if (saving) "Criando..." else "Criar avaliação")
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
