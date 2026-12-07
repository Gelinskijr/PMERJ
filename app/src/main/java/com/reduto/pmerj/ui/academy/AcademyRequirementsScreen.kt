package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch

@Composable
fun AcademyRequirementsScreen(
    policial: Policial,
    turmaId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var media by remember(turmaId) {
        mutableStateOf("7.0")
    }

    var frequencia by remember(turmaId) {
        mutableStateOf("75")
    }

    var todasProvas by remember {
        mutableStateOf(true)
    }

    var aprovacaoIndividual by remember {
        mutableStateOf(true)
    }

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
                        "academia.formar"
                    )
                )) {
                    erro = "Acesso negado."
                } else {
                    val result =
                        AcademyClassService.listarTurmas(token, true)

                    val turma = result.data.orEmpty()
                        .firstOrNull {
                            it.optString("id") == turmaId
                        }

                    if (!result.success) {
                        erro = result.message
                    } else if (
                        turma?.optString("situacao") != "planejamento"
                    ) {
                        erro = "A turma precisa estar em planejamento."
                    } else {
                        autorizado = true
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
            title = "Requisitos de formação",
            description = "Critérios obrigatórios para aprovação acadêmica."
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
                    "Critérios acadêmicos",
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Os campos apresentam valores padrão, não necessariamente os critérios atualmente salvos. Revise todos antes de confirmar.",
                    color = AcademyYellow
                )
            }

            OutlinedTextField(
                value = media,
                onValueChange = { media = it.take(5) },
                label = { Text("Média mínima (0 a 10)") },
                singleLine = true,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = frequencia,
                onValueChange = { frequencia = it.take(6) },
                label = { Text("Frequência mínima (%)") },
                singleLine = true,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            AcademyCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            "Exigir todas as provas",
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "O aluno deverá realizar todas as avaliações obrigatórias.",
                            color = AcademySilver
                        )
                    }

                    Switch(
                        checked = todasProvas,
                        enabled = !saving,
                        onCheckedChange = { todasProvas = it }
                    )
                }
            }

            AcademyCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            "Aprovação individual",
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Exigir aprovação em cada avaliação.",
                            color = AcademySilver
                        )
                    }

                    Switch(
                        checked = aprovacaoIndividual,
                        enabled = !saving,
                        onCheckedChange = {
                            aprovacaoIndividual = it
                        }
                    )
                }
            }

            AcademyCard {
                Text(
                    "Importante",
                    color = AcademyYellow,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "A aprovação acadêmica não promove automaticamente o recruta. A promoção funcional permanece sob responsabilidade do comando.",
                    color = AcademySilver
                )
            }

            erro?.let {
                Text(it, color = AcademyRed)
            }

            Button(
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val nota = media.replace(",", ".")
                        .toDoubleOrNull()

                    val percentual = frequencia.replace(",", ".")
                        .toDoubleOrNull()

                    if (
                        nota == null ||
                        nota !in 0.0..10.0
                    ) {
                        erro = "Informe uma média entre 0 e 10."
                    } else if (
                        percentual == null ||
                        percentual !in 0.0..100.0
                    ) {
                        erro = "Informe uma frequência entre 0 e 100."
                    } else {
                        erro = null
                        confirmar = true
                    }
                }
            ) {
                Text(
                    if (saving) "Salvando..."
                    else "Salvar requisitos"
                )
            }
        }

        OutlinedButton(
            onClick = onBack,
            enabled = !saving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }
    }

    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Confirmar requisitos") },
            text = {
                Text(
                    "Média mínima: $media\n" +
                    "Frequência mínima: $frequencia%\n" +
                    "Todas as provas: ${if (todasProvas) "Sim" else "Não"}\n" +
                    "Aprovação individual: ${if (aprovacaoIndividual) "Sim" else "Não"}\n\n" +
                    "Os critérios anteriores serão substituídos."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        confirmar = false
                        saving = true

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    erro = "Sessão expirada."
                                } else {
                                    val result =
                                        AcademyClassService.configurarFormacao(
                                            token,
                                            turmaId,
                                            media.replace(",", ".").toDouble(),
                                            frequencia.replace(",", ".").toDouble(),
                                            todasProvas,
                                            aprovacaoIndividual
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
                    Text("Confirmar")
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
