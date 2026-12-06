package com.reduto.pmerj.ui.civil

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
import com.reduto.pmerj.data.Denuncia
import com.reduto.pmerj.data.DenunciaService
import com.reduto.pmerj.data.ChatService
import com.reduto.pmerj.data.SessionManager
import com.reduto.pmerj.ui.chat.DenunciaChatScreen
import androidx.activity.compose.BackHandler

private val ListBlue = Color(0xFF007BFF)
private val ListPanel = Color(0xFF101F35)
private val ListSilver = Color(0xFFC0CCD9)

@Composable
fun CivilMinhasDenunciasScreen(
    initialDenunciaId: String? = null,
    initialChat: Boolean = false
) {

    val context = LocalContext.current

    var destinoInicial by remember(initialDenunciaId) {
        mutableStateOf(initialDenunciaId)
    }

    var abrirChatInicial by remember(initialDenunciaId, initialChat) {
        mutableStateOf(initialChat)
    }

    var chatAberto by remember(initialDenunciaId, initialChat) {
        mutableStateOf(false)
    }

    var denuncias by remember {
        mutableStateOf<List<Denuncia>>(emptyList())
    }

    var selecionada by remember {
        mutableStateOf<Denuncia?>(null)
    }

    var loading by remember { mutableStateOf(true) }
    var mensagem by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }
    var pagina by remember { mutableStateOf(0) }

    LaunchedEffect(reload, pagina, initialDenunciaId, initialChat) {

        loading = true
        mensagem = ""
        denuncias = emptyList()

        val token = SessionManager.getCivilAccessToken(context)

        if (token.isNullOrBlank()) {

            mensagem = "Sessão indisponível. Entre novamente."

        } else {

            val destino = destinoInicial

            if (destino != null) {

                selecionada = null

                val uuid = runCatching {
                    java.util.UUID.fromString(destino)
                }.getOrNull()

                if (uuid == null) {

                    mensagem = "Identificador de procedimento inválido."

                } else {

                    val consulta =
                        DenunciaService.consultarDenuncia(
                            token,
                            uuid.toString()
                        )

                    val procedimento = consulta.data

                    if (!consulta.success || procedimento == null) {

                        mensagem = "Procedimento indisponível ou acesso não autorizado."

                    } else {

                        selecionada = procedimento
                        destinoInicial = null

                        if (abrirChatInicial) {

                            abrirChatInicial = false

                            val acesso = ChatService.podeAcessar(
                                token,
                                procedimento.id
                            )

                            if (acesso.success && acesso.data == true) {
                                chatAberto = true
                            } else {
                                mensagem = "Conversa indisponível ou acesso não autorizado."
                            }
                        }
                    }
                }

                loading = false
                return@LaunchedEffect
            }

            val resultado = DenunciaService.listarDenuncias(
                token = token,
                limite = 50,
                offset = pagina * 50
            )

            if (resultado.success) {

                denuncias = resultado.data ?: emptyList()

            } else {

                mensagem = resultado.message
            }
        }

        loading = false
    }



    val detalhe = selecionada

    BackHandler(enabled = chatAberto) {
        chatAberto = false
    }

    if (chatAberto && detalhe != null) {
        DenunciaChatScreen(
            denuncia = detalhe,
            civil = true,
            onBack = { chatAberto = false }
        )
        return
    }

    if (detalhe != null) {

        TextButton(
            onClick = {
                selecionada = null
                reload++
            }
        ) {
            Text("Voltar aos protocolos", color = ListBlue)
        }

        if (mensagem.isNotEmpty()) {
            Text(
                mensagem,
                color = Color(0xFFFF8585),
                fontSize = 13.sp
            )
            Spacer(Modifier.height(12.dp))
        }

        CivilDenunciaDetalhes(detalhe)

        if (detalhe.situacao in listOf(
            "em_atendimento",
            "concluida",
            "arquivada"
        )) {
            Spacer(Modifier.height(12.dp))

            Button(
                onClick = { chatAberto = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ListBlue,
                    contentColor = Color.White
                )
            ) {
                Text(
                    if (detalhe.situacao == "em_atendimento")
                        "Abrir conversa"
                    else
                        "Consultar histórico da conversa"
                )
            }
        }

    } else {

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                "Acompanhe os procedimentos registrados por você na Corregedoria.",
                color = ListSilver,
                fontSize = 13.sp
            )

            OutlinedButton(
                onClick = { reload++ },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Atualizar protocolos", color = ListBlue)
            }

            if (loading) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ListBlue)
                }

            } else if (mensagem.isNotEmpty()) {

                Text(
                    mensagem,
                    color = Color(0xFFFF8585)
                )

            } else if (denuncias.isEmpty()) {

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = ListPanel
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            "Nenhum protocolo nesta página",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "As denúncias registradas aparecerão aqui.",
                            color = ListSilver,
                            fontSize = 13.sp
                        )
                    }
                }

            } else {

                Text(
                    "${denuncias.size} protocolo(s) nesta página",
                    color = ListSilver,
                    fontSize = 12.sp
                )

                denuncias.forEach { denuncia ->

                    CivilProtocoloCard(
                        denuncia = denuncia,
                        onClick = {
                            selecionada = denuncia
                        }
                    )
                }
            }

            if (!loading && mensagem.isEmpty()) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    TextButton(
                        onClick = { pagina-- },
                        enabled = pagina > 0
                    ) {
                        Text("Anterior")
                    }

                    Text(
                        "Página ${pagina + 1}",
                        color = ListSilver
                    )

                    TextButton(
                        onClick = { pagina++ },
                        enabled = denuncias.size == 50
                    ) {
                        Text("Próxima")
                    }
                }
            }
        }
    }
}

@Composable
private fun CivilProtocoloCard(
    denuncia: Denuncia,
    onClick: () -> Unit
) {

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = ListPanel
        )
    ) {

        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                denuncia.protocolo,
                color = ListBlue,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                denuncia.motivo,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Policial: ${denuncia.policialDenunciado}",
                color = ListSilver,
                fontSize = 13.sp
            )

            Text(
                denuncia.situacaoFormatada.uppercase(),
                color = situacaoCor(denuncia.situacao),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            HorizontalDivider(
                color = ListSilver.copy(alpha = 0.15f)
            )

            Text(
                "Visualizar procedimento",
                color = ListBlue,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun CivilDenunciaDetalhes(
    denuncia: Denuncia
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = ListPanel
        )
    ) {

        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            Text(
                denuncia.protocolo,
                color = ListBlue,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                denuncia.situacaoFormatada.uppercase(),
                color = situacaoCor(denuncia.situacao),
                fontWeight = FontWeight.Bold
            )

            HorizontalDivider(
                color = ListSilver.copy(alpha = 0.15f)
            )

            CivilDetalheCampo(
                "Denunciante",
                denuncia.nomeCidadao
            )

            CivilDetalheCampo(
                "RG no servidor",
                denuncia.rgCidadao
            )

            CivilDetalheCampo(
                "Policial denunciado",
                denuncia.policialDenunciado
            )

            CivilDetalheCampo(
                "Natureza da denúncia",
                denuncia.motivo
            )

            CivilDetalheCampo(
                "Descrição",
                denuncia.descricao
            )

            CivilDetalheCampo(
                "Evidências",
                denuncia.evidencias ?: "Não informadas"
            )

            CivilDetalheCampo(
                "Data de registro",
                denuncia.criadoEm
            )

            CivilDetalheCampo(
                "Última atualização",
                denuncia.atualizadoEm
            )

            HorizontalDivider(
                color = ListSilver.copy(alpha = 0.15f)
            )

            Text(
                "PARECER DA CORREGEDORIA",
                color = ListBlue,
                fontWeight = FontWeight.Bold
            )

            Text(
                denuncia.parecerFinal
                    ?: "Aguardando conclusão do procedimento.",
                color = ListSilver
            )
        }
    }
}

@Composable
private fun CivilDetalheCampo(
    titulo: String,
    valor: String
) {

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {

        Text(
            titulo,
            color = ListSilver,
            fontSize = 11.sp
        )

        Text(
            valor,
            color = Color.White,
            fontSize = 14.sp
        )
    }
}

private fun situacaoCor(situacao: String): Color {

    return when (situacao) {
        "pendente" -> Color(0xFFE9C46A)
        "em_analise" -> Color(0xFF007BFF)
        "em_atendimento" -> Color(0xFFB69CFF)
        "concluida" -> Color(0xFF42D392)
        "arquivada" -> Color(0xFFC0CCD9)
        else -> Color.Gray
    }
}
