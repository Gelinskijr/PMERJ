package com.reduto.pmerj.ui.service

import android.os.SystemClock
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
import kotlinx.coroutines.delay

@Composable
fun ActiveServiceScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val blue = Color(0xFF007BFF)
    val silver = Color(0xFFC0CCD9)
    val green = Color(0xFF4ADE80)

    var efetivo by remember {
        mutableStateOf<List<PolicialEmServico>>(emptyList())
    }

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var pesquisa by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }
    var referencia by remember { mutableStateOf(0L) }
    var decorrido by remember { mutableStateOf(0L) }
    var sincronizado by remember { mutableStateOf(false) }

    suspend fun atualizar() {
        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            error = "Sessão expirada."
            sincronizado = false
            efetivo = emptyList()
            loading = false
            return
        }

        val result =
            ServiceService.listarEfetivoEmServico(token)

        if (result.success) {
            efetivo = result.data.orEmpty()
            referencia = SystemClock.elapsedRealtime()
            decorrido = 0L
            sincronizado = true
            error = null
        } else {
            error = result.message
            sincronizado = false
            efetivo = emptyList()
        }

        loading = false
    }

    LaunchedEffect(reload) {
        atualizar()

        while (true) {
            delay(15000L)
            atualizar()
        }
    }

    LaunchedEffect(referencia, sincronizado) {
        while (sincronizado) {
            decorrido = (
                SystemClock.elapsedRealtime() - referencia
            ).coerceAtLeast(0L) / 1000L

            delay(1000L)
        }
    }

    val filtrados = efetivo.filter {
        pesquisa.isBlank() ||
            it.nome.contains(pesquisa, true) ||
            it.matricula.contains(pesquisa, true) ||
            it.patente.contains(pesquisa, true) ||
            it.divisao.contains(pesquisa, true)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "MONITORAMENTO OPERACIONAL",
            color = blue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Efetivo em serviço",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Acompanhe as jornadas ativas da corporação.",
            color = silver,
            fontSize = 14.sp
        )

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF101F35)
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "POLICIAIS EM SERVIÇO",
                    color = silver,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    if (sincronizado)
                        efetivo.size.toString() else "—",
                    color = green,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    if (sincronizado)
                        "● Monitoramento ativo"
                    else "Situação não confirmada",
                    color = if (sincronizado) green else silver,
                    fontSize = 12.sp
                )
            }
        }

        OutlinedTextField(
            value = pesquisa,
            onValueChange = { pesquisa = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Pesquisar policial") },
            leadingIcon = {
                Icon(Icons.Default.Search, null)
            }
        )

        OutlinedButton(
            onClick = { reload++ },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Refresh, null)
            Spacer(Modifier.width(8.dp))
            Text("Atualizar efetivo")
        }

        if (loading) {
            CircularProgressIndicator(color = blue)
        } else if (error != null) {
            Text(
                error.orEmpty(),
                color = Color(0xFFF87171)
            )
        } else {
            Text(
                "${filtrados.size} policiais encontrados",
                color = silver,
                fontSize = 12.sp
            )

            if (filtrados.isEmpty()) {
                Text(
                    if (pesquisa.isBlank())
                        "Nenhum policial em serviço."
                    else "Nenhum resultado encontrado.",
                    color = silver
                )
            }

            filtrados.forEach { policial ->
                key(policial.servicoId) {
                    ActiveOfficerCard(
                        policial = policial,
                        decorrido = decorrido
                    )
                }
            }
        }

        Text(
            "Atualização automática a cada 15 segundos.",
            color = silver,
            fontSize = 12.sp
        )

        Text(
            "Uma jornada ativa não comprova presença no servidor do jogo.",
            color = silver,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun ActiveOfficerCard(
    policial: PolicialEmServico,
    decorrido: Long
) {
    val silver = Color(0xFFC0CCD9)
    val green = Color(0xFF4ADE80)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF101F35)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    tint = Color(0xFF007BFF),
                    modifier = Modifier.size(36.dp)
                )

                Column(Modifier.weight(1f)) {
                    Text(
                        policial.nome,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )

                    Text(
                        policial.patente,
                        color = silver,
                        fontSize = 13.sp
                    )

                    Text(
                        policial.matricula,
                        color = silver,
                        fontSize = 12.sp
                    )
                }

                Text(
                    "● PATRULHANDO",
                    color = green,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            HorizontalDivider(
                color = Color(0xFF263C55)
            )

            Text(
                policial.divisao,
                color = silver,
                fontSize = 13.sp
            )

            Text(
                ServiceTimeFormatter.cronometro(
                    policial.duracaoSegundos + decorrido
                ),
                color = green,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Início: ${formatServiceDate(policial.inicioEm)}",
                color = silver,
                fontSize = 12.sp
            )

            Text(
                "SRV-${policial.numero.toString().padStart(6, '0')}",
                color = Color(0xFF60A5FA),
                fontSize = 12.sp
            )
        }
    }
}
