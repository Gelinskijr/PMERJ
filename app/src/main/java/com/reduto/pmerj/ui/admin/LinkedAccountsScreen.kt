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
import com.reduto.pmerj.data.EfetivoService
import com.reduto.pmerj.data.PolicialResumo
import com.reduto.pmerj.data.SessionManager
import kotlinx.coroutines.launch

@Composable
fun LinkedAccountsScreen(
    policialAtualId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var contas by remember {
        mutableStateOf<List<PolicialResumo>>(emptyList())
    }

    var pesquisa by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var autorizado by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf("") }
    var mensagem by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    var selecionado by remember {
        mutableStateOf<PolicialResumo?>(null)
    }

    var motivo by remember { mutableStateOf("") }

    var desbloquearConta by remember {
        mutableStateOf<PolicialResumo?>(null)
    }

    BackHandler {
        if (!busy) {
            if (desbloquearConta != null) {
                desbloquearConta = null
            } else if (selecionado != null) {
                selecionado = null
            } else {
                onBack()
            }
        }
    }

    LaunchedEffect(reload) {
        loading = true
        erro = ""
        autorizado = false
        contas = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val permissao = AccountService.podeGerenciar(token)

            if (permissao.success && permissao.data == true) {
                autorizado = true

                val resultado = EfetivoService.listarEfetivo(token)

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
            "CONTAS VINCULADAS",
            color = Color(0xFFF5F7FA),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Gerenciamento de contas policiais",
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
                label = { Text("Pesquisar policial") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Text(
                "${filtradas.size} conta(s) encontrada(s)",
                color = Color(0xFFC0CCD9),
                fontSize = 12.sp
            )

            filtradas.forEach { conta ->

                val protegida = conta.id == policialAtualId

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF101F35)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        Text(
                            conta.nome,
                            color = Color(0xFFF5F7FA),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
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
                            "Situação: ${conta.situacao.uppercase()}",
                            color = when (conta.situacao) {
                                "ativo" -> Color(0xFF4ADE80)
                                "afastado" -> Color(0xFFFBBF24)
                                else -> Color(0xFFFF7070)
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        if (!protegida &&
                            conta.situacao == "exonerado"
                        ) {
                            OutlinedButton(
                                onClick = {
                                    desbloquearConta = conta
                                },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Reaplicar desbloqueio")
                            }
                        }

                        if (protegida) {
                            Text(
                                "CONTA PROTEGIDA",
                                color = Color(0xFF4ADE80),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            OutlinedButton(
                                onClick = {
                                    motivo = ""
                                    selecionado = conta
                                },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Arquivar conta",
                                    color = Color(0xFFFF7070)
                                )
                            }
                        }
                    }
                }
            }

            if (filtradas.isEmpty()) {
                Text(
                    "Nenhuma conta encontrada.",
                    color = Color(0xFFC0CCD9)
                )
            }
        }
    }

    desbloquearConta?.let { conta ->

        AlertDialog(
            onDismissRequest = {
                if (!busy) desbloquearConta = null
            },
            title = {
                Text("Desbloquear autenticacao")
            },
            text = {
                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Reaplicar desbloqueio para ${conta.nome}?"
                    )

                    Text(
                        "Esta operacao nao reintegra o policial nem concede permissoes funcionais."
                    )

                    if (busy) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        mensagem = ""
                        erro = ""

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    mensagem = "Sessao expirada."
                                } else {
                                    val resultado =
                                        AccountService.alterarAcesso(
                                            token,
                                            conta.id,
                                            false
                                        )

                                    mensagem = if (resultado.success) {
                                        "Desbloqueio de autenticacao confirmado."
                                    } else {
                                        resultado.message
                                    }
                                }

                                desbloquearConta = null
                                reload++

                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text(
                        if (busy) "Processando..."
                        else "Desbloquear"
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { desbloquearConta = null },
                    enabled = !busy
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    selecionado?.let { conta ->

        AlertDialog(
            onDismissRequest = {
                if (!busy) selecionado = null
            },
            title = {
                Text("Arquivar conta")
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Deseja arquivar a conta de ${conta.nome}?"
                    )

                    Text(
                        "O policial será exonerado, removido da listagem convencional e terá seu acesso bloqueado, se a operação de autenticação for concluída."
                    )

                    Text(
                        "O histórico funcional será preservado."
                    )

                    OutlinedTextField(
                        value = motivo,
                        onValueChange = {
                            if (it.length <= 2000) motivo = it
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

                    if (busy) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy &&
                        motivo.trim().length in 10..2000,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB91C1C)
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
                                    erro = "Sessão expirada."
                                    selecionado = null
                                    return@launch
                                }

                                val arquivo = AccountService.arquivar(
                                    token,
                                    conta.id,
                                    motivo.trim()
                                )

                                if (!arquivo.success) {
                                    erro = arquivo.message
                                    selecionado = null
                                    reload++
                                    return@launch
                                }

                                val bloqueio =
                                    AccountService.alterarAcesso(
                                        token,
                                        conta.id,
                                        true
                                    )

                                if (bloqueio.success) {
                                    mensagem =
                                        "Conta arquivada e bloqueada com sucesso."
                                } else {
                                    mensagem =
                                        "Conta arquivada. Bloqueio de autenticação não confirmado. Verifique na aba de contas arquivadas."
                                }

                                selecionado = null
                                motivo = ""
                                reload++

                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text(
                        if (busy) "Processando..." else "Arquivar"
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { selecionado = null },
                    enabled = !busy
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
