package com.reduto.pmerj.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch

private val CadBlue = Color(0xFF007BFF)
private val CadPanel = Color(0xFF101F35)
private val CadSilver = Color(0xFFC0CCD9)
private val CadRed = Color(0xFFFF7777)
private val CadGreen = Color(0xFF42D392)

@Composable
fun CadastroPolicialScreen(
    onBack: () -> Unit,
    onSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nome by remember { mutableStateOf("") }
    var rg by remember { mutableStateOf("") }
    var matricula by remember { mutableStateOf("") }
    var patente by remember { mutableStateOf("") }
    var divisao by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var senha by remember { mutableStateOf("") }
    var confirmarSenha by remember { mutableStateOf("") }

    var patentes by remember {
        mutableStateOf<List<Patente>>(emptyList())
    }

    var loading by remember { mutableStateOf(true) }
    var autorizado by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var confirmar by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    var cadastrado by remember {
        mutableStateOf<CadastroPolicialResult?>(null)
    }

    BackHandler {
        if (!busy) {
            if (cadastrado != null) onSuccess()
            else onBack()
        }
    }

    LaunchedEffect(reload) {

        loading = true
        autorizado = false
        erro = ""
        patentes = emptyList()
        patente = ""

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessao expirada."
        } else {

            val permissoes =
                PermissionService.minhasPermissoes(token)

            if (!permissoes.success) {
                erro = permissoes.message
            } else if (
                permissoes.data.orEmpty().none {
                    it.codigo == "efetivo.cadastrar" &&
                    it.permitido == true
                }
            ) {
                erro = "Cadastro nao autorizado."
            } else {

                val resultado =
                    PermissionService.listarPatentes(token)

                if (resultado.success) {
                    patentes = resultado.data.orEmpty()
                        .filter { it.ativo }

                    autorizado = true
                } else {
                    erro = resultado.message
                }
            }
        }

        loading = false
    }

    TextButton(
        onClick = {
            if (cadastrado != null) onSuccess()
            else onBack()
        },
        enabled = !busy
    ) {
        Icon(Icons.Default.ArrowBack, null)
        Spacer(Modifier.width(8.dp))
        Text("Voltar ao efetivo")
    }

    Text(
        "NOVO POLICIAL",
        color = CadSilver,
        fontSize = 11.sp,
        letterSpacing = 2.sp
    )

    Spacer(Modifier.height(10.dp))

    Text(
        "Cadastro funcional",
        color = Color.White,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(16.dp))

    if (loading) {
        CircularProgressIndicator(color = CadBlue)
        return
    }

    if (!autorizado) {
        Text(erro, color = CadRed)

        TextButton(onClick = { reload++ }) {
            Text("Tentar novamente")
        }

        return
    }

    val sucesso = cadastrado

    if (sucesso != null) {

        Card(
            colors = CardDefaults.cardColors(
                containerColor = CadPanel
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp)) {

                Icon(
                    Icons.Default.CheckCircle,
                    null,
                    tint = CadGreen,
                    modifier = Modifier.size(48.dp)
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "Policial cadastrado!",
                    color = CadGreen,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                Text(sucesso.nome, color = Color.White)
                Text(sucesso.patente, color = CadSilver)
                Text(sucesso.matricula, color = CadSilver)
                Text(sucesso.divisao, color = CadSilver)

                Spacer(Modifier.height(12.dp))

                Text(
                    "A conta pode exigir confirmacao de email antes do primeiro acesso.",
                    color = CadSilver,
                    fontSize = 12.sp
                )

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = onSuccess,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Concluir")
                }
            }
        }

        return
    }

    Text(
        "IDENTIFICACAO FUNCIONAL",
        color = CadBlue,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(12.dp))

    CadCampo("Nome completo", nome, !busy) {
        nome = it.take(100)
    }

    CadCampo("Registro Geral (RG)", rg, !busy) {
        rg = it.take(30)
    }

    CadCampo("Matricula funcional", matricula, !busy) {
        matricula = it.take(40)
    }

    Box(Modifier.fillMaxWidth()) {

        OutlinedButton(
            onClick = { expanded = true },
            enabled = !busy && patentes.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                patente.ifBlank { "Selecionar patente" },
                modifier = Modifier.weight(1f)
            )

            Icon(Icons.Default.ArrowDropDown, null)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            patentes.forEach { item ->

                DropdownMenuItem(
                    text = { Text(item.nome) },
                    onClick = {
                        patente = item.nome
                        expanded = false
                    }
                )
            }
        }
    }

    Spacer(Modifier.height(10.dp))

    CadCampo("Divisao policial", divisao, !busy) {
        divisao = it.take(100)
    }

    Spacer(Modifier.height(12.dp))

    HorizontalDivider(color = Color(0xFF20334D))

    Spacer(Modifier.height(20.dp))

    Text(
        "CREDENCIAIS DE ACESSO",
        color = CadBlue,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(12.dp))

    OutlinedTextField(
        value = email,
        onValueChange = { email = it.take(254) },
        label = { Text("Email de acesso") },
        singleLine = true,
        enabled = !busy,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email
        ),
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(Modifier.height(10.dp))

    OutlinedTextField(
        value = senha,
        onValueChange = { senha = it.take(72) },
        label = { Text("Senha inicial") },
        singleLine = true,
        enabled = !busy,
        visualTransformation =
            PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password
        ),
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(Modifier.height(10.dp))

    OutlinedTextField(
        value = confirmarSenha,
        onValueChange = {
            confirmarSenha = it.take(72)
        },
        label = { Text("Confirmar senha") },
        singleLine = true,
        enabled = !busy,
        visualTransformation =
            PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password
        ),
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(Modifier.height(8.dp))

    Text(
        "A senha deve possuir no minimo 12 caracteres.",
        color = CadSilver,
        fontSize = 12.sp
    )

    if (erro.isNotBlank()) {

        Spacer(Modifier.height(12.dp))

        Text(erro, color = CadRed)
    }

    Spacer(Modifier.height(24.dp))

    Button(
        enabled = !busy && autorizado,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = CadBlue
        ),
        onClick = {

            erro = when {
                nome.trim().length < 3 ->
                    "Informe um nome valido."

                rg.isBlank() ->
                    "Informe o RG."

                matricula.isBlank() ->
                    "Informe a matricula."

                patente.isBlank() ->
                    "Selecione a patente."

                divisao.trim().length < 2 ->
                    "Informe a divisao."

                !android.util.Patterns.EMAIL_ADDRESS
                    .matcher(email.trim()).matches() ->
                    "Informe um email valido."

                senha.length < 12 ->
                    "A senha deve possuir 12 caracteres ou mais."

                senha.toByteArray(Charsets.UTF_8).size > 72 ->
                    "A senha ultrapassa o limite permitido."

                senha != confirmarSenha ->
                    "As senhas nao coincidem."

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
            Icon(Icons.Default.PersonAdd, null)
            Spacer(Modifier.width(8.dp))
            Text("Cadastrar policial")
        }
    }

    Spacer(Modifier.height(12.dp))

    Text(
        "Operacao sujeita a autorizacao hierarquica e auditoria.",
        color = CadSilver,
        fontSize = 11.sp
    )

    if (confirmar) {

        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Confirmar cadastro") },
            text = {
                Text(
                    "Deseja cadastrar $nome na patente de $patente, divisao $divisao?"
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmar = false }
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
                                                .cadastrarPolicial(
                                                    token,
                                                    NovoPolicial(
                                                        nome,
                                                        rg,
                                                        matricula,
                                                        patente,
                                                        divisao,
                                                        email,
                                                        senha
                                                    )
                                                )

                                        if (
                                            resultado.success &&
                                            resultado.data != null
                                        ) {

                                            cadastrado = resultado.data
                                            senha = ""
                                            confirmarSenha = ""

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
private fun CadCampo(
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

    Spacer(Modifier.height(10.dp))
}
