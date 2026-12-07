package com.reduto.pmerj.ui.civil

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.DenunciaService
import com.reduto.pmerj.data.NovaDenuncia
import com.reduto.pmerj.data.SessionManager
import kotlinx.coroutines.launch

private val FormBlue = Color(0xFF007BFF)
private val FormPanel = Color(0xFF101F35)
private val FormSilver = Color(0xFFC0CCD9)

@Composable
fun CivilDenunciaScreen(
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nome by rememberSaveable { mutableStateOf("") }
    var rg by rememberSaveable { mutableStateOf("") }
    var policial by rememberSaveable { mutableStateOf("") }
    var motivo by rememberSaveable { mutableStateOf("") }
    var descricao by rememberSaveable { mutableStateOf("") }
    var evidencias by rememberSaveable { mutableStateOf("") }

    var expanded by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var mensagem by rememberSaveable { mutableStateOf("") }
    var protocolo by rememberSaveable { mutableStateOf("") }

    val categorias = listOf(
        "Abuso de autoridade",
        "Conduta inadequada",
        "Uso excessivo de força",
        "Prisão indevida",
        "Corrupção",
        "Descumprimento de normas",
        "Outros"
    )

    val valido =
        nome.trim().length in 3..100 &&
        rg.trim().length in 1..30 &&
        policial.trim().length in 3..150 &&
        motivo in categorias &&
        descricao.trim().length in 20..5000 &&
        evidencias.length <= 3000

    if (protocolo.isNotEmpty()) {

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = FormPanel
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    "DENÚNCIA PROTOCOLADA",
                    color = Color(0xFF42D392),
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(20.dp))

                Text(
                    protocolo,
                    color = FormBlue,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "Sua denúncia foi encaminhada à Corregedoria.",
                    color = FormSilver
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "Situação: Pendente",
                    color = Color(0xFFE9C46A)
                )

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = onFinish,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FormBlue
                    )
                ) {
                    Text("Acompanhar minhas denúncias")
                }
            }
        }

    } else {

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = FormPanel
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(16.dp)) {

                    Text(
                        "CORREGEDORIA DIGITAL",
                        color = FormBlue,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Registre irregularidades cometidas por policiais durante atividades de roleplay.",
                        color = FormSilver,
                        fontSize = 13.sp
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Utilize somente informações do seu personagem no RP. Não informe documentos pessoais reais.",
                        color = FormSilver,
                        fontSize = 12.sp
                    )
                }
            }

            DenunciaField(
                "Nome do cidadão no RP",
                nome,
                100,
                !loading
            ) { nome = it }

            DenunciaField(
                "RG no servidor",
                rg,
                30,
                !loading
            ) { rg = it }

            DenunciaField(
                "Policial denunciado",
                policial,
                150,
                !loading
            ) { policial = it }

            Text(
                "Natureza da denúncia",
                color = FormSilver,
                fontSize = 13.sp
            )

            Box {

                OutlinedButton(
                    onClick = { expanded = true },
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        motivo.ifEmpty {
                            "Selecionar categoria"
                        },
                        color = FormSilver
                    )
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = {
                        expanded = false
                    }
                ) {
                    categorias.forEach { categoria ->

                        DropdownMenuItem(
                            text = { Text(categoria) },
                            onClick = {
                                motivo = categoria
                                expanded = false
                            }
                        )
                    }
                }
            }

            DenunciaField(
                "Descrição da ocorrência",
                descricao,
                5000,
                !loading,
                5
            ) { descricao = it }

            Text(
                "${descricao.length}/5000 caracteres",
                color = FormSilver,
                fontSize = 11.sp
            )

            DenunciaField(
                "Evidências ou links (opcional)",
                evidencias,
                3000,
                !loading,
                3
            ) { evidencias = it }

            Text(
                "O envio de informações falsas poderá resultar em medidas administrativas dentro do servidor.",
                color = Color(0xFFE9C46A),
                fontSize = 12.sp
            )

            if (mensagem.isNotEmpty()) {
                Text(
                    mensagem,
                    color = Color(0xFFFF8585),
                    fontSize = 13.sp
                )
            }

            Button(
                onClick = {

                    val token =
                        SessionManager.getCivilAccessToken(context)

                    if (token.isNullOrBlank()) {
                        mensagem = "Sessão indisponível. Entre novamente no Portal Civil."
                    } else {

                        loading = true
                        mensagem = ""

                        scope.launch {

                            try {

                                val resultado =
                                    DenunciaService.registrarDenuncia(
                                        token,
                                        NovaDenuncia(
                                            nomeCidadao = nome,
                                            rgCidadao = rg,
                                            policialDenunciado = policial,
                                            motivo = motivo,
                                            descricao = descricao,
                                            evidencias = evidencias
                                        )
                                    )

                                val denuncia = resultado.data

                                if (
                                    resultado.success &&
                                    denuncia != null
                                ) {
                                    protocolo = denuncia.protocolo
                                } else {
                                    mensagem = resultado.message
                                }

                            } finally {
                                loading = false
                            }
                        }
                    }
                },
                enabled = valido && !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FormBlue
                )
            ) {

                if (loading) {

                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )

                } else {

                    Text(
                        "PROTOCOLAR DENÚNCIA",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DenunciaField(
    label: String,
    value: String,
    maxLength: Int,
    enabled: Boolean,
    minLines: Int = 1,
    onChange: (String) -> Unit
) {

    OutlinedTextField(
        value = value,
        onValueChange = {
            if (it.length <= maxLength) {
                onChange(it)
            }
        },
        label = { Text(label) },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        singleLine = minLines == 1,
        minLines = minLines,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = FormBlue,
            unfocusedBorderColor = FormSilver.copy(alpha = 0.4f),
            focusedLabelColor = FormBlue,
            unfocusedLabelColor = FormSilver,
            cursorColor = FormBlue
        )
    )
}
