package com.reduto.pmerj.ui.service

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@Composable
fun ServiceHistoryScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var jornadas by remember {
        mutableStateOf<List<JornadaServico>>(emptyList())
    }

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var pagina by remember { mutableStateOf(0) }
    var reload by remember { mutableStateOf(0) }
    var filtro by remember { mutableStateOf("todos") }
    var selecionada by remember {
        mutableStateOf<JornadaServico?>(null)
    }

    val limite = 30
    val blue = Color(0xFF007BFF)
    val silver = Color(0xFFC0CCD9)

    LaunchedEffect(pagina, reload) {
        loading = true
        error = null
        jornadas = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            error = "Sessão expirada."
        } else {
            val result = ServiceService.listarMeusServicos(
                token = token,
                limite = limite,
                offset = pagina * limite
            )

            if (result.success) {
                jornadas = result.data.orEmpty()
            } else {
                error = result.message
            }
        }

        loading = false
    }

    val filtradas = jornadas.filter {
        filtro == "todos" || it.situacao == filtro
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "HISTÓRICO OPERACIONAL",
            color = blue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Minhas jornadas",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Consulte seus registros de serviço.",
            color = silver,
            fontSize = 14.sp
        )

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filtro == "todos",
                onClick = { filtro = "todos" },
                label = { Text("Todos") }
            )

            FilterChip(
                selected = filtro == "encerrado",
                onClick = { filtro = "encerrado" },
                label = { Text("Encerrados") }
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filtro == "em_servico",
                onClick = { filtro = "em_servico" },
                label = { Text("Em serviço") }
            )

            FilterChip(
                selected = filtro == "cancelado",
                onClick = { filtro = "cancelado" },
                label = { Text("Cancelados") }
            )
        }

        OutlinedButton(
            onClick = { reload++ },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Atualizar histórico")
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
                "Página ${pagina + 1} • ${filtradas.size} registros exibidos",
                color = silver,
                fontSize = 12.sp
            )

            if (filtradas.isEmpty()) {
                Text(
                    "Nenhuma jornada encontrada nesta página.",
                    color = silver
                )
            }

            filtradas.forEach { jornada ->
                ServiceHistoryCard(jornada) {
                    selecionada = jornada
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                enabled = pagina > 0 && !loading,
                onClick = { pagina-- }
            ) {
                Text("Anterior")
            }

            OutlinedButton(
                enabled = !loading &&
                    error == null &&
                    jornadas.size == limite,
                onClick = { pagina++ }
            ) {
                Text("Próxima")
            }
        }

        Text(
            "Os filtros são aplicados aos registros da página atual.",
            color = silver,
            fontSize = 12.sp
        )
    }

    selecionada?.let { jornada ->
        AlertDialog(
            onDismissRequest = { selecionada = null },
            title = { Text(jornada.protocolo) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Policial: ${jornada.policialNome}")
                    Text("Patente: ${jornada.patente}")
                    Text("Divisão: ${jornada.divisao}")
                    Text("Situação: ${jornada.situacaoFormatada}")
                    Text("Início: ${formatServiceDate(jornada.inicioEm)}")
                    Text("Fim: ${formatServiceDate(jornada.fimEm)}")
                    Text(
                        "Duração: " +
                            ServiceTimeFormatter.cronometro(
                                jornada.duracaoSegundos
                            )
                    )

                    jornada.motivoEncerramento?.let {
                        Text("Motivo: $it")
                    }

                    if (jornada.situacao == "cancelado") {
                        Text(
                            "Esta jornada não contabiliza horas nas estatísticas.",
                            color = Color(0xFFF87171)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { selecionada = null }
                ) {
                    Text("Fechar")
                }
            }
        )
    }
}

@Composable
private fun ServiceHistoryCard(
    jornada: JornadaServico,
    onClick: () -> Unit
) {
    val accent = when (jornada.situacao) {
        "em_servico" -> Color(0xFF4ADE80)
        "cancelado" -> Color(0xFFF87171)
        else -> Color(0xFF60A5FA)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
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
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    jornada.protocolo,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    jornada.situacaoFormatada,
                    color = accent,
                    fontSize = 12.sp
                )
            }

            Text(
                ServiceTimeFormatter.cronometro(
                    jornada.duracaoSegundos
                ),
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Início: ${formatServiceDate(jornada.inicioEm)}",
                color = Color(0xFFC0CCD9),
                fontSize = 12.sp
            )

            Text(
                "Fim: ${formatServiceDate(jornada.fimEm)}",
                color = Color(0xFFC0CCD9),
                fontSize = 12.sp
            )

            Text(
                jornada.divisao,
                color = Color(0xFFC0CCD9),
                fontSize = 12.sp
            )

            Text(
                "Ver detalhes",
                color = Color(0xFF60A5FA),
                fontSize = 12.sp
            )
        }
    }
}

internal fun formatServiceDate(value: String?): String {
    if (value.isNullOrBlank()) return "—"

    return try {
        val normalized = value
            .replace(Regex("\\.[0-9]+"), "")
            .replace(Regex("([+-][0-9]{2})$"), "$1:00")

        val input = SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            Locale.US
        )

        input.isLenient = false

        val millis = input.parse(normalized)?.time
            ?: return value

        val output = SimpleDateFormat(
            "dd/MM/yyyy 'às' HH:mm",
            Locale("pt", "BR")
        )

        output.timeZone =
            TimeZone.getTimeZone("America/Sao_Paulo")

        output.format(java.util.Date(millis))
    } catch (e: Exception) {
        value
    }
}
