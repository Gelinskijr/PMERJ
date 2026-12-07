package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun AcademyClassDetailScreen(
    policial: Policial,
    turmaId: String,
    onEdit: (JSONObject) -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var turma by remember(turmaId) {
        mutableStateOf<JSONObject?>(null)
    }

    var allowed by remember(turmaId) {
        mutableStateOf<Set<String>>(emptySet())
    }

    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var mensagem by remember { mutableStateOf<String?>(null) }
    var acao by remember { mutableStateOf<String?>(null) }
    var motivo by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(policial.id, turmaId, reload) {

        loading = true
        erro = null
        turma = null
        allowed = emptySet()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val permissions =
                PermissionService.minhasPermissoes(token)

            if (!permissions.success) {
                erro = permissions.message
            } else {
                allowed = permissions.data.orEmpty()
                    .filter { it.permitido == true }
                    .map { it.codigo }.toSet()

                if ("academia.ver" !in allowed) {
                    erro = "Acesso negado."
                } else {
                    val result = AcademyClassService.listarTurmas(
                        token, true
                    )

                    if (result.success) {
                        turma = result.data.orEmpty()
                            .firstOrNull {
                                it.optString("id") == turmaId
                            }

                        if (turma == null) {
                            erro = "Turma indisponível."
                        }
                    } else {
                        erro = result.message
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
            title = "Detalhes da turma",
            description = "Acompanhamento da formação acadêmica."
        )

        val atual = turma

        if (loading) {
            AcademyLoading()
        } else if (atual == null) {
            AcademyError(
                message = erro ?: "Turma não encontrada.",
                onRetry = { reload++ }
            )
        } else {

            val situacao = atual.optString("situacao")
            val aberta = situacao in setOf(
                "planejamento", "em_formacao"
            )

            val podeEditar =
                aberta && atual.optBoolean("pode_editar")

            val admin = "academia.gerenciar" in allowed

            AcademyCard {

                Text(
                    text = "TURMA %04d".format(
                        atual.optLong("numero")
                    ),
                    color = AcademyBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = atual.optString("nome"),
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                AcademyStatus(situacao)

                Text(
                    atual.optString("descricao"),
                    color = AcademySilver
                )

                HorizontalDivider(
                    color = AcademySilver.copy(alpha = 0.15f)
                )

                Text(
                    "Coordenador: ${
                        atual.optString("coordenador_nome")
                    }",
                    color = AcademySilver
                )

                Text(
                    "Capacidade: ${
                        atual.optInt("limite_alunos")
                    } alunos",
                    color = AcademySilver
                )

                Text(
                    "Instrutores: ${
                        atual.optLong("total_instrutores")
                    }",
                    color = AcademySilver
                )

                Text(
                    "Início: ${
                        academyDisplayDate(atual.optString("data_inicio"))
                    }",
                    color = AcademySilver
                )

                Text(
                    "Previsão de término: ${
                        academyDisplayDate(
                            atual.optString("data_previsao_fim")
                        )
                    }",
                    color = AcademySilver
                )
            }

            mensagem?.let {
                Text(it, color = AcademyGreen)
            }

            erro?.let {
                Text(it, color = AcademyRed)
            }

            AcademySection("Organização da turma")

            if (podeEditar && !saving) {
                AcademyOption(
                    title = "Editar informações",
                    description = "Nome, descrição, datas e capacidade",
                    icon = Icons.Default.Edit,
                    onClick = { onEdit(atual) }
                )
            }

            AcademyOption(
                title = "Instrutores",
                description = "Equipe responsável pela formação",
                icon = Icons.Default.Person,
                onClick = {
                    if (!saving) {
                        onNavigate("academia_turma_instrutores")
                    }
                }
            )

            AcademyOption(
                title = "Alunos e matrículas",
                description = "Consultar integrantes da turma",
                icon = Icons.Default.List,
                onClick = {
                    if (!saving) {
                        onNavigate("academia_turma_alunos")
                    }
                }
            )

            if (
                admin &&
                "academia.formar" in allowed &&
                situacao == "planejamento"
            ) {
                AcademyOption(
                    title = "Requisitos de formação",
                    description = "Média mínima e frequência obrigatória",
                    icon = Icons.Default.Settings,
                    onClick = {
                        if (!saving) {
                            onNavigate("academia_turma_requisitos")
                        }
                    }
                )
            }

            if (admin && podeEditar) {

                AcademyOption(
                    title = "Substituir coordenador",
                    description = "Alterar a coordenação responsável",
                    icon = Icons.Default.Refresh,
                    onClick = {
                        if (!saving) {
                            onNavigate("academia_turma_coordenador")
                        }
                    }
                )
            }

            if (aberta) {
                AcademySection("Controle da formação")
            }

            if (podeEditar && situacao == "planejamento") {
                Button(
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        motivo = ""
                        acao = "iniciar"
                    }
                ) {
                    Text("Iniciar formação")
                }
            }

            if (
                admin &&
                "academia.turmas" in allowed &&
                "academia.formar" in allowed &&
                situacao == "em_formacao"
            ) {
                Button(
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcademyGreen,
                        contentColor = Color.Black
                    ),
                    onClick = {
                        motivo = ""
                        acao = "concluir"
                    }
                ) {
                    Text("Concluir turma")
                }
            }

            if (podeEditar) {
                OutlinedButton(
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        motivo = ""
                        acao = "cancelar"
                    }
                ) {
                    Text(
                        "Cancelar turma",
                        color = AcademyRed
                    )
                }
            }

            if (saving) {
                AcademyLoading("Processando alteração...")
            }

            OutlinedButton(
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
                onClick = { reload++ }
            ) {
                Text("Atualizar informações")
            }
        }
    }

    val acaoAtual = acao

    if (acaoAtual != null) {
        AlertDialog(
            onDismissRequest = {
                if (!saving) acao = null
            },
            title = {
                Text(
                    when (acaoAtual) {
                        "iniciar" -> "Iniciar formação?"
                        "concluir" -> "Concluir turma?"
                        else -> "Cancelar turma?"
                    }
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        when (acaoAtual) {
                            "iniciar" ->
                                "Os alunos matriculados iniciarão a formação."

                            "concluir" ->
                                "O servidor verificará todas as pendências."

                            else ->
                                "O cancelamento encerra a formação da turma."
                        }
                    )

                    if (acaoAtual == "cancelar") {
                        OutlinedTextField(
                            value = motivo,
                            onValueChange = { motivo = it },
                            label = { Text("Motivo do cancelamento") },
                            minLines = 3
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving &&
                        (
                            acaoAtual != "cancelar" ||
                            motivo.trim().length >= 10
                        ),
                    onClick = {
                        acao = null
                        saving = true
                        erro = null
                        mensagem = null

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    erro = "Sessão expirada."
                                } else {

                                    val result = when (acaoAtual) {
                                        "iniciar" ->
                                            AcademyClassService.iniciarTurma(
                                                token, turmaId
                                            )

                                        "concluir" ->
                                            AcademyClassService.concluirTurma(
                                                token, turmaId
                                            )

                                        else ->
                                            AcademyClassService.cancelarTurma(
                                                token, turmaId, motivo.trim()
                                            )
                                    }

                                    if (result.success) {
                                        mensagem = "Turma atualizada."
                                        reload++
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
                    onClick = { acao = null },
                    enabled = !saving
                ) {
                    Text("Voltar")
                }
            }
        )
    }
}

private fun academyDisplayDate(value: String): String {
    if (value.isBlank() || value == "null") {
        return "Não definida"
    }

    val partes = value.split("-")

    return if (partes.size == 3) {
        "${partes[2]}/${partes[1]}/${partes[0]}"
    } else {
        value
    }
}
