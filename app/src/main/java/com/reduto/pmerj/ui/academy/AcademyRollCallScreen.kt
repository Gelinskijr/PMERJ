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
import org.json.JSONObject

@Composable
fun AcademyRollCallScreen(
    aulaId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var alunos by remember(aulaId) {
        mutableStateOf<List<JSONObject>>(emptyList())
    }

    var selecionado by remember {
        mutableStateOf<JSONObject?>(null)
    }

    var situacao by remember { mutableStateOf("") }
    var observacao by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(aulaId, reload) {
        loading = true
        erro = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            alunos = emptyList()
            erro = "Sessão expirada."
        } else {
            val result =
                AcademyAttendanceService.listarChamada(
                    token, aulaId
                )

            if (result.success) {
                alunos = result.data.orEmpty()
            } else {
                alunos = emptyList()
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
            "Chamada digital",
            "Registro individual de frequência."
        )

        if (loading) {
            AcademyLoading()
        } else if (erro != null) {
            AcademyError(erro.orEmpty()) { reload++ }
        } else {
            AcademyCard {
                Text("Total de alunos: ${alunos.size}")

                Text(
                    "Registrados: ${
                        alunos.count { it.optBoolean("registrado") }
                    }",
                    color = AcademyGreen
                )

                Text(
                    "Pendentes: ${
                        alunos.count { !it.optBoolean("registrado") }
                    }",
                    color = AcademyYellow
                )
            }

            if (alunos.isEmpty()) {
                AcademyEmpty(
                    "Nenhum aluno",
                    "Não existem matrículas disponíveis para chamada."
                )
            }

            alunos.forEach { aluno ->
                AcademyCard {
                    Text(
                        aluno.optString("nome"),
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        aluno.optString("matricula_funcional"),
                        color = AcademySilver
                    )

                    val registrado =
                        aluno.optBoolean("registrado")

                    Text(
                        if (registrado) {
                            academyAttendanceLabel(
                                aluno.optString("situacao")
                            )
                        } else {
                            "PENDENTE"
                        },
                        color = if (registrado)
                            AcademyBlue else AcademyYellow
                    )

                    OutlinedButton(
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            selecionado = aluno
                            situacao = aluno.optString("situacao")
                                .takeIf {
                                    it in setOf(
                                        "presente", "ausente",
                                        "atrasado", "justificado"
                                    )
                                }.orEmpty()

                            observacao =
                                aluno.optString("observacao")
                                    .takeUnless { it == "null" }
                                    .orEmpty()
                        }
                    ) {
                        Text(
                            if (registrado) "Alterar registro"
                            else "Registrar frequência"
                        )
                    }
                }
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

    val aluno = selecionado

    if (aluno != null) {
        AlertDialog(
            onDismissRequest = {
                if (!saving) selecionado = null
            },
            title = { Text(aluno.optString("nome")) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AcademySelectField(
                        label = "Frequência",
                        selected = situacao,
                        options = listOf(
                            "presente" to "Presente",
                            "ausente" to "Ausente",
                            "atrasado" to "Atrasado",
                            "justificado" to "Justificado"
                        ),
                        enabled = !saving,
                        onSelected = { situacao = it }
                    )

                    OutlinedTextField(
                        value = observacao,
                        onValueChange = {
                            observacao = it.take(1000)
                        },
                        label = { Text("Observação") },
                        enabled = !saving
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving && situacao.isNotBlank(),
                    onClick = {
                        saving = true

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    erro = "Sessão expirada."
                                } else {
                                    val result =
                                        AcademyAttendanceService.registrarFrequencia(
                                            token,
                                            aulaId,
                                            aluno.optString("matricula_id"),
                                            situacao,
                                            observacao.trim()
                                        )

                                    if (result.success) reload++
                                    else erro = result.message
                                }

                                selecionado = null
                            } finally {
                                saving = false
                            }
                        }
                    }
                ) {
                    Text(if (saving) "Salvando..." else "Salvar")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !saving,
                    onClick = { selecionado = null }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

internal fun academyAttendanceLabel(value: String): String {
    return when (value) {
        "presente" -> "Presente"
        "ausente" -> "Ausente"
        "atrasado" -> "Atrasado"
        "justificado" -> "Justificado"
        else -> "Pendente"
    }
}
