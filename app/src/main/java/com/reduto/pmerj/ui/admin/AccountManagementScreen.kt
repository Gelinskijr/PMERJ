package com.reduto.pmerj.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.reduto.pmerj.data.AccountService
import com.reduto.pmerj.data.SessionManager

@Composable
fun AccountManagementScreen(
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current

    var loading by remember { mutableStateOf(true) }
    var autorizado by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        autorizado = false
        erro = ""

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada. Entre novamente."
        } else {
            val resultado = AccountService.podeGerenciar(token)

            if (resultado.success) {
                autorizado = resultado.data == true

                if (!autorizado) {
                    erro = "Acesso restrito ao administrador principal."
                }
            } else {
                erro = resultado.message
            }
        }

        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        Text(
            text = "CENTRAL DE CONTAS",
            color = Color(0xFFF5F7FA),
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "COMANDO-GERAL • PMERJ",
            color = Color(0xFF007BFF),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )

        if (loading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(30.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color(0xFF007BFF)
                )
            }
        } else if (!autorizado) {

            Text(
                text = erro,
                color = Color(0xFFFF7070)
            )

            OutlinedButton(
                onClick = { reload++ }
            ) {
                Text("Tentar novamente")
            }

        } else {

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF101F35)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ACESSO AUTORIZADO",
                        color = Color(0xFF4ADE80),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )

                    Text(
                        text = "Gerenciamento administrativo de contas, cadastros e acessos.",
                        color = Color(0xFFC0CCD9),
                        fontSize = 14.sp
                    )
                }
            }

            AccountMenuCard(
                titulo = "Contas vinculadas",
                descricao = "Consultar e arquivar policiais cadastrados.",
                sigla = "01",
                onClick = {
                    onNavigate("admin_contas_vinculadas")
                }
            )

            AccountMenuCard(
                titulo = "Contas arquivadas",
                descricao = "Consultar, restaurar e bloquear acessos.",
                sigla = "02",
                onClick = {
                    onNavigate("admin_contas_arquivadas")
                }
            )

            AccountMenuCard(
                titulo = "Contas incompletas",
                descricao = "Consultar cadastros sem ficha funcional.",
                sigla = "03",
                onClick = {
                    onNavigate("admin_contas_incompletas")
                }
            )

            AccountMenuCard(
                titulo = "Auditoria administrativa",
                descricao = "Consultar o histórico de operações.",
                sigla = "04",
                onClick = {
                    onNavigate("admin_auditoria")
                }
            )

            Text(
                text = "AMBIENTE ADMINISTRATIVO RESTRITO",
                color = Color(0xFF8494A8),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun AccountMenuCard(
    titulo: String,
    descricao: String,
    sigla: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF101F35)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        Color(0xFF007BFF).copy(alpha = 0.12f),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = sigla,
                    color = Color(0xFF007BFF),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = titulo,
                    color = Color(0xFFF5F7FA),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = descricao,
                    color = Color(0xFFC0CCD9),
                    fontSize = 12.sp
                )
            }

            Text(
                text = "›",
                color = Color(0xFF007BFF),
                fontSize = 28.sp
            )
        }
    }
}
