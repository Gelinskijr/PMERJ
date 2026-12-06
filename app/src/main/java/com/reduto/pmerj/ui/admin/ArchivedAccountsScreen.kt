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
import com.reduto.pmerj.data.ContaArquivada
import com.reduto.pmerj.data.SessionManager
import kotlinx.coroutines.launch

@Composable
fun ArchivedAccountsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var contas by remember {
        mutableStateOf<List<ContaArquivada>>(emptyList())
    }

    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var autorizado by remember { mutableStateOf(false) }
    var pesquisa by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf("") }
    var mensagem by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    var selecionada by remember {
        mutableStateOf<ContaArquivada?>(null)
    }

    var restaurar by remember { mutableStateOf(false) }
    var motivo by remember { mutableStateOf("") }

    BackHandler {
        if (!busy) {
            if (selecionada != null) {
                selecionada = null
            } else {
                onBack()
            }
        }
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
            val permissao = AccountService.podeGerenciar(token)

            if (permissao.success && permissao.data == true) {
                autorizado = true

                val resultado =
                    AccountService.listarArquivadas(token)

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
        it.nome.contains(pesquisa, ignoreCase = true) ||
        it.matricula.contains(pesquisa, ignoreCase = true) ||
        it.patente.contains(pesquisa, ignoreCase = true)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onBack,
            enabled = !busy
        ) {
            Text("Voltar")
        }

        Text(
            "CONTAS ARQUIVADAS",
            color = Color(0xFFF5F7FA),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Arquivo administrativo do Comando-Geral",
            color = Color(0xFFC0CCD9),
            fontSize = 13.sp
        )

        if (mensagem.isNotBlank()) {
            Text(
                mensagem,
                color = Color(0xFFC0CCD9)
            )
        }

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
                onClick = { reload++ },
                enabled = !busy
            ) {
                Text("Atualizar")
            }
        }

        if (autorizado && !loading) {

            OutlinedTextField(
                value = pesquisa,
                onValueChange = { pesquisa = it },
                label = { Text("Pesquisar conta arquivada") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Text(
                "${filtradas.size} conta(s) arquivada(s)",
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
                            Arrangement.spacedBy(9.dp)
                    ) {
                        Text(
                            "CONTA ARQUIVADA",
                            color = Color(0xFFFBBF24),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            conta.nome,
                            color = Color(0xFFF5F7FA),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "${conta.patente} • ${conta.matricula}",
                            color = Color(0xFF007BFF),
                            fontSize = 13.sp
                        )

                        Text(
                            conta.divisao,
                            color = Color(0xFFC0CCD9)
                        )

                        Text(
                            "Arquivada em: ${
                                conta.arquivadoEm?.take(10)
                                    ?: "Não informado"
                            }",
                            color = Color(0xFFC0CCD9),
                            fontSize = 12.sp
                        )

                        HorizontalDivider(
                            color = Color(0xFF263850)
                        )

                        Text(
                            "JUSTIFICATIVA",
                            color = Color(0xFF8494A8),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            conta.motivoArquivamento
                                ?: "Não informado",
                            color = Color(0xFFC0CCD9),
                            fontSize = 13.sp
                        )

                        Button(
                            onClick = {
                                motivo = ""
                                restaurar = true
                                selecionada = conta
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF007BFF)
                            )
                        ) {
                            Text("Restaurar conta")
                        }

                        OutlinedButton(
                            onClick = {
                                restaurar = false
                                selecionada = conta
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Reaplicar bloqueio de acesso")
                        }
                    }
                }
            }

            if (filtradas.isEmpty() && erro.isBlank()) {
                Text(
                    "Nenhuma conta arquivada encontrada.",
                    color = Color(0xFFC0CCD9)
                )
            }
        }
    }

    selecionada?.let { conta ->

        AlertDialog(
            onDismissRequest = {
                if (!busy) selecionada = null
            },
            title = {
                Text(
                    if (restaurar) {
                        "Restaurar conta"
                    } else {
                        "Bloquear autenticação"
                    }
                )
            },
            text = {
                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {
                    Text("Policial: ${conta.nome}")

                    if (restaurar) {
                        Text(
                            "A conta retornará ao efetivo, mas permanecerá exonerada até uma reintegração autorizada."
                        )

                        Text(
                            "O desbloqueio de autenticação será solicitado separadamente."
                        )

                        OutlinedTextField(
                            value = motivo,
                            onValueChange = {
                                if (it.length <= 2000) {
                                    motivo = it
                                }
                            },
                            label = { Text("Justificativa") },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )

                        Text(
                            "${motivo.length}/2000",
                            fontSize = 11.sp
                        )
                    } else {
                        Text(
                            "Deseja reaplicar o bloqueio de autenticação desta conta arquivada?"
                        )
                    }

                    if (busy) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy && (
                        !restaurar ||
                        motivo.trim().length in 10..2000
                    ),
                    onClick = {
                        busy = true
                        erro = ""
                        mensagem = ""

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    mensagem = "Sessão expirada."
                                    selecionada = null
                                    return@launch
                                }

                                if (restaurar) {

                                    val resultado =
                                        AccountService.restaurar(
                                            token,
                                            conta.id,
                                            motivo.trim()
                                        )

                                    if (!resultado.success) {
                                        mensagem = resultado.message
                                        selecionada = null
                                        reload++
                                        return@launch
                                    }

                                    val acesso =
                                        AccountService.alterarAcesso(
                                            token,
                                            conta.id,
                                            false
                                        )

                                    mensagem = if (acesso.success) {
                                        "Conta restaurada e autenticação desbloqueada. O policial permanece exonerado."
                                    } else {
                                        "Conta restaurada, mas desbloqueio não confirmado. Verifique o acesso na administração."
                                    }

                                } else {

                                    val resultado =
                                        AccountService.alterarAcesso(
                                            token,
                                            conta.id,
                                            true
                                        )

                                    mensagem = if (resultado.success) {
                                        "Bloqueio de autenticação confirmado."
                                    } else {
                                        resultado.message
                                    }
                                }

                                selecionada = null
                                motivo = ""
                                reload++

                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text(
                        if (busy) {
                            "Processando..."
                        } else {
                            "Confirmar"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { selecionada = null },
                    enabled = !busy
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
