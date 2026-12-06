package com.reduto.pmerj.ui.service

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch

@Composable
fun ServiceConfigScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val blue = Color(0xFF007BFF)
    val silver = Color(0xFFC0CCD9)
    val green = Color(0xFF4ADE80)
    val red = Color(0xFFF87171)

    var config by remember {
        mutableStateOf<ConfiguracoesServico?>(null)
    }

    var metaHoras by remember { mutableStateOf("") }
    var metaMinutos by remember { mutableStateOf("") }
    var limiteHoras by remember { mutableStateOf("") }
    var limiteMinutos by remember { mutableStateOf("") }
    var metaAtiva by remember { mutableStateOf(true) }

    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    fun preencher(cfg: ConfiguracoesServico) {
        metaHoras = (cfg.metaSemanalMinutos / 60).toString()
        metaMinutos = (cfg.metaSemanalMinutos % 60).toString()
        limiteHoras = (cfg.limiteJornadaMinutos / 60).toString()
        limiteMinutos = (cfg.limiteJornadaMinutos % 60).toString()
        metaAtiva = cfg.metaAtiva
    }

    LaunchedEffect(reload) {
        loading = true
        error = null
        config = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            error = "Sessão expirada."
        } else {
            val result =
                ServiceService.consultarConfiguracoes(token)

            val cfg = result.data

            if (result.success && cfg != null) {
                config = cfg
                preencher(cfg)
            } else {
                error = result.message
            }
        }

        loading = false
    }

    val mh = metaHoras.toIntOrNull()
    val mm = metaMinutos.toIntOrNull()
    val lh = limiteHoras.toIntOrNull()
    val lm = limiteMinutos.toIntOrNull()

    val metaTotal = if (mh != null && mm != null) {
        mh * 60 + mm
    } else -1

    val limiteTotal = if (lh != null && lm != null) {
        lh * 60 + lm
    } else -1

    val valido =
        mh != null && mh in 0..168 &&
        mm != null && mm in 0..59 &&
        lh != null && lh in 0..24 &&
        lm != null && lm in 0..59 &&
        metaTotal in 0..10080 &&
        limiteTotal in 30..1440 &&
        (!metaAtiva || metaTotal > 0)

    val alterado = config?.let {
        it.metaSemanalMinutos != metaTotal ||
        it.limiteJornadaMinutos != limiteTotal ||
        it.metaAtiva != metaAtiva
    } == true

    val podeEditar =
        config?.podeConfigurar == true && !busy && !loading

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "CONFIGURAÇÃO INSTITUCIONAL",
            color = blue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Configurações de serviço",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Gerencie as regras operacionais da PMERJ.",
            color = silver,
            fontSize = 14.sp
        )

        OutlinedButton(
            onClick = onBack,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }

        error?.let {
            Text(it, color = red, fontSize = 13.sp)
        }

        feedback?.let {
            Text(it, color = green, fontSize = 13.sp)
        }

        if (loading) {
            CircularProgressIndicator(color = blue)
        } else if (config == null) {
            OutlinedButton(
                onClick = { reload++ },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Tentar novamente")
            }
        } else {
            if (config?.podeConfigurar != true) {
                Text(
                    "Você possui acesso somente para consulta.",
                    color = silver,
                    fontSize = 13.sp
                )
            }

            ConfigServiceCard {
                Text(
                    "Meta semanal",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Defina o tempo semanal esperado de cada policial.",
                    color = silver,
                    fontSize = 13.sp
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (metaAtiva) "Meta ativada"
                        else "Meta desativada",
                        color = if (metaAtiva) green else silver,
                        modifier = Modifier.weight(1f)
                    )

                    Switch(
                        checked = metaAtiva,
                        onCheckedChange = { metaAtiva = it },
                        enabled = podeEditar
                    )
                }

                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(10.dp)
                ) {
                    ConfigNumberField(
                        value = metaHoras,
                        onChange = { metaHoras = it },
                        label = "Horas",
                        enabled = podeEditar,
                        modifier = Modifier.weight(1f)
                    )

                    ConfigNumberField(
                        value = metaMinutos,
                        onChange = { metaMinutos = it },
                        label = "Minutos",
                        enabled = podeEditar,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    "Máximo: 168 horas semanais.",
                    color = silver,
                    fontSize = 12.sp
                )
            }

            ConfigServiceCard {
                Text(
                    "Limite de patrulhamento",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Tempo máximo permitido por jornada.",
                    color = silver,
                    fontSize = 13.sp
                )

                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(10.dp)
                ) {
                    ConfigNumberField(
                        value = limiteHoras,
                        onChange = { limiteHoras = it },
                        label = "Horas",
                        enabled = podeEditar,
                        modifier = Modifier.weight(1f)
                    )

                    ConfigNumberField(
                        value = limiteMinutos,
                        onChange = { limiteMinutos = it },
                        label = "Minutos",
                        enabled = podeEditar,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    "Permitido: de 30 minutos a 24 horas.",
                    color = silver,
                    fontSize = 12.sp
                )

                Text(
                    "O servidor encerra automaticamente jornadas que atingirem o limite.",
                    color = Color(0xFFFBBF24),
                    fontSize = 12.sp
                )
            }

            ConfigServiceCard {
                Text(
                    "Resumo das configurações",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Meta semanal: " +
                        if (!metaAtiva) "Desativada"
                        else if (metaTotal > 0)
                            ServiceTimeFormatter.duracao(
                                metaTotal * 60L
                            )
                        else "Inválida",
                    color = silver
                )

                Text(
                    "Limite por jornada: " +
                        if (limiteTotal > 0)
                            ServiceTimeFormatter.duracao(
                                limiteTotal * 60L
                            )
                        else "Inválido",
                    color = silver
                )
            }

            if (!valido) {
                Text(
                    "Verifique os valores informados.",
                    color = red,
                    fontSize = 13.sp
                )
            }

            if (config?.podeConfigurar == true) {
                Button(
                    onClick = { confirm = true },
                    enabled = podeEditar && valido && alterado,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = blue
                    )
                ) {
                    Text("Salvar configurações")
                }

                OutlinedButton(
                    onClick = {
                        config?.let { preencher(it) }
                        error = null
                        feedback = null
                    },
                    enabled = podeEditar && alterado,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Descartar alterações")
                }
            }

            Text(
                "As configurações são globais e aplicadas ao efetivo da PMERJ.",
                color = silver,
                fontSize = 12.sp
            )
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = {
                if (!busy) confirm = false
            },
            title = {
                Text("Salvar configurações?")
            },
            text = {
                Text(
                    "As novas regras serão aplicadas a toda a corporação, inclusive às jornadas em andamento. A alteração será registrada na auditoria."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !busy && valido &&
                        config?.podeConfigurar == true,
                    onClick = {
                        val novaMeta = metaTotal
                        val novoLimite = limiteTotal
                        val novaSituacao = metaAtiva

                        busy = true
                        error = null
                        feedback = null

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(
                                        context
                                    )

                                if (token.isNullOrBlank()) {
                                    error = "Sessão expirada."
                                    confirm = false
                                } else {
                                    val result =
                                        ServiceService.atualizarConfiguracoes(
                                            token = token,
                                            metaSemanalMinutos = novaMeta,
                                            limiteJornadaMinutos = novoLimite,
                                            metaAtiva = novaSituacao
                                        )

                                    confirm = false

                                    if (result.success) {
                                        feedback =
                                            "Configurações salvas com sucesso."
                                        reload++
                                    } else {
                                        error = result.message
                                    }
                                }
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Confirmar")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !busy,
                    onClick = { confirm = false }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ConfigServiceCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF101F35)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun ConfigNumberField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = {
            if (it.length <= 3 && it.all { c ->
                c in '0'..'9'
            }) {
                onChange(it)
            }
        },
        modifier = modifier,
        enabled = enabled,
        singleLine = true,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number
        )
    )
}
