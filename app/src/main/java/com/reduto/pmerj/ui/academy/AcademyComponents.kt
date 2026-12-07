package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val AcademyBlue = Color(0xFF007BFF)
internal val AcademyPanel = Color(0xFF101F35)
internal val AcademySilver = Color(0xFFC0CCD9)
internal val AcademyGreen = Color(0xFF4ADE80)
internal val AcademyRed = Color(0xFFF87171)
internal val AcademyYellow = Color(0xFFFBBF24)

@Composable
internal fun AcademyHeader(
    title: String,
    description: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = "ACADEMIA POLICIAL",
            color = AcademyBlue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = title,
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = description,
            color = AcademySilver,
            fontSize = 14.sp
        )
    }
}

@Composable
internal fun AcademySection(
    title: String
) {
    Text(
        text = title.uppercase(),
        color = AcademySilver,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(
            top = 8.dp,
            bottom = 2.dp
        )
    )
}

@Composable
internal fun AcademyCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = AcademyPanel
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
internal fun AcademyOption(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color = AcademyBlue,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = AcademyPanel
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(30.dp)
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = description,
                    color = AcademySilver,
                    fontSize = 12.sp
                )
            }

            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = AcademySilver
            )
        }
    }
}

@Composable
internal fun AcademyLoading(
    message: String = "Carregando informações..."
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(
            color = AcademyBlue
        )

        Text(
            text = message,
            color = AcademySilver,
            fontSize = 13.sp
        )
    }
}

@Composable
internal fun AcademyError(
    message: String,
    onRetry: () -> Unit
) {
    AcademyCard {
        Text(
            text = message,
            color = AcademyRed,
            fontSize = 14.sp
        )

        OutlinedButton(
            onClick = onRetry
        ) {
            Text("Tentar novamente")
        }
    }
}

@Composable
internal fun AcademyEmpty(
    title: String,
    description: String
) {
    AcademyCard {
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text = description,
            color = AcademySilver,
            fontSize = 13.sp
        )
    }
}

internal fun academyStatusLabel(
    status: String
): String {
    return when (status) {
        "planejamento" -> "PLANEJAMENTO"
        "matriculado" -> "MATRICULADO"
        "em_formacao" -> "EM FORMAÇÃO"
        "em_recuperacao" -> "EM RECUPERAÇÃO"
        "aprovado" -> "APROVADO"
        "reprovado" -> "REPROVADO"
        "formado" -> "FORMADO"
        "desligado" -> "DESLIGADO"
        "concluida" -> "CONCLUÍDA"
        "cancelada" -> "CANCELADA"
        "agendada" -> "AGENDADA"
        "em_andamento" -> "EM ANDAMENTO"
        "rascunho" -> "RASCUNHO"
        "publicada" -> "PUBLICADA"
        "publicado" -> "PUBLICADO"
        "disponivel" -> "DISPONÍVEL"
        "encerrada" -> "ENCERRADA"
        "arquivada" -> "ARQUIVADA"
        "arquivado" -> "ARQUIVADO"
        "entregue" -> "ENTREGUE"
        "corrigida" -> "CORRIGIDA"
        "expirada" -> "EXPIRADA"
        "presente" -> "PRESENTE"
        "ausente" -> "AUSENTE"
        "atrasado" -> "ATRASADO"
        "justificado" -> "JUSTIFICADO"
        "valido" -> "VÁLIDO"
        "revogado" -> "REVOGADO"
        else -> status.replace("_", " ").uppercase()
    }
}

@Composable
internal fun AcademyStatus(
    status: String
) {
    val color = when (status) {
        "aprovado", "formado", "valido",
        "presente", "concluida",
        "publicada", "publicado",
        "disponivel", "em_formacao" -> AcademyGreen

        "reprovado", "desligado",
        "cancelada", "revogado",
        "ausente", "expirada" -> AcademyRed

        "planejamento", "em_recuperacao",
        "atrasado", "rascunho" -> AcademyYellow

        else -> AcademySilver
    }

    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = academyStatusLabel(status),
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                horizontal = 9.dp,
                vertical = 5.dp
            )
        )
    }
}
