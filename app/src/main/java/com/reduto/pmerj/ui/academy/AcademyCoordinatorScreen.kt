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

@Composable
fun AcademyCoordinatorScreen(
    policial: Policial,
    turmaId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var efetivo by remember(turmaId) {
        mutableStateOf<List<PolicialResumo>>(emptyList())
    }

    var coordenadorAtual by remember(turmaId) {
        mutableStateOf("")
    }

    var nomeAtual by remember(turmaId) {
        mutableStateOf("")
    }

    var escolhido by remember(turmaId) {
        mutableStateOf<PolicialResumo?>(null)
    }

    var busca by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var autorizado by remember { mutableStateOf(false) }
    var confirmar by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(policial.id, turmaId, reload) {
        loading = true
        autorizado = false
        erro = null
        efetivo = emptyList()
        escolhido = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val permissions =
                PermissionService.minhasPermissoes(token)

            if (!permissions.success) {
                erro = permissions.message
            } else {
                val allowed = permissions.data.orEmpty()
                    .filter { it.permitido == true }
                    .map { it.codigo }
                    .toSet()

                if (!allowed.containsAll(
                    setOf(
                        "academia.ver",
                        "academia.gerenciar",
                        "academia.turmas"
                    )
                )) {
                    erro = "Acesso negado."
                } else {
                    val classes =
                        AcademyClassService.listarTurmas(token, true)

                    val turma = classes.data.orEmpty()
                        .firstOrNull {
                            it.optString("id") == turmaId
                        }

                    if (!classes.success) {
                        erro = classes.message
                    } else if (
                        turma == null ||
                        !turma.optBoolean("pode_editar") ||
                        turma.optString("situacao") !in setOf(
                            "planejamento",
                            "em_formacao"
                        )
                    ) {
                        erro = "Turma indisponível para alteração."
                    } else {

                        coordenadorAtual =
                            turma.optString("coordenador_id")

                        nomeAtual =
                            turma.optString("coordenador_nome")

                        val result =
                            EfetivoService.listarEfetivo(token)

                        if (result.success) {
                            efetivo = result.data.orEmpty()
                                .filter {
                                    it.situacao == "ativo" &&
                                    it.id != coordenadorAtual
                                }

                            autorizado = true
                        } else {
                            erro = result.message
                        }
                    }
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
            title = "Substituir coordenador",
            description = "Transferência da responsabilidade acadêmica."
        )

        if (loading) {
            AcademyLoading()
        } else if (!autorizado) {
            AcademyError(
                message = erro ?: "Acesso negado.",
                onRetry = { reload++ }
            )
        } else {

            AcademyCard {
                Text(
                    "Coordenador atual",
                    color = AcademySilver
                )

                Text(
                    nomeAtual,
                    fontWeight = FontWeight.Bold
                )
            }

            AcademySection("Novo coordenador")

            OutlinedTextField(
                value = busca,
                onValueChange = { busca = it },
                label = { Text("Pesquisar nome ou matrícula") },
                singleLine = true,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            val filtrados = efetivo.filter {
                it.nome.contains(busca, true) ||
                it.matricula.contains(busca, true)
            }

            filtrados.take(8).forEach { item ->
                OutlinedButton(
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { escolhido = item }
                ) {
                    Text(
                        if (escolhido?.id == item.id) {
                            "✓ ${item.patente} ${item.nome}"
                        } else {
                            "${item.patente} ${item.nome}"
                        }
                    )
                }
            }

            if (filtrados.isEmpty()) {
                AcademyEmpty(
                    "Nenhum policial encontrado",
                    "Altere os termos da pesquisa."
                )
            }

            if (filtrados.size > 8) {
                Text(
                    "Refine a pesquisa para ver outros policiais.",
                    color = AcademySilver
                )
            }

            escolhido?.let { item ->
                AcademyCard {
                    Text(
                        "Novo coordenador selecionado",
                        color = AcademyGreen
                    )

                    Text(
                        "${item.patente} ${item.nome}",
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        item.matricula,
                        color = AcademySilver
                    )
                }
            }

            OutlinedTextField(
                value = motivo,
                onValueChange = {
                    motivo = it.take(2000)
                },
                label = { Text("Justificativa da substituição") },
                enabled = !saving,
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            erro?.let {
                Text(it, color = AcademyRed)
            }

            Button(
                enabled = !saving &&
                    escolhido != null &&
                    motivo.trim().length >= 10,
                modifier = Modifier.fillMaxWidth(),
                onClick = { confirmar = true }
            ) {
                Text(
                    if (saving) "Processando..."
                    else "Substituir coordenador"
                )
            }
        }

        OutlinedButton(
            enabled = !saving,
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }
    }

    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Confirmar substituição") },
            text = {
                Text(
                    "Transferir a coordenação de $nomeAtual para ${escolhido?.nome.orEmpty()}?"
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !saving && escolhido != null,
                    onClick = {
                        val novoId = escolhido?.id.orEmpty()

                        confirmar = false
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
                                        AcademyClassService.substituirCoordenador(
                                            token,
                                            turmaId,
                                            novoId,
                                            motivo.trim()
                                        )

                                    if (result.success) {
                                        onBack()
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
                    Text("Confirmar transferência")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmar = false }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
