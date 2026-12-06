package com.reduto.pmerj.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.AccountService
import com.reduto.pmerj.data.ContaIncompleta
import com.reduto.pmerj.data.SessionManager

@Composable
fun IncompleteAccountsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var contas by remember {
        mutableStateOf<List<ContaIncompleta>>(emptyList())
    }

    var loading by remember { mutableStateOf(true) }
    var autorizado by remember { mutableStateOf(false) }
    var pesquisa by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    BackHandler {
        onBack()
    }

    LaunchedEffect(reload) {
        loading = true
        autorizado = false
        erro = ""
        contas = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val permissao =
                AccountService.podeGerenciar(token)

            if (permissao.success && permissao.data == true) {
                autorizado = true

                val resultado =
                    AccountService.listarIncompletas(token)

                if (resultado.success) {
                    contas = resultado.data.orEmpty()
                } else {
                    erro = resultado.message
                }
            } else {
                erro = if (permissao.success) {
                    "Acesso administrativo negado."
                } else {
                    permissao.message
                }
            }
        }

        loading = false
    }

    val filtradas = contas.filter {
        it.email.orEmpty().contains(
            pesquisa,
            ignoreCase = true
        ) || it.id.contains(
            pesquisa,
            ignoreCase = true
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        OutlinedButton(onClick = onBack) {
            Text("Voltar")
        }

        Text(
            "CONTAS INCOMPLETAS",
            color = Color(0xFFF5F7FA),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Cadastros sem ficha funcional vinculada",
            color = Color(0xFFC0CCD9),
            fontSize = 13.sp
        )

        if (erro.isNotBlank()) {
            Text(
                erro,
                color = Color(0xFFFF7070)
            )
        }

        if (loading) {
            CircularProgressIndicator(
                color = Color(0xFF007BFF)
            )
        } else {
            OutlinedButton(
                onClick = { reload++ }
            ) {
                Text("Atualizar")
            }
        }

        if (autorizado && !loading) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF101F35)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "ATENÇÃO ADMINISTRATIVA",
                        color = Color(0xFFFBBF24),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )

                    Text(
                        "Estas contas existem no sistema de autenticação, mas não possuem ficha funcional. A exclusão definitiva está temporariamente desabilitada.",
                        color = Color(0xFFC0CCD9),
                        fontSize = 13.sp
                    )
                }
            }

            OutlinedTextField(
                value = pesquisa,
                onValueChange = { pesquisa = it },
                label = { Text("Pesquisar e-mail ou ID") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Text(
                "${filtradas.size} conta(s) encontrada(s)",
                color = Color(0xFFC0CCD9),
                fontSize = 12.sp
            )

            filtradas.forEach { conta ->

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF101F35)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(10.dp)
                    ) {

                        Text(
                            "CADASTRO INCOMPLETO",
                            color = Color(0xFFFBBF24),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            conta.email ?: "Sem e-mail",
                            color = Color(0xFFF5F7FA),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Criada em: ${conta.criadoEm.take(10)}",
                            color = Color(0xFFC0CCD9),
                            fontSize = 12.sp
                        )

                        Text(
                            if (conta.emailConfirmado) {
                                "E-mail confirmado"
                            } else {
                                "E-mail não confirmado"
                            },
                            color = if (conta.emailConfirmado) {
                                Color(0xFF4ADE80)
                            } else {
                                Color(0xFFFBBF24)
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )

                        HorizontalDivider(
                            color = Color(0xFF263850)
                        )

                        Text(
                            "IDENTIFICADOR DA CONTA",
                            color = Color(0xFF8494A8),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            conta.id,
                            color = Color(0xFFC0CCD9),
                            fontSize = 11.sp
                        )

                        OutlinedButton(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Exclusão indisponível")
                        }
                    }
                }
            }

            if (filtradas.isEmpty() && erro.isBlank()) {
                Text(
                    "Nenhuma conta incompleta encontrada.",
                    color = Color(0xFFC0CCD9)
                )
            }
        }
    }
}
