package com.reduto.pmerj.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch

private val FpBlue = Color(0xFF007BFF)
private val FpPanel = Color(0xFF101F35)
private val FpSilver = Color(0xFFC0CCD9)
private val FpGreen = Color(0xFF42D392)
private val FpRed = Color(0xFFFF7777)
private val FpGold = Color(0xFFE9C46A)

@Composable
fun FichaPolicialScreen(
    policialId: String,
    onBack: () -> Unit,
    onEditar: (FichaPolicial) -> Unit,
    onHistorico: (FichaPolicial) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var ficha by remember(policialId) {
        mutableStateOf<FichaPolicial?>(null)
    }

    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf("") }
    var mensagem by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    var acao by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }

    BackHandler {
        if (!busy) {
            if (acao.isNotBlank()) {
                acao = ""
                motivo = ""
            } else {
                onBack()
            }
        }
    }

    LaunchedEffect(policialId, reload) {

        loading = true
        erro = ""
        ficha = null

        val token =
            SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessao expirada."
        } else {

            val resultado =
                EfetivoAdminService.consultarFicha(
                    token,
                    policialId
                )

            if (resultado.success) {
                ficha = resultado.data
            } else {
                erro = resultado.message
            }
        }

        loading = false
    }

    TextButton(
        onClick = onBack,
        enabled = !busy
    ) {
        Icon(Icons.Default.ArrowBack, null)
        Spacer(Modifier.width(8.dp))
        Text("Voltar ao efetivo")
    }

    Text(
        "REGISTRO INSTITUCIONAL",
        color = FpSilver,
        fontSize = 11.sp,
        letterSpacing = 2.sp
    )

    Spacer(Modifier.height(16.dp))

    if (loading) {
        CircularProgressIndicator(color = FpBlue)
        return
    }

    val policial = ficha

    if (policial == null) {

        Text(
            erro.ifBlank {
                "Ficha funcional indisponivel."
            },
            color = FpRed
        )

        TextButton(onClick = { reload++ }) {
            Text("Tentar novamente")
        }

        return
    }

    val statusColor = when (policial.situacao) {
        "ativo" -> FpGreen
        "afastado" -> FpGold
        "exonerado" -> FpRed
        else -> FpSilver
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = FpPanel
        ),
        shape = RoundedCornerShape(18.dp)
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Icon(
                Icons.Default.Badge,
                null,
                tint = FpBlue,
                modifier = Modifier.size(72.dp)
            )

            Spacer(Modifier.height(16.dp))

            Text(
                policial.nome,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                policial.matricula,
                color = FpSilver,
                fontSize = 14.sp
            )

            Spacer(Modifier.height(10.dp))

            Text(
                policial.situacaoFormatada.uppercase(),
                color = statusColor,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }

    Spacer(Modifier.height(16.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = FpPanel
        ),
        shape = RoundedCornerShape(14.dp)
    ) {

        Column(Modifier.padding(18.dp)) {

            FpDado("Registro Geral", policial.rg)
            FpDado("Matricula", policial.matricula)
            FpDado("Patente", policial.patente)
            FpDado("Divisao", policial.divisao)
            FpDado(
                "Data de ingresso",
                policial.criadoEm.take(10)
            )
        }
    }

    Spacer(Modifier.height(24.dp))

    Text(
        "GERENCIAMENTO FUNCIONAL",
        color = FpSilver,
        fontSize = 11.sp,
        letterSpacing = 1.sp
    )

    Spacer(Modifier.height(12.dp))

    if (policial.podeEditar) {

        FpAcao(
            "Editar cadastro",
            Icons.Default.Edit,
            FpBlue,
            !busy
        ) {
            onEditar(policial)
        }
    }

    if (policial.podeVerHistorico) {

        FpAcao(
            "Historico funcional",
            Icons.Default.History,
            FpSilver,
            !busy
        ) {
            onHistorico(policial)
        }
    }

    if (policial.podeAfastar) {

        FpAcao(
            "Afastar policial",
            Icons.Default.Warning,
            FpGold,
            !busy
        ) {
            motivo = ""
            acao = "afastar"
        }
    }

    if (policial.podeExonerar) {

        FpAcao(
            "Exonerar policial",
            Icons.Default.PersonRemove,
            FpRed,
            !busy
        ) {
            motivo = ""
            acao = "exonerar"
        }
    }

    if (policial.podeReintegrar) {

        FpAcao(
            "Reintegrar policial",
            Icons.Default.Refresh,
            FpGreen,
            !busy
        ) {
            motivo = ""
            acao = "reintegrar"
        }
    }

    if (
        !policial.podeEditar &&
        !policial.podeVerHistorico &&
        !policial.podeAfastar &&
        !policial.podeExonerar &&
        !policial.podeReintegrar
    ) {
        Text(
            "Nenhuma acao administrativa disponivel.",
            color = FpSilver
        )
    }

    if (busy) {
        Spacer(Modifier.height(12.dp))
        CircularProgressIndicator(color = FpBlue)
    }

    if (erro.isNotBlank()) {
        Spacer(Modifier.height(12.dp))
        Text(erro, color = FpRed)
    }

    if (mensagem.isNotBlank()) {
        Spacer(Modifier.height(12.dp))
        Text(mensagem, color = FpGreen)
    }

    TextButton(
        enabled = !busy,
        onClick = { reload++ }
    ) {
        Icon(Icons.Default.Refresh, null)
        Spacer(Modifier.width(8.dp))
        Text("Atualizar ficha")
    }

    if (acao.isNotBlank()) {

        val titulo = when (acao) {
            "afastar" -> "Afastamento funcional"
            "exonerar" -> "Exoneracao policial"
            "reintegrar" -> "Reintegracao funcional"
            else -> "Confirmar operacao"
        }

        AlertDialog(
            onDismissRequest = {
                if (!busy) {
                    acao = ""
                    motivo = ""
                }
            },
            title = { Text(titulo) },
            text = {

                Column {

                    Text(
                        "Policial: ${policial.nome}"
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        "Esta operacao sera registrada na auditoria."
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = motivo,
                        onValueChange = {
                            motivo = it.take(2000)
                        },
                        label = {
                            Text("Justificativa obrigatoria")
                        },
                        minLines = 3,
                        maxLines = 5,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        "${motivo.length}/2000",
                        fontSize = 11.sp
                    )
                }
            },
            dismissButton = {

                TextButton(
                    enabled = !busy,
                    onClick = {
                        acao = ""
                        motivo = ""
                    }
                ) {
                    Text("Cancelar")
                }
            },
            confirmButton = {

                TextButton(
                    enabled = !busy &&
                        motivo.trim().length >= 10,
                    onClick = {

                        if (!busy) {

                            val operacao = acao
                            val justificativa = motivo.trim()

                            acao = ""
                            motivo = ""
                            busy = true
                            erro = ""
                            mensagem = ""

                            scope.launch {

                                try {

                                    val token =
                                        SessionManager
                                            .getAccessToken(context)

                                    if (token.isNullOrBlank()) {

                                        erro = "Sessao expirada."

                                    } else {

                                        val resultado = when (operacao) {

                                            "afastar" ->
                                                EfetivoAdminService
                                                    .afastarPolicial(
                                                        token,
                                                        policialId,
                                                        justificativa
                                                    )

                                            "exonerar" ->
                                                EfetivoAdminService
                                                    .exonerarPolicial(
                                                        token,
                                                        policialId,
                                                        justificativa
                                                    )

                                            "reintegrar" ->
                                                EfetivoAdminService
                                                    .reintegrarPolicial(
                                                        token,
                                                        policialId,
                                                        justificativa
                                                    )

                                            else ->
                                                EfetivoResult<Unit>(
                                                    false,
                                                    "Operacao invalida."
                                                )
                                        }

                                        if (resultado.success) {

                                            mensagem =
                                                resultado.message

                                            reload++

                                        } else {

                                            erro =
                                                resultado.message
                                        }
                                    }

                                } finally {
                                    busy = false
                                }
                            }
                        }
                    }
                ) {
                    Text("Confirmar")
                }
            }
        )
    }
}

@Composable
private fun FpDado(
    label: String,
    value: String
) {

    Text(
        label.uppercase(),
        color = FpSilver,
        fontSize = 10.sp
    )

    Spacer(Modifier.height(4.dp))

    Text(
        value,
        color = Color.White,
        fontSize = 15.sp
    )

    Spacer(Modifier.height(14.dp))
}

@Composable
private fun FpAcao(
    titulo: String,
    icon: ImageVector,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(16.dp)
    ) {

        Icon(icon, null, tint = color)

        Spacer(Modifier.width(12.dp))

        Text(
            titulo,
            color = color,
            modifier = Modifier.weight(1f)
        )

        Icon(
            Icons.Default.ChevronRight,
            null,
            tint = FpSilver
        )
    }

    Spacer(Modifier.height(8.dp))
}
