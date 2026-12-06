package com.reduto.pmerj.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch

private val EdBlue = Color(0xFF007BFF)
private val EdPanel = Color(0xFF101F35)
private val EdSilver = Color(0xFFC0CCD9)
private val EdRed = Color(0xFFFF7777)

@Composable
fun EditarPolicialScreen(
    policial: FichaPolicial,
    onBack: () -> Unit,
    onSuccess: () -> Unit
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nome by remember(policial.id) {
        mutableStateOf(policial.nome)
    }

    var rg by remember(policial.id) {
        mutableStateOf(policial.rg)
    }

    var matricula by remember(policial.id) {
        mutableStateOf(policial.matricula)
    }

    var divisao by remember(policial.id) {
        mutableStateOf(policial.divisao)
    }

    var busy by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf(false) }
    var descartar by remember { mutableStateOf(false) }

    val alterado =
        nome.trim() != policial.nome ||
        rg.trim() != policial.rg ||
        matricula.trim() != policial.matricula ||
        divisao.trim() != policial.divisao

    fun voltar() {
        if (!busy) {
            if (alterado) {
                descartar = true
            } else {
                onBack()
            }
        }
    }

    BackHandler {
        voltar()
    }

    TextButton(
        onClick = { voltar() },
        enabled = !busy
    ) {
        Icon(Icons.Default.ArrowBack, null)
        Spacer(Modifier.width(8.dp))
        Text("Voltar a ficha")
    }

    Text(
        "GESTAO DO EFETIVO",
        color = EdSilver,
        fontSize = 11.sp,
        letterSpacing = 2.sp
    )

    Spacer(Modifier.height(12.dp))

    Text(
        "Editar cadastro",
        color = Color.White,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(16.dp))

    if (!policial.podeEditar) {

        Text(
            "Voce nao possui autorizacao para editar este policial.",
            color = EdRed
        )

        return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = EdPanel
        ),
        shape = RoundedCornerShape(14.dp)
    ) {

        Column(Modifier.padding(18.dp)) {

            Text(
                policial.nome,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                policial.patente,
                color = EdBlue,
                fontSize = 14.sp
            )

            Text(
                policial.matricula,
                color = EdSilver,
                fontSize = 12.sp
            )
        }
    }

    Spacer(Modifier.height(24.dp))

    Text(
        "DADOS FUNCIONAIS",
        color = EdSilver,
        fontSize = 11.sp,
        letterSpacing = 1.sp
    )

    Spacer(Modifier.height(12.dp))

    EdCampo(
        "Nome completo",
        nome,
        !busy
    ) {
        nome = it.take(100)
    }

    EdCampo(
        "Registro Geral (RG)",
        rg,
        !busy
    ) {
        rg = it.take(30)
    }

    EdCampo(
        "Matricula funcional",
        matricula,
        !busy
    ) {
        matricula = it.take(40)
    }

    EdCampo(
        "Divisao policial",
        divisao,
        !busy
    ) {
        divisao = it.take(100)
    }

    Spacer(Modifier.height(12.dp))

    HorizontalDivider(
        color = Color(0xFF20334D)
    )

    Spacer(Modifier.height(16.dp))

    Text(
        "INFORMACOES PROTEGIDAS",
        color = EdSilver,
        fontSize = 11.sp,
        letterSpacing = 1.sp
    )

    Spacer(Modifier.height(10.dp))

    OutlinedTextField(
        value = policial.patente,
        onValueChange = {},
        label = { Text("Patente atual") },
        readOnly = true,
        trailingIcon = {
            Icon(Icons.Default.Lock, null)
        },
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(Modifier.height(10.dp))

    OutlinedTextField(
        value = policial.situacaoFormatada,
        onValueChange = {},
        label = { Text("Situacao funcional") },
        readOnly = true,
        trailingIcon = {
            Icon(Icons.Default.Lock, null)
        },
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(Modifier.height(12.dp))

    Text(
        "Patente e situacao funcional possuem procedimentos administrativos proprios.",
        color = EdSilver,
        fontSize = 12.sp
    )

    if (erro.isNotBlank()) {

        Spacer(Modifier.height(12.dp))

        Text(erro, color = EdRed)
    }

    Spacer(Modifier.height(24.dp))

    Button(
        enabled = !busy && alterado,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = EdBlue
        ),
        onClick = {

            erro = when {

                nome.trim().length !in 3..100 ->
                    "Informe um nome valido."

                rg.trim().length !in 1..30 ->
                    "Informe um RG valido."

                matricula.trim().length !in 1..40 ->
                    "Informe uma matricula valida."

                divisao.trim().length !in 2..100 ->
                    "Informe uma divisao valida."

                else -> ""
            }

            if (erro.isBlank()) {
                confirmar = true
            }
        }
    ) {

        if (busy) {

            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
            )

        } else {

            Icon(Icons.Default.Save, null)

            Spacer(Modifier.width(8.dp))

            Text("Salvar alteracoes")
        }
    }

    Spacer(Modifier.height(12.dp))

    Text(
        "Todas as alteracoes serao registradas na auditoria institucional.",
        color = EdSilver,
        fontSize = 11.sp
    )

    if (descartar) {

        AlertDialog(
            onDismissRequest = {
                descartar = false
            },
            title = {
                Text("Descartar alteracoes?")
            },
            text = {
                Text(
                    "Existem alteracoes que ainda nao foram salvas."
                )
            },
            dismissButton = {

                TextButton(
                    onClick = {
                        descartar = false
                    }
                ) {
                    Text("Continuar editando")
                }
            },
            confirmButton = {

                TextButton(
                    onClick = {
                        descartar = false
                        onBack()
                    }
                ) {
                    Text("Descartar", color = EdRed)
                }
            }
        )
    }

    if (confirmar) {

        AlertDialog(
            onDismissRequest = {
                confirmar = false
            },
            title = {
                Text("Confirmar alteracoes")
            },
            text = {

                Column {

                    Text(
                        "Deseja atualizar o cadastro deste policial?"
                    )

                    Spacer(Modifier.height(12.dp))

                    if (nome.trim() != policial.nome) {
                        Text(
                            "Nome: ${policial.nome} -> ${nome.trim()}"
                        )
                    }

                    if (rg.trim() != policial.rg) {
                        Text(
                            "RG: ${policial.rg} -> ${rg.trim()}"
                        )
                    }

                    if (matricula.trim() != policial.matricula) {
                        Text(
                            "Matricula: ${policial.matricula} -> ${matricula.trim()}"
                        )
                    }

                    if (divisao.trim() != policial.divisao) {
                        Text(
                            "Divisao: ${policial.divisao} -> ${divisao.trim()}"
                        )
                    }
                }
            },
            dismissButton = {

                TextButton(
                    onClick = {
                        confirmar = false
                    }
                ) {
                    Text("Cancelar")
                }
            },
            confirmButton = {

                TextButton(
                    enabled = !busy,
                    onClick = {

                        if (!busy) {

                            confirmar = false
                            busy = true
                            erro = ""

                            scope.launch {

                                try {

                                    val token =
                                        SessionManager
                                            .getAccessToken(context)

                                    if (token.isNullOrBlank()) {

                                        erro = "Sessao expirada."

                                    } else {

                                        val resultado =
                                            EfetivoAdminService
                                                .editarPolicial(
                                                    token,
                                                    policial.id,
                                                    EdicaoPolicial(
                                                        nome = nome,
                                                        rg = rg,
                                                        matricula = matricula,
                                                        divisao = divisao
                                                    )
                                                )

                                        if (resultado.success) {

                                            onSuccess()

                                        } else {

                                            erro = resultado.message
                                        }
                                    }

                                } finally {
                                    busy = false
                                }
                            }
                        }
                    }
                ) {
                    Text("Confirmar")
                }
            }
        )
    }
}

@Composable
private fun EdCampo(
    label: String,
    value: String,
    enabled: Boolean,
    onChange: (String) -> Unit
) {

    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(Modifier.height(12.dp))
}
