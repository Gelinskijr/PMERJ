package com.reduto.pmerj.ui.occurrences

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.OccurrenceSummary
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

internal val OccurrenceBlue = Color(0xFF007BFF)
internal val OccurrencePanel = Color(0xFF101F35)
internal val OccurrenceSilver = Color(0xFFC0CCD9)
internal val OccurrenceWhite = Color(0xFFF5F7FA)
internal val OccurrenceGreen = Color(0xFF22C55E)
internal val OccurrenceYellow = Color(0xFFF59E0B)
internal val OccurrenceRed = Color(0xFFEF4444)

internal fun formatOccurrenceDate(
    value: String?
): String {

    if (value.isNullOrBlank()) return "—"

    return try {

        val normalized = value
            .replace(
                Regex("\\.\\d+(?=Z|[+-]\\d{2}:?\\d{2}$)"),
                ""
            )
            .replace(
                Regex("([+-]\\d{2}):(\\d{2})$"),
                "$1$2"
            )
            .replace(
                Regex("Z$"),
                "+0000"
            )

        val input = SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ssZ",
            Locale.US
        )

        val output = SimpleDateFormat(
            "dd/MM/yyyy 'às' HH:mm",
            Locale("pt", "BR")
        ).apply {
            timeZone = TimeZone.getTimeZone(
                "America/Sao_Paulo"
            )
        }

        val date = input.parse(normalized)

        if (date != null) {
            output.format(date)
        } else {
            "Data indisponível"
        }

    } catch (e: Exception) {
        "Data indisponível"
    }
}

@Composable
internal fun OccurrenceStatusBadge(
    situacao: String
) {

    val label = when (situacao) {
        "rascunho" -> "RASCUNHO"
        "publicada" -> "PUBLICADA"
        "arquivada" -> "ARQUIVADA"
        "excluida" -> "EXCLUÍDA"
        else -> "INDISPONÍVEL"
    }

    val color = when (situacao) {
        "rascunho" -> OccurrenceYellow
        "publicada" -> OccurrenceGreen
        "arquivada" -> OccurrenceSilver
        "excluida" -> OccurrenceRed
        else -> OccurrenceSilver
    }

    Box(
        modifier = Modifier
            .background(
                color.copy(alpha = 0.12f),
                RoundedCornerShape(6.dp)
            )
            .padding(
                horizontal = 9.dp,
                vertical = 5.dp
            )
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun OccurrenceCard(
    occurrence: OccurrenceSummary,
    onClick: () -> Unit
) {

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = OccurrencePanel
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = occurrence.protocolo,
                    color = OccurrenceBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                OccurrenceStatusBadge(
                    occurrence.situacao
                )
            }

            Text(
                text = occurrence.titulo.ifBlank {
                    "Ocorrência sem título"
                },
                color = OccurrenceWhite,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Jogador: " +
                    occurrence.jogador.ifBlank {
                        "Não informado"
                    },
                color = OccurrenceSilver,
                fontSize = 13.sp
            )

            Text(
                text = "Local: " +
                    occurrence.localOcorrencia.ifBlank {
                        "Não informado"
                    },
                color = OccurrenceSilver,
                fontSize = 13.sp
            )

            HorizontalDivider(
                color = OccurrenceSilver.copy(
                    alpha = 0.12f
                )
            )

            Text(
                text = "${occurrence.autorPatente} ${occurrence.autorNome}",
                color = OccurrenceWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = formatOccurrenceDate(
                    occurrence.publicadoEm
                        ?: occurrence.atualizadoEm
                ),
                color = OccurrenceSilver,
                fontSize = 12.sp
            )

            Text(
                text = if (
                    occurrence.situacao == "rascunho"
                ) {
                    "Evidências: ${occurrence.evidenciasConfirmadas}/${occurrence.totalEvidencias}"
                } else {
                    "Evidências anexadas: ${occurrence.evidenciasConfirmadas}"
                },
                color = OccurrenceBlue,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
internal fun OccurrenceEmptyState(
    titulo: String,
    descricao: String
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = OccurrencePanel
        ),
        shape = RoundedCornerShape(14.dp)
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                text = titulo,
                color = OccurrenceWhite,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = descricao,
                color = OccurrenceSilver,
                fontSize = 13.sp
            )
        }
    }
}
