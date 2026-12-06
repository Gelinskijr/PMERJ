package com.reduto.pmerj.ui.promotions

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*

@Composable
fun PromotionScreen(
    policial: Policial,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current

    var allowed by remember(policial.id) {
        mutableStateOf<Set<String>>(emptySet())
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var reload by remember {
        mutableStateOf(0)
    }

    LaunchedEffect(policial.id, reload) {
        loading = true
        error = null
        allowed = emptySet()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            error = "Sessão expirada."
        } else {
            val result = PermissionService.minhasPermissoes(token)

            if (result.success) {
                allowed = result.data.orEmpty()
                    .filter { it.permitido == true }
                    .map { it.codigo }
                    .toSet()
            } else {
                error = result.message
            }
        }

        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = "CENTRAL DE PROMOÇÕES",
            color = Color(0xFF007BFF),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Gestão de carreira",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Movimentações hierárquicas e evolução funcional.",
            color = Color(0xFFC0CCD9),
            fontSize = 14.sp
        )

        if (loading) {
            CircularProgressIndicator(
                color = Color(0xFF007BFF)
            )
        } else if (error != null) {

            Text(
                text = error.orEmpty(),
                color = Color(0xFFF87171)
            )

            OutlinedButton(
                onClick = { reload++ }
            ) {
                Text("Tentar novamente")
            }

        } else {

            if ("promocoes.promover" in allowed) {
                PromotionOption(
                    title = "Promover policial",
                    description = "Conceder uma patente superior",
                    icon = Icons.Default.KeyboardArrowUp,
                    accent = Color(0xFF4ADE80),
                    onClick = {
                        onNavigate("promocoes_promover")
                    }
                )
            }

            if ("promocoes.rebaixar" in allowed) {
                PromotionOption(
                    title = "Rebaixar policial",
                    description = "Realizar movimentação disciplinar",
                    icon = Icons.Default.KeyboardArrowDown,
                    accent = Color(0xFFF87171),
                    onClick = {
                        onNavigate("promocoes_rebaixar")
                    }
                )
            }

            if ("promocoes.ver" in allowed) {
                PromotionOption(
                    title = "Histórico institucional",
                    description = "Consultar movimentações do efetivo",
                    icon = Icons.Default.List,
                    accent = Color(0xFF007BFF),
                    onClick = {
                        onNavigate("promocoes_historico")
                    }
                )
            }

            PromotionOption(
                title = "Minha trajetória",
                description = "Consultar meu histórico funcional",
                icon = Icons.Default.Person,
                accent = Color(0xFF007BFF),
                onClick = {
                    onNavigate("promocoes_pessoal")
                }
            )

            PromotionOption(
                title = "Hierarquia institucional",
                description = "Conhecer as patentes da corporação",
                icon = Icons.Default.Info,
                accent = Color(0xFFC0CCD9),
                onClick = {
                    onNavigate("promocoes_hierarquia")
                }
            )
        }
    }
}

@Composable
private fun PromotionOption(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF101F35)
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
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = description,
                    color = Color(0xFFC0CCD9),
                    fontSize = 12.sp
                )
            }

            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFFC0CCD9)
            )
        }
    }
}
