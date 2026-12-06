package com.reduto.pmerj.ui.promotions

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
fun RankHierarchyScreen(
    policial: Policial,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var patentes by remember {
        mutableStateOf<List<Patente>>(emptyList())
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var erro by remember {
        mutableStateOf<String?>(null)
    }

    var reload by remember {
        mutableStateOf(0)
    }

    LaunchedEffect(policial.id, reload) {
        loading = true
        erro = null
        patentes = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val resultado =
                PermissionService.listarPatentes(token)

            if (resultado.success) {
                patentes = resultado.data.orEmpty()
                    .filter { it.ativo }
                    .sortedByDescending { it.nivel }
            } else {
                erro = resultado.message
            }
        }

        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = "ESTRUTURA ORGANIZACIONAL",
            color = Color(0xFF007BFF),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Hierarquia institucional",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Conheça a estrutura hierárquica da corporação.",
            color = Color(0xFFC0CCD9),
            fontSize = 13.sp
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF101F35)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement =
                    Arrangement.spacedBy(6.dp)
            ) {

                Text(
                    text = "SUA PATENTE",
                    color = Color(0xFF007BFF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = policial.patente,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = policial.divisao,
                    color = Color(0xFFC0CCD9),
                    fontSize = 13.sp
                )
            }
        }

        if (loading) {

            CircularProgressIndicator(
                color = Color(0xFF007BFF)
            )

        } else if (erro != null) {

            Text(
                text = erro.orEmpty(),
                color = Color(0xFFF87171)
            )

            OutlinedButton(
                onClick = { reload++ }
            ) {
                Text("Tentar novamente")
            }

        } else if (patentes.isEmpty()) {

            Text(
                text = "Nenhuma patente disponível.",
                color = Color(0xFFC0CCD9)
            )

        } else {

            Text(
                text = "${patentes.size} patentes institucionais",
                color = Color(0xFFC0CCD9),
                fontSize = 12.sp
            )

            patentes.forEach { patente ->

                RankHierarchyCard(
                    patente = patente,
                    atual = patente.nome == policial.patente
                )
            }
        }

        OutlinedButton(
            onClick = { reload++ },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {

            Icon(
                Icons.Default.Refresh,
                contentDescription = null
            )

            Spacer(Modifier.width(8.dp))

            Text("Atualizar hierarquia")
        }
    }
}

@Composable
private fun RankHierarchyCard(
    patente: Patente,
    atual: Boolean
) {

    val categoria = when {
        patente.nivel >= 10 -> "Oficiais superiores"
        patente.nivel == 9 -> "Oficial intermediário"
        patente.nivel >= 7 -> "Oficiais subalternos"
        patente.nivel >= 2 -> "Praças graduados"
        patente.nivel == 1 -> "Praça"
        else -> "Formação"
    }

    val accent = when {
        patente.nivel >= 10 -> Color(0xFFE5C76B)
        patente.nivel >= 7 -> Color(0xFFC0CCD9)
        else -> Color(0xFF007BFF)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (atual)
                Color(0xFF17365C)
            else
                Color(0xFF101F35)
        )
    ) {

        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement =
                Arrangement.spacedBy(14.dp)
        ) {

            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                    Arrangement.spacedBy(4.dp)
            ) {

                Text(
                    text = patente.nome,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = categoria,
                    color = Color(0xFFC0CCD9),
                    fontSize = 12.sp
                )

                if (atual) {
                    Text(
                        text = "SUA PATENTE ATUAL",
                        color = Color(0xFF60A5FA),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "NÍVEL ${patente.nivel}",
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
