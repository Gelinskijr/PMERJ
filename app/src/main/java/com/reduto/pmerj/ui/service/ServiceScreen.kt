package com.reduto.pmerj.ui.service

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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ServiceBlue = Color(0xFF007BFF)
private val ServicePanel = Color(0xFF101F35)
private val ServiceSilver = Color(0xFFC0CCD9)
private val ServiceGreen = Color(0xFF4ADE80)
private val ServiceRed = Color(0xFFF87171)

@Composable
fun ServiceScreen(
    policial: Policial,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clock = remember(policial.id) { ServiceClock() }

    var allowed by remember(policial.id) {
        mutableStateOf<Set<String>>(emptySet())
    }

    var servico by remember(policial.id) {
        mutableStateOf<ServicoAtivo?>(null)
    }

    var estatisticas by remember(policial.id) {
        mutableStateOf<EstatisticasServico?>(null)
    }

    var config by remember(policial.id) {
        mutableStateOf<ConfiguracoesServico?>(null)
    }

    var segundos by remember { mutableStateOf(0L) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var synced by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }

    suspend fun atualizar() {
        synced = false
        error = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            allowed = emptySet()
            error = "Sessão expirada."
            return
        }

        val permissions =
            PermissionService.minhasPermissoes(token)

        if (!permissions.success) {
            allowed = emptySet()
            error = permissions.message
            return
        }

        allowed = permissions.data.orEmpty()
            .filter { it.permitido == true }
            .map { it.codigo }
            .toSet()

        val ativoResult =
            ServiceService.consultarServicoAtivo(token)

        val ativo = ativoResult.data

        if (!ativoResult.success || ativo == null) {
            error = ativoResult.message
            return
        }

        servico = ativo

        clock.sincronizar(
            ativo,
            config?.limiteJornadaMinutos
        )

        segundos = clock.segundosAtuais()

        val configResult =
            ServiceService.consultarConfiguracoes(token)

        config = if (configResult.success) {
            configResult.data
        } else {
            null
        }

        clock.atualizarLimite(
            config?.limiteJornadaMinutos
        )

        segundos = clock.segundosAtuais()

        val statsResult =
            ServiceService.consultarEstatisticas(token)

        estatisticas = if (statsResult.success) {
            statsResult.data
        } else {
            null
        }

        if (!configResult.success) {
            error = configResult.message
        } else if (!statsResult.success) {
            error = statsResult.message
        }

        synced = true
    }

    LaunchedEffect(policial.id, reload, busy) {
        if (!busy) {
            atualizar()
            loading = false

            while (true) {
                delay(15000L)
                atualizar()
            }
        }
    }

    LaunchedEffect(clock) {
        while (true) {
            segundos = clock.segundosAtuais()
            delay(1000L)
        }
    }

    val emServico = servico?.emServico == true

    val podeRegistrar =
        "servico.registrar" in allowed

    val podeGerenciar =
        "servico.gerenciar" in allowed

    val limiteAtingido =
        emServico && config?.let {
            segundos >= it.limiteJornadaMinutos.toLong() * 60L
        } == true

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "CENTRAL DE SERVIÇO",
            color = ServiceBlue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Serviço policial",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Controle de atividade operacional.",
            color = ServiceSilver,
            fontSize = 14.sp
        )

        if (loading) {
            CircularProgressIndicator(
                color = ServiceBlue
            )
        } else {

            error?.let {
                Text(
                    text = it,
                    color = ServiceRed,
                    fontSize = 13.sp
                )
            }

            actionError?.let {
                Text(
                    text = it,
                    color = ServiceRed,
                    fontSize = 13.sp
                )
            }

            ServicePanelCard {

                Row(
                    verticalAlignment =
                        Alignment.CenterVertically,
                    horizontalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = ServiceBlue,
                        modifier = Modifier.size(36.dp)
                    )

                    Column {
                        Text(
                            text = "${policial.patente} ${policial.nome}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )

                        Text(
                            text = policial.divisao,
                            color = ServiceSilver,
                            fontSize = 12.sp
                        )

                        Text(
                            text = policial.matricula,
                            color = ServiceSilver,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            ServicePanelCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = when {
                            !synced -> "SINCRONIZANDO / NÃO CONFIRMADO"
                            limiteAtingido -> "LIMITE ATINGIDO"
                            emServico -> "● PATRULHANDO"
                            else -> "● FORA DE PATRULHAMENTO"
                        },
                        color = when {
                            !synced -> ServiceSilver
                            limiteAtingido -> Color(0xFFFBBF24)
                            emServico -> ServiceGreen
                            else -> ServiceSilver
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )

                    Text(
                        text = if (servico != null) {
                            ServiceTimeFormatter.cronometro(segundos)
                        } else "--:--:--",
                        color = Color.White,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (emServico) {
                        Text(
                            servico?.protocolo.orEmpty(),
                            color = ServiceBlue
                        )

                        config?.let { cfg ->
                            val limite = cfg.limiteJornadaMinutos * 60L
                            val progresso = if (limite > 0) {
                                (segundos.toDouble() / limite)
                                    .coerceIn(0.0, 1.0).toFloat()
                            } else 0f

                            LinearProgressIndicator(
                                progress = { progresso },
                                modifier = Modifier.fillMaxWidth(),
                                color = ServiceBlue,
                                trackColor = Color(0xFF263C55)
                            )

                            Text(
                                "Limite: " + ServiceTimeFormatter.duracao(limite),
                                color = ServiceSilver,
                                fontSize = 12.sp
                            )
                        }

                        if (limiteAtingido) {
                            Text(
                                "Aguardando encerramento pelo servidor.",
                                color = Color(0xFFFBBF24),
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        Text(
                            if (synced) "Nenhuma jornada em andamento"
                            else "Situação ainda não confirmada",
                            color = ServiceSilver,
                            fontSize = 13.sp
                        )
                    }

                    Button(
                        onClick = { confirm = true },
                        enabled = !busy && synced &&
                            (emServico || podeRegistrar),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (emServico)
                                Color(0xFFB52F40) else ServiceBlue
                        )
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                if (emServico) "Encerrar serviço"
                                else "Entrar em serviço"
                            )
                        }
                    }

                    if (!podeRegistrar && !emServico && synced) {
                        Text(
                            "Você não possui permissão para iniciar serviço.",
                            color = ServiceSilver,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    actionError = null
                    reload++
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Refresh, null)
                Spacer(Modifier.width(8.dp))
                Text("Atualizar dados")
            }

            Text(
                "Minha produtividade",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )

            estatisticas?.let { stats ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ServiceStatCard(
                        "Hoje",
                        ServiceTimeFormatter.duracao(stats.segundosHoje),
                        Modifier.weight(1f)
                    )
                    ServiceStatCard(
                        "Esta semana",
                        ServiceTimeFormatter.duracao(stats.segundosSemana),
                        Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ServiceStatCard(
                        "Este mês",
                        ServiceTimeFormatter.duracao(stats.segundosMes),
                        Modifier.weight(1f)
                    )
                    ServiceStatCard(
                        "Jornadas",
                        stats.totalJornadas.toString(),
                        Modifier.weight(1f)
                    )
                }

                ServiceStatCard(
                    "Tempo total de serviço",
                    ServiceTimeFormatter.duracao(stats.segundosTotal),
                    Modifier.fillMaxWidth()
                )

                config?.let { cfg ->
                    ServiceGoalCard(
                        MetaSemanalServico(
                            ativa = cfg.metaAtiva,
                            metaSegundos = cfg.metaSemanalMinutos * 60L,
                            realizadosSegundos = stats.segundosSemana
                        )
                    )
                }
            } ?: Text(
                "Estatísticas indisponíveis.",
                color = ServiceSilver,
                fontSize = 13.sp
            )

            Text(
                "Área operacional",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            ServiceOption(
                "Histórico de serviço",
                "Consulte suas jornadas registradas",
                Icons.Default.List
            ) { onNavigate("servico_historico") }

            if (podeRegistrar || podeGerenciar) {
                ServiceOption(
                    "Efetivo em serviço",
                    "Policiais em atividade",
                    Icons.Default.Person
                ) { onNavigate("servico_efetivo") }

                ServiceOption(
                    "Ranking operacional",
                    "Classificação por tempo de serviço",
                    Icons.Default.Star
                ) { onNavigate("servico_ranking") }
            }

            if (podeGerenciar) {
                ServiceOption(
                    "Gerenciamento administrativo",
                    "Gerenciar jornadas do efetivo",
                    Icons.Default.Build
                ) { onNavigate("servico_admin") }
            }

            if (config?.podeConfigurar == true) {
                ServiceOption(
                    "Configurações de serviço",
                    "Metas e limites operacionais",
                    Icons.Default.Settings
                ) { onNavigate("servico_config") }
            }

            Text(
                "As estatísticas contabilizam jornadas encerradas e válidas.",
                color = ServiceSilver,
                fontSize = 12.sp
            )
        }
    }

    if (confirm) {
        val encerrando = remember { emServico }
        val jornadaEsperada = remember { servico?.id }

        AlertDialog(
            onDismissRequest = { confirm = false },
            title = {
                Text(
                    if (encerrando) "Encerrar serviço?"
                    else "Entrar em serviço?"
                )
            },
            text = {
                Text(
                    if (encerrando)
                        "Sua jornada atual será finalizada."
                    else
                        "Uma nova jornada operacional será registrada."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !busy && synced &&
                        emServico == encerrando &&
                        servico?.id == jornadaEsperada &&
                        (encerrando || podeRegistrar),
                    onClick = {
                        confirm = false
                        busy = true
                        synced = false
                        actionError = null

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    actionError = "Sessão expirada."
                                } else {
                                    val result = if (encerrando) {
                                        if (jornadaEsperada.isNullOrBlank()) {
                                            ServiceResult<String>(
                                                false,
                                                "Jornada invalida. Atualize os dados."
                                            )
                                        } else {
                                            ServiceService.encerrarServico(
                                                token,
                                                jornadaEsperada
                                            )
                                        }
                                    } else {
                                        ServiceService.iniciarServico(token)
                                    }

                                    if (!result.success) {
                                        actionError = result.message
                                    }
                                }
                            } finally {
                                synced = false
                                busy = false
                                reload++
                            }
                        }
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ServicePanelCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = ServicePanel
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun ServiceStatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = ServicePanel
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, color = ServiceSilver, fontSize = 12.sp)
            Text(
                value,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ServiceGoalCard(meta: MetaSemanalServico) {
    ServicePanelCard {
        Text(
            "Meta semanal",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )

        if (!meta.ativa) {
            Text(
                "Meta semanal desativada pelo comando.",
                color = ServiceSilver,
                fontSize = 13.sp
            )
        } else {
            val accent = if (meta.atingida)
                ServiceGreen else ServiceBlue

            Text(
                "${meta.percentual}%",
                color = accent,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            LinearProgressIndicator(
                progress = { meta.progresso },
                modifier = Modifier.fillMaxWidth(),
                color = accent,
                trackColor = Color(0xFF263C55)
            )

            Text(
                ServiceTimeFormatter.duracao(meta.realizadosSegundos) +
                    " de " +
                    ServiceTimeFormatter.duracao(meta.metaSegundos),
                color = ServiceSilver,
                fontSize = 13.sp
            )

            Text(
                if (meta.atingida) "Meta semanal concluída!"
                else "Restam " +
                    ServiceTimeFormatter.duracao(meta.restantesSegundos),
                color = if (meta.atingida) ServiceGreen else ServiceSilver,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ServiceOption(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = ServicePanel
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = ServiceBlue,
                modifier = Modifier.size(30.dp)
            )

            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    description,
                    color = ServiceSilver,
                    fontSize = 12.sp
                )
            }

            Icon(
                Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = ServiceSilver
            )
        }
    }
}
