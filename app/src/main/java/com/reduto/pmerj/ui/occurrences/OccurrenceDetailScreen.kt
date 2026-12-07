package com.reduto.pmerj.ui.occurrences

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch

@Composable
fun OccurrenceDetailScreen(
    ocorrenciaId: String,
    onBack: () -> Unit
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var occurrence by remember(ocorrenciaId) {
        mutableStateOf<OccurrenceDetail?>(null)
    }

    var carregando by remember {
        mutableStateOf(true)
    }

    var ocupado by remember {
        mutableStateOf(false)
    }

    var evidenciaOcupada by remember {
        mutableStateOf(false)
    }

    var editando by remember {
        mutableStateOf(false)
    }

    var atualizar by remember {
        mutableStateOf(0)
    }

    var erro by remember {
        mutableStateOf<String?>(null)
    }

    var acao by remember {
        mutableStateOf<String?>(null)
    }

    var motivo by remember {
        mutableStateOf("")
    }

    val bloqueado =
        ocupado || carregando || evidenciaOcupada

    LaunchedEffect(ocorrenciaId, atualizar) {

        carregando = true
        erro = null

        try {

            val token =
                SessionManager.getAccessToken(context)

            if (token.isNullOrBlank()) {
                occurrence = null
                erro = "Sessão expirada."
                return@LaunchedEffect
            }

            val resultado =
                OccurrenceService.consultarOcorrencia(
                    token,
                    ocorrenciaId
                )

            if (resultado.success) {
                occurrence = resultado.data
            } else {
                occurrence = null
                erro = resultado.message
            }

        } finally {
            carregando = false
        }
    }

    BackHandler(enabled = !editando) {
        if (!bloqueado) {
            onBack()
        }
    }

    val item = occurrence

    if (carregando && item == null) {

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                color = OccurrenceBlue
            )
        }

        return
    }

    if (item == null) {

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = erro ?: "Ocorrência indisponível.",
                color = OccurrenceRed
            )

            OutlinedButton(
                onClick = { atualizar++ },
                enabled = !carregando
            ) {
                Text("Tentar novamente")
            }

            OutlinedButton(
                onClick = onBack
            ) {
                Text("Voltar")
            }
        }

        return
    }

    if (editando) {

        OccurrenceFormScreen(
            occurrence = item,
            onSaved = {
                editando = false
                atualizar++
            },
            onBack = {
                editando = false
            }
        )

        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        Text(
            text = item.protocolo,
            color = OccurrenceBlue,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )

        OccurrenceStatusBadge(item.situacao)

        Text(
            text = item.titulo.ifBlank {
                "Ocorrência sem título"
            },
            color = OccurrenceWhite,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = OccurrencePanel
            )
        ) {

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                OccurrenceInfo(
                    "Responsável",
                    "${item.autorPatente} ${item.autorNome}"
                )

                OccurrenceInfo(
                    "Jogador",
                    item.jogador
                )

                OccurrenceInfo(
                    "Local da ocorrência",
                    item.localOcorrencia
                )

                OccurrenceInfo(
                    "Materiais apreendidos",
                    item.materiaisApreendidos
                )

                OccurrenceInfo(
                    "Relatório policial",
                    item.relatorio
                )

                if (!item.linkVideo.isNullOrBlank()) {

                    OccurrenceInfo(
                        "Link de vídeo",
                        item.linkVideo.orEmpty()
                    )
                }

                HorizontalDivider(
                    color = OccurrenceSilver.copy(
                        alpha = 0.15f
                    )
                )

                OccurrenceInfo(
                    "Data de registro",
                    formatOccurrenceDate(item.criadoEm)
                )

                if (item.publicadoEm != null) {

                    OccurrenceInfo(
                        "Publicação",
                        formatOccurrenceDate(
                            item.publicadoEm
                        )
                    )
                }

                if (item.arquivadoEm != null) {

                    OccurrenceInfo(
                        "Arquivamento",
                        formatOccurrenceDate(
                            item.arquivadoEm
                        )
                    )
                }
            }
        }

        if (item.podeEditar) {

            OutlinedButton(
                onClick = { editando = true },
                enabled = !bloqueado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Editar rascunho")
            }
        }

        OccurrenceEvidencePanel(
            occurrence = item,
            onChanged = { atualizar++ },
            enabled = !ocupado && !carregando,
            onBusyChanged = {
                evidenciaOcupada = it
            }
        )

        if (item.podeEditar) {

            Button(
                onClick = {
                    acao = "publicar"
                },
                enabled = item.podePublicar &&
                    !bloqueado,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OccurrenceBlue
                )
            ) {
                Text("Publicar ocorrência")
            }

            if (!item.podePublicar) {

                Text(
                    text = "Preencha os campos obrigatórios e confirme todas as evidências para publicar.",
                    color = OccurrenceYellow,
                    fontSize = 12.sp
                )
            }
        }

        if (item.podeArquivar) {

            OutlinedButton(
                onClick = {
                    acao = "arquivar"
                },
                enabled = !bloqueado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Arquivar ocorrência")
            }
        }

        if (item.podeExcluir) {

            OutlinedButton(
                onClick = {
                    motivo = ""
                    acao = "excluir"
                },
                enabled = !bloqueado,
                modifier = Modifier.fillMaxWidth()
            ) {

                Text(
                    text = if (
                        item.situacao == "rascunho"
                    ) {
                        "Descartar rascunho"
                    } else {
                        "Excluir ocorrência"
                    },
                    color = OccurrenceRed
                )
            }
        }

        if (bloqueado) {

            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = OccurrenceBlue
            )
        }

        erro?.let {

            Text(
                text = it,
                color = OccurrenceRed,
                fontSize = 13.sp
            )
        }

        OutlinedButton(
            onClick = { atualizar++ },
            enabled = !bloqueado,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Atualizar ocorrência")
        }

        OutlinedButton(
            onClick = onBack,
            enabled = !bloqueado,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar ao mural")
        }
    }

    acao?.let { operacao ->

        val exigeMotivo =
            operacao == "excluir" &&
            !(item.situacao == "rascunho" &&
                item.podeEditar)

        AlertDialog(
            onDismissRequest = {
                acao = null
            },
            title = {

                Text(
                    when (operacao) {
                        "publicar" ->
                            "Publicar ocorrência"

                        "arquivar" ->
                            "Arquivar ocorrência"

                        else ->
                            "Excluir ocorrência"
                    }
                )
            },
            text = {

                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {

                    Text(
                        when (operacao) {

                            "publicar" ->
                                "A ocorrência ficará disponível no mural institucional e não poderá mais ser editada."

                            "arquivar" ->
                                "A ocorrência será transferida para o arquivo institucional."

                            else ->
                                "A ocorrência será retirada das consultas e a ação ficará registrada na auditoria."
                        }
                    )

                    if (exigeMotivo) {

                        OutlinedTextField(
                            value = motivo,
                            onValueChange = {
                                motivo = it.take(
                                    OccurrenceLimits.MAX_MOTIVO_EXCLUSAO
                                )
                            },
                            label = {
                                Text("Motivo da exclusão")
                            },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            "Mínimo de 10 caracteres.",
                            fontSize = 11.sp
                        )
                    }
                }
            },
            confirmButton = {

                TextButton(
                    enabled = !bloqueado &&
                        (!exigeMotivo ||
                            motivo.trim().length >= 10),
                    onClick = {

                        acao = null
                        ocupado = true
                        erro = null

                        scope.launch {

                            try {

                                val token =
                                    SessionManager
                                        .getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    erro = "Sessão expirada."
                                    return@launch
                                }

                                val resultado =
                                    when (operacao) {

                                        "publicar" ->
                                            OccurrenceService
                                                .publicarOcorrencia(
                                                    token,
                                                    item.id
                                                )

                                        "arquivar" ->
                                            OccurrenceService
                                                .arquivarOcorrencia(
                                                    token,
                                                    item.id
                                                )

                                        else ->
                                            OccurrenceService
                                                .excluirOcorrencia(
                                                    token,
                                                    item.id,
                                                    motivo
                                                )
                                    }

                                if (resultado.success) {

                                    if (
                                        operacao == "excluir"
                                    ) {
                                        onBack()
                                    } else {
                                        atualizar++
                                    }

                                } else {
                                    erro = resultado.message
                                }

                            } finally {
                                ocupado = false
                            }
                        }
                    }
                ) {

                    Text(
                        text = "Confirmar",
                        color = if (
                            operacao == "excluir"
                        ) {
                            OccurrenceRed
                        } else {
                            OccurrenceBlue
                        }
                    )
                }
            },
            dismissButton = {

                TextButton(
                    onClick = {
                        acao = null
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun OccurrenceInfo(
    label: String,
    value: String
) {

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {

        Text(
            text = label,
            color = OccurrenceSilver,
            fontSize = 12.sp
        )

        Text(
            text = value.ifBlank {
                "Não informado"
            },
            color = OccurrenceWhite,
            fontSize = 14.sp
        )
    }
}
