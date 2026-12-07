package com.reduto.pmerj.ui.occurrences

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch

@Composable
fun OccurrenceFormScreen(
    occurrence: OccurrenceDetail,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var titulo by remember(occurrence.id) {
        mutableStateOf(occurrence.titulo)
    }

    var jogador by remember(occurrence.id) {
        mutableStateOf(occurrence.jogador)
    }

    var local by remember(occurrence.id) {
        mutableStateOf(occurrence.localOcorrencia)
    }

    var materiais by remember(occurrence.id) {
        mutableStateOf(occurrence.materiaisApreendidos)
    }

    var relatorio by remember(occurrence.id) {
        mutableStateOf(occurrence.relatorio)
    }

    var linkVideo by remember(occurrence.id) {
        mutableStateOf(occurrence.linkVideo.orEmpty())
    }

    var salvando by remember {
        mutableStateOf(false)
    }

    var mensagem by remember {
        mutableStateOf<String?>(null)
    }

    var confirmarSaida by remember {
        mutableStateOf(false)
    }

    val alterado =
        titulo != occurrence.titulo ||
        jogador != occurrence.jogador ||
        local != occurrence.localOcorrencia ||
        materiais != occurrence.materiaisApreendidos ||
        relatorio != occurrence.relatorio ||
        linkVideo != occurrence.linkVideo.orEmpty()

    val editavel = occurrence.podeEditar && !salvando

    androidx.activity.compose.BackHandler(
        enabled = true
    ) {
        if (!salvando) {
            if (alterado) {
                confirmarSaida = true
            } else {
                onBack()
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        Text(
            text = "Registro de ocorrência",
            color = OccurrenceWhite,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = occurrence.protocolo,
            color = OccurrenceBlue,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )

        OccurrenceStatusBadge(
            occurrence.situacao
        )

        Text(
            text = "Responsável: ${occurrence.autorPatente} ${occurrence.autorNome}",
            color = OccurrenceSilver,
            fontSize = 13.sp
        )

        if (!occurrence.podeEditar) {

            Text(
                text = "Este registro não pode ser editado.",
                color = OccurrenceRed
            )

        }

        OccurrenceFormField(
            value = titulo,
            onValueChange = { titulo = it },
            label = "Título da ocorrência",
            placeholder = "Ex.: Apreensão de materiais ilícitos",
            maxLength = OccurrenceLimits.MAX_TITULO,
            enabled = editavel
        )

        OccurrenceFormField(
            value = jogador,
            onValueChange = { jogador = it },
            label = "Nome ou ID do jogador",
            placeholder = "Ex.: Jogador - ID 157",
            maxLength = OccurrenceLimits.MAX_JOGADOR,
            enabled = editavel
        )

        OccurrenceFormField(
            value = local,
            onValueChange = { local = it },
            label = "Local da ocorrência",
            placeholder = "Ex.: Los Santos",
            maxLength = OccurrenceLimits.MAX_LOCAL,
            enabled = editavel
        )

        OccurrenceFormField(
            value = materiais,
            onValueChange = { materiais = it },
            label = "Materiais apreendidos",
            placeholder = "Informe os materiais e quantidades",
            maxLength = OccurrenceLimits.MAX_MATERIAIS,
            enabled = editavel,
            minLines = 4
        )

        OccurrenceFormField(
            value = relatorio,
            onValueChange = { relatorio = it },
            label = "Relatório policial",
            placeholder = "Descreva os fatos da ocorrência",
            maxLength = OccurrenceLimits.MAX_RELATORIO,
            enabled = editavel,
            minLines = 6
        )

        OccurrenceFormField(
            value = linkVideo,
            onValueChange = { linkVideo = it },
            label = "Link de vídeo (opcional)",
            placeholder = "https://...",
            maxLength = OccurrenceLimits.MAX_LINK_VIDEO,
            enabled = editavel
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = OccurrencePanel
            )
        ) {

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Text(
                    text = "Evidências obrigatórias",
                    color = OccurrenceYellow,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Salve o rascunho para adicionar os prints dos materiais apreendidos.",
                    color = OccurrenceSilver,
                    fontSize = 13.sp
                )

                Text(
                    text = "${occurrence.evidenciasConfirmadas} evidências confirmadas de 5 permitidas",
                    color = OccurrenceBlue,
                    fontSize = 12.sp
                )
            }
        }

        mensagem?.let {

            Text(
                text = it,
                color = OccurrenceRed,
                fontSize = 13.sp
            )
        }

        Button(
            onClick = {

                salvando = true
                mensagem = null

                scope.launch {

                    try {

                        val token =
                            SessionManager.getAccessToken(
                                context
                            )

                        if (token.isNullOrBlank()) {
                            mensagem = "Sessão expirada."
                            return@launch
                        }

                        val draft = OccurrenceDraft(
                            titulo = titulo,
                            jogador = jogador,
                            localOcorrencia = local,
                            materiaisApreendidos = materiais,
                            relatorio = relatorio,
                            linkVideo = linkVideo
                                .trim()
                                .ifBlank { null }
                        )

                        val resultado =
                            OccurrenceService.salvarRascunho(
                                token = token,
                                ocorrenciaId = occurrence.id,
                                draft = draft
                            )

                        if (resultado.success) {
                            onSaved()
                        } else {
                            mensagem = resultado.message
                        }

                    } finally {
                        salvando = false
                    }
                }
            },
            enabled = editavel,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = OccurrenceBlue
            )
        ) {

            Text(
                if (salvando) {
                    "Salvando..."
                } else {
                    "Salvar rascunho"
                }
            )
        }

        OutlinedButton(
            onClick = {
                if (alterado) {
                    confirmarSaida = true
                } else {
                    onBack()
                }
            },
            enabled = !salvando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }
    }

    if (confirmarSaida) {

        AlertDialog(
            onDismissRequest = {
                confirmarSaida = false
            },
            title = {
                Text("Alterações não salvas")
            },
            text = {
                Text(
                    "Deseja sair sem salvar as alterações do formulário?"
                )
            },
            confirmButton = {

                TextButton(
                    onClick = {
                        confirmarSaida = false
                        onBack()
                    }
                ) {
                    Text(
                        "Sair sem salvar",
                        color = OccurrenceRed
                    )
                }
            },
            dismissButton = {

                TextButton(
                    onClick = {
                        confirmarSaida = false
                    }
                ) {
                    Text("Continuar editando")
                }
            }
        )
    }
}

@Composable
private fun OccurrenceFormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    maxLength: Int,
    enabled: Boolean,
    minLines: Int = 1
) {

    OutlinedTextField(
        value = value,
        onValueChange = {
            onValueChange(it.take(maxLength))
        },
        label = {
            Text(label)
        },
        placeholder = {
            Text(placeholder)
        },
        enabled = enabled,
        singleLine = minLines == 1,
        minLines = minLines,
        maxLines = if (minLines == 1) 1 else 12,
        modifier = Modifier.fillMaxWidth(),
        supportingText = {
            Text(
                text = "${value.length}/$maxLength",
                color = OccurrenceSilver,
                fontSize = 11.sp
            )
        }
    )
}
