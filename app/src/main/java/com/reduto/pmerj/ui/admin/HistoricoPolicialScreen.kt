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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val HpBlue = Color(0xFF007BFF)
private val HpPanel = Color(0xFF101F35)
private val HpSilver = Color(0xFFC0CCD9)
private val HpGreen = Color(0xFF42D392)
private val HpGold = Color(0xFFE9C46A)
private val HpRed = Color(0xFFFF7777)

@Composable
fun HistoricoPolicialScreen(
    policial: FichaPolicial,
    onBack: () -> Unit
) {

    val context = LocalContext.current

    var registros by remember(policial.id) {
        mutableStateOf<List<HistoricoFuncional>>(emptyList())
    }

    var loading by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf("") }
    var pagina by remember { mutableStateOf(0) }
    var reload by remember { mutableStateOf(0) }

    val limite = 30

    BackHandler {
        onBack()
    }

    LaunchedEffect(policial.id, pagina, reload) {

        loading = true
        erro = ""
        registros = emptyList()

        val token =
            SessionManager.getAccessToken(context)

        if (!policial.podeVerHistorico) {

            erro = "Consulta nao autorizada."

        } else if (token.isNullOrBlank()) {

            erro = "Sessao expirada."

        } else {

            val resultado =
                EfetivoAdminService.consultarHistorico(
                    token = token,
                    policialId = policial.id,
                    limite = limite,
                    offset = pagina * limite
                )

            if (resultado.success) {

                registros = resultado.data.orEmpty()

            } else {

                erro = resultado.message
            }
        }

        loading = false
    }

    TextButton(onClick = onBack) {

        Icon(Icons.Default.ArrowBack, null)

        Spacer(Modifier.width(8.dp))

        Text("Voltar a ficha")
    }

    Text(
        "ARQUIVO INSTITUCIONAL",
        color = HpSilver,
        fontSize = 11.sp,
        letterSpacing = 2.sp
    )

    Spacer(Modifier.height(12.dp))

    Text(
        "Historico funcional",
        color = Color.White,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(16.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = HpPanel
        ),
        shape = RoundedCornerShape(14.dp)
    ) {

        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Icon(
                Icons.Default.Badge,
                null,
                tint = HpBlue,
                modifier = Modifier.size(44.dp)
            )

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {

                Text(
                    policial.nome,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    policial.patente,
                    color = HpBlue,
                    fontSize = 13.sp
                )

                Text(
                    policial.matricula,
                    color = HpSilver,
                    fontSize = 12.sp
                )
            }
        }
    }

    Spacer(Modifier.height(20.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            "REGISTROS ADMINISTRATIVOS",
            color = HpSilver,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            modifier = Modifier.weight(1f)
        )

        IconButton(
            enabled = !loading,
            onClick = { reload++ }
        ) {
            Icon(
                Icons.Default.Refresh,
                "Atualizar historico",
                tint = HpBlue
            )
        }
    }

    if (loading) {

        CircularProgressIndicator(color = HpBlue)

        return
    }

    if (erro.isNotBlank()) {

        Text(erro, color = HpRed)

        TextButton(onClick = { reload++ }) {
            Text("Tentar novamente")
        }

        return
    }

    if (registros.isEmpty()) {

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = HpPanel
            )
        ) {

            Column(Modifier.padding(20.dp)) {

                Icon(
                    Icons.Default.History,
                    null,
                    tint = HpSilver
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    "Nenhum registro nesta pagina.",
                    color = Color.White
                )

                Text(
                    "O historico apresenta os procedimentos registrados pela auditoria.",
                    color = HpSilver,
                    fontSize = 12.sp
                )
            }
        }
    }

    registros.forEach { registro ->

        HpRegistro(registro)

        Spacer(Modifier.height(12.dp))
    }

    Spacer(Modifier.height(16.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {

        OutlinedButton(
            enabled = pagina > 0,
            onClick = { pagina-- }
        ) {
            Text("Anterior")
        }

        Text(
            "Pagina ${pagina + 1}",
            color = HpSilver,
            fontSize = 12.sp
        )

        OutlinedButton(
            enabled = registros.size == limite,
            onClick = { pagina++ }
        ) {
            Text("Proxima")
        }
    }

    Spacer(Modifier.height(20.dp))

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            Icons.Default.Lock,
            null,
            tint = HpSilver,
            modifier = Modifier.size(16.dp)
        )

        Spacer(Modifier.width(8.dp))

        Text(
            "Registros protegidos pela auditoria institucional.",
            color = HpSilver,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun HpRegistro(
    registro: HistoricoFuncional
) {

    val cor = when (registro.acao) {

        "CADASTRAR_POLICIAL" -> HpGreen
        "EDITAR_POLICIAL" -> HpBlue
        "AFASTAR_POLICIAL" -> HpGold
        "EXONERAR_POLICIAL" -> HpRed
        "REINTEGRAR_POLICIAL" -> HpGreen
        else -> HpSilver
    }

    val icone = when (registro.acao) {

        "CADASTRAR_POLICIAL" ->
            Icons.Default.PersonAdd

        "EDITAR_POLICIAL" ->
            Icons.Default.Edit

        "AFASTAR_POLICIAL" ->
            Icons.Default.Warning

        "EXONERAR_POLICIAL" ->
            Icons.Default.PersonRemove

        "REINTEGRAR_POLICIAL" ->
            Icons.Default.Refresh

        else ->
            Icons.Default.History
    }

    var expandido by remember(registro.id) {
        mutableStateOf(false)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = HpPanel
        ),
        shape = RoundedCornerShape(14.dp)
    ) {

        Column(Modifier.padding(18.dp)) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Icon(
                    icone,
                    null,
                    tint = cor,
                    modifier = Modifier.size(28.dp)
                )

                Spacer(Modifier.width(12.dp))

                Column(Modifier.weight(1f)) {

                    Text(
                        registro.acaoFormatada,
                        color = cor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        HpData(registro.criadoEm),
                        color = HpSilver,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                "RESPONSAVEL",
                color = HpSilver,
                fontSize = 10.sp
            )

            Text(
                registro.autorNome,
                color = Color.White,
                fontSize = 14.sp
            )

            TextButton(
                onClick = {
                    expandido = !expandido
                }
            ) {

                Text(
                    if (expandido)
                        "Ocultar detalhes"
                    else
                        "Consultar detalhes"
                )

                Icon(
                    if (expandido)
                        Icons.Default.KeyboardArrowUp
                    else
                        Icons.Default.KeyboardArrowDown,
                    null
                )
            }

            if (expandido) {

                HorizontalDivider(
                    color = Color(0xFF20334D)
                )

                Spacer(Modifier.height(12.dp))

                HpDetalhes(registro)
            }

            Text(
                "Registro #${registro.id}",
                color = HpSilver,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun HpDetalhes(
    registro: HistoricoFuncional
) {

    val json = remember(registro.detalhes) {

        runCatching {
            JSONObject(registro.detalhes)
        }.getOrNull()
    }

    if (json == null) {

        Text(
            registro.detalhes,
            color = HpSilver,
            fontSize = 13.sp
        )

        return
    }

    val motivo = json.optString("motivo", "")

    if (motivo.isNotBlank()) {

        Text(
            "JUSTIFICATIVA",
            color = HpSilver,
            fontSize = 10.sp
        )

        Spacer(Modifier.height(6.dp))

        Text(
            motivo,
            color = Color.White,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(12.dp))
    }

    val anterior = json.optJSONObject("anterior")
    val novo = json.optJSONObject("novo")

    if (anterior != null && novo != null) {

        listOf(
            "nome" to "Nome",
            "rg" to "Registro Geral",
            "matricula" to "Matricula",
            "divisao" to "Divisao"
        ).forEach { (campo, label) ->

            val antigo = anterior.optString(campo)
            val atual = novo.optString(campo)

            if (antigo != atual) {

                Text(
                    label,
                    color = HpBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Text(
                    "Anterior: $antigo",
                    color = HpSilver,
                    fontSize = 12.sp
                )

                Text(
                    "Novo: $atual",
                    color = Color.White,
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    val situacaoAnterior =
        json.optString("situacao_anterior", "")

    val situacaoNova =
        json.optString("situacao_nova", "")

    if (situacaoAnterior.isNotBlank()) {

        Text(
            "Situacao anterior: $situacaoAnterior",
            color = HpSilver,
            fontSize = 12.sp
        )
    }

    if (situacaoNova.isNotBlank()) {

        Text(
            "Nova situacao: $situacaoNova",
            color = Color.White,
            fontSize = 13.sp
        )
    }

    if (registro.acao == "CADASTRAR_POLICIAL") {

        listOf(
            "nome" to "Nome",
            "patente" to "Patente",
            "matricula" to "Matricula",
            "divisao" to "Divisao"
        ).forEach { (campo, label) ->

            val valor = json.optString(campo, "")

            if (valor.isNotBlank()) {

                Text(
                    "$label: $valor",
                    color = Color.White,
                    fontSize = 13.sp
                )
            }
        }
    }

    Spacer(Modifier.height(8.dp))
}

private fun HpData(valor: String): String {

    return runCatching {

        val entrada = SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss",
            Locale.US
        )

        entrada.timeZone = TimeZone.getTimeZone("UTC")

        val data = entrada.parse(valor.take(19))

        val saida = SimpleDateFormat(
            "dd/MM/yyyy - HH:mm",
            Locale("pt", "BR")
        )

        saida.format(requireNotNull(data))

    }.getOrDefault(valor)
}
