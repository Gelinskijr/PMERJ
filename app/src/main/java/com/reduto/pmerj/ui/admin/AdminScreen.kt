package com.reduto.pmerj.ui.admin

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

private val Panel = Color(0xFF101F35)
private val Blue = Color(0xFF007BFF)
private val Silver = Color(0xFFC0CCD9)

@Composable
fun AdminScreen(
    policial: Policial,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current

    var permissions by remember {
        mutableStateOf<List<Permissao>>(emptyList())
    }

    var podeGerenciarContas by remember {
        mutableStateOf(false)
    }

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(policial.id, reload) {
        loading = true
        error = ""
        permissions = emptyList()
        podeGerenciarContas = false

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            error = "Sessao indisponivel. Entre novamente."
        } else {
            val result = PermissionService.minhasPermissoes(token)

            if (result.success) {
                permissions = result.data.orEmpty()

                val contasResult =
                    AccountService.podeGerenciar(token)

                podeGerenciarContas =
                    contasResult.success &&
                    contasResult.data == true
            } else {
                error = result.message
            }
        }

        loading = false
    }

    val allowed = permissions
        .filter { it.permitido == true }
        .map { it.codigo }
        .toSet()

    Text(
        "CENTRAL ADMINISTRATIVA",
        color = Silver,
        fontSize = 11.sp,
        letterSpacing = 2.sp
    )

    Spacer(Modifier.height(12.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Panel
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Icon(
                Icons.Default.AdminPanelSettings,
                null,
                tint = Blue,
                modifier = Modifier.size(42.dp)
            )

            Spacer(Modifier.height(14.dp))

            Text(
                "${policial.patente} ${policial.nome}",
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                policial.divisao,
                color = Silver,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = Color(0xFF20334D))
            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "${allowed.size}",
                        color = Blue,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Autorizacoes",
                        color = Silver,
                        fontSize = 12.sp
                    )
                }

                Column {
                    Text(
                        "${permissions.size}",
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Permissoes",
                        color = Silver,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(24.dp))

    if (loading) {
        CircularProgressIndicator(color = Blue)

        Spacer(Modifier.height(12.dp))

        Text(
            "Verificando autorizacoes...",
            color = Silver
        )

        return
    }

    if (error.isNotEmpty()) {
        Text(
            error,
            color = Color(0xFFFF7777)
        )

        TextButton(onClick = { reload++ }) {
            Text("Tentar novamente", color = Blue)
        }

        return
    }

    Text(
        "Gestao institucional",
        color = Color.White,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(16.dp))

    var visibleModules = 0

    if ("efetivo.ver" in allowed) {
        visibleModules++

        AdminOption(
            "Efetivo institucional",
            "Consultar policiais cadastrados",
            Icons.Default.Groups
        ) {
            onNavigate("admin_efetivo")
        }
    }

    if ("permissoes.gerenciar" in allowed) {
        visibleModules++

        AdminOption(
            "Permissoes por patente",
            "Autorizacoes hierarquicas",
            Icons.Default.MilitaryTech
        ) {
            onNavigate("admin_patentes")
        }

        AdminOption(
            "Permissoes individuais",
            "Controle personalizado de acesso",
            Icons.Default.Person
        ) {
            onNavigate("admin_individual")
        }
    }

    if ("auditoria.ver" in allowed) {
        visibleModules++

        AdminOption(
            "Auditoria institucional",
            "Historico de acoes administrativas",
            Icons.Default.Assignment
        ) {
            onNavigate("admin_auditoria")
        }
    }

    if ("corregedoria.ver" in allowed) {
        visibleModules++

        AdminOption(
            "Corregedoria",
            "Denuncias e investigacoes",
            Icons.Default.Gavel
        ) {
            onNavigate("admin_corregedoria")
        }
    }

    if (podeGerenciarContas) {
        visibleModules++

        AdminOption(
            "Central de Contas",
            "Gerenciamento de cadastros e acessos",
            Icons.Default.AdminPanelSettings
        ) {
            onNavigate("admin_contas")
        }
    }

    if (visibleModules == 0) {
        Text(
            "Nenhum modulo administrativo autorizado.",
            color = Silver
        )
    }

    TextButton(onClick = { reload++ }) {
        Icon(Icons.Default.Refresh, null, tint = Blue)
        Spacer(Modifier.width(8.dp))
        Text("Atualizar autorizacoes", color = Blue)
    }

    Spacer(Modifier.height(12.dp))

    Text(
        "PMERJ - Sistema de gestao institucional",
        color = Silver,
        fontSize = 10.sp
    )
}

@Composable
private fun AdminOption(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Panel
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                null,
                tint = Blue,
                modifier = Modifier.size(32.dp)
            )

            Spacer(Modifier.width(16.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    description,
                    color = Silver,
                    fontSize = 12.sp
                )
            }

            Icon(
                Icons.Default.ChevronRight,
                null,
                tint = Silver
            )
        }
    }
}
