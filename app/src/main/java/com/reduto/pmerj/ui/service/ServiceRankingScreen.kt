package com.reduto.pmerj.ui.service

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

@Composable
fun ServiceRankingScreen(
    policial: Policial,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val blue = Color(0xFF007BFF)
    val silver = Color(0xFFC0CCD9)

    var periodo by remember {
        mutableStateOf(PeriodoRanking.SEMANA)
    }

    var ranking by remember {
        mutableStateOf<List<RankingServico>>(emptyList())
    }

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(policial.id, periodo, reload) {
        loading = true
        error = null
        ranking = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            error = "Sessão expirada."
        } else {
            val result = ServiceService.listarRanking(
                token = token,
                periodo = periodo,
                limite = 50
            )

            if (result.success) {
                ranking = result.data.orEmpty()
            } else {
                error = result.message
            }
        }

        loading = false
    }

    val minhaPosicao = ranking.firstOrNull {
        it.policialId == policial.id
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "DESEMPENHO INSTITUCIONAL",
            color = blue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Ranking operacional",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Classificação do efetivo da PMERJ.",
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
            PeriodoRanking.entries.take(2).forEach { item ->
                FilterChip(
                    selected = periodo == item,
                    onClick = { periodo = item },
                    label = { Text(item.titulo) }
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PeriodoRanking.entries.drop(2).forEach { item ->
                FilterChip(
                    selected = periodo == item,
                    onClick = { periodo = item },
                    label = { Text(item.titulo) }
                )
            }
        }

        OutlinedButton(
            onClick = { reload++ },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Refresh, null)
            Spacer(Modifier.width(8.dp))
            Text("Atualizar ranking")
        }

        if (loading) {
            CircularProgressIndicator(color = blue)
        } else if (error != null) {
            Text(
                error.orEmpty(),
                color = Color(0xFFF87171)
            )
        } else {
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
                    Text(
                        "MINHA CLASSIFICAÇÃO",
                        color = silver,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        minhaPosicao?.let {
                            "${it.posicao}º lugar"
                        } ?: "Fora do Top 50",
                        color = blue,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )

                    minhaPosicao?.let {
                        Text(
                            ServiceTimeFormatter.duracao(
                                it.totalSegundos
                            ),
                            color = Color.White,
                            fontSize = 18.sp
                        )

                        Text(
                            "${it.totalJornadas} jornadas válidas",
                            color = silver,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Text(
                "Classificação • ${periodo.titulo}",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            if (ranking.isEmpty()) {
                Text(
                    "Nenhuma jornada válida neste período.",
                    color = silver
                )
            }

            ranking.forEach { item ->
                key(item.policialId) {
                    RankingOfficerCard(
                        item = item,
                        souEu = item.policialId == policial.id
                    )
                }
            }
        }

        Text(
            "Somente jornadas válidas e encerradas são contabilizadas.",
            color = silver,
            fontSize = 12.sp
        )

        Text(
            "O ranking representa tempo registrado no aplicativo.",
            color = silver,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun RankingOfficerCard(
    item: RankingServico,
    souEu: Boolean
) {
    val accent = when (item.posicao) {
        1L -> Color(0xFFFFD700)
        2L -> Color(0xFFC0CCD9)
        3L -> Color(0xFFCD7F32)
        else -> Color(0xFF60A5FA)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (souEu)
                Color(0xFF183557)
            else Color(0xFF101F35)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (item.posicao <= 3L) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Text(
                        "${item.posicao}º",
                        color = accent,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(Modifier.weight(1f)) {
                    Text(
                        item.nome + if (souEu) " (Você)" else "",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        item.patente,
                        color = Color(0xFFC0CCD9),
                        fontSize = 13.sp
                    )

                    Text(
                        item.matricula,
                        color = Color(0xFFC0CCD9),
                        fontSize = 12.sp
                    )
                }
            }

            HorizontalDivider(
                color = Color(0xFF263C55)
            )

            Text(
                ServiceTimeFormatter.duracao(item.totalSegundos),
                color = accent,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "${item.totalJornadas} jornadas válidas",
                color = Color(0xFFC0CCD9),
                fontSize = 12.sp
            )
        }
    }
}
