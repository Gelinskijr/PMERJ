package com.reduto.pmerj.ui.promotions

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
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

@Composable
fun ChangeRankScreen(
    policial: Policial,
    promocao: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val accent = if (promocao)
        Color(0xFF4ADE80)
    else
        Color(0xFFF87171)

    val acao = if (promocao)
        "Promover"
    else
        "Rebaixar"

    var efetivo by remember {
        mutableStateOf<List<PolicialResumo>>(emptyList())
    }

    var patentes by remember {
        mutableStateOf<List<Patente>>(emptyList())
    }

    var selecionado by remember {
        mutableStateOf<PolicialResumo?>(null)
    }

    var novaPatente by remember {
        mutableStateOf<Patente?>(null)
    }

    var busca by remember {
        mutableStateOf("")
    }

    var motivo by remember {
        mutableStateOf("")
    }

    var expanded by remember {
        mutableStateOf(false)
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var busy by remember {
        mutableStateOf(false)
    }

    var confirmar by remember {
        mutableStateOf(false)
    }

    var autorizado by remember {
        mutableStateOf(false)
    }

    var verificando by remember {
        mutableStateOf(false)
    }

    var erro by remember {
        mutableStateOf<String?>(null)
    }

    var sucesso by remember {
        mutableStateOf<String?>(null)
    }

    var reload by remember {
        mutableStateOf(0)
    }

    LaunchedEffect(policial.id, promocao, reload) {
        loading = true
        autorizado = false
        efetivo = emptyList()
        patentes = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val permissoes =
                PermissionService.minhasPermissoes(token)

            val codigo = if (promocao)
                "promocoes.promover"
            else
                "promocoes.rebaixar"

            if (!permissoes.success) {
                erro = permissoes.message
            } else if (
                permissoes.data.orEmpty().none {
                    it.codigo == codigo &&
                    it.permitido == true
                }
            ) {
                erro = "Você não possui autorização."
            } else {
                val lista =
                    EfetivoService.listarEfetivo(token)

                val hierarquia =
                    PermissionService.listarPatentes(token)

                if (lista.success && hierarquia.success) {
                    efetivo = lista.data.orEmpty().filter {
                        it.id != policial.id &&
                        it.situacao == "ativo"
                    }

                    patentes = hierarquia.data.orEmpty()
                        .filter { it.ativo }
                        .sortedBy { it.nivel }
                } else {
                    erro = if (!lista.success)
                        lista.message
                    else
                        hierarquia.message
                }
            }
        }

        loading = false
    }

    val nivelAtual = patentes.firstOrNull {
        it.nome == selecionado?.patente
    }?.nivel

    val destinos = patentes.filter {
        nivelAtual != null &&
        if (promocao)
            it.nivel > nivelAtual
        else
            it.nivel < nivelAtual
    }

    LaunchedEffect(selecionado?.id, novaPatente?.id) {
        autorizado = false
        verificando = false

        val alvo = selecionado
        val destino = novaPatente

        if (alvo != null && destino != null) {
            verificando = true

            val token = SessionManager.getAccessToken(context)

            if (!token.isNullOrBlank()) {
                val resultado =
                    PromotionService.podeAlterarPatente(
                        token,
                        alvo.id,
                        destino.nome
                    )

                autorizado =
                    resultado.success &&
                    resultado.data == true

                if (!autorizado) {
                    erro = if (resultado.success)
                        "Movimentação não autorizada pela hierarquia."
                    else
                        resultado.message
                }
            } else {
                erro = "Sessão expirada."
            }

            verificando = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = "$acao policial",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = accent
        )

        Text(
            text = "Movimentação hierárquica oficial",
            color = Color(0xFFC0CCD9),
            fontSize = 13.sp
        )

        if (loading) {
            CircularProgressIndicator(
                color = Color(0xFF007BFF)
            )
        }

        erro?.let {
            Text(
                text = it,
                color = Color(0xFFF87171),
                fontSize = 13.sp
            )
        }

        sucesso?.let {
            Text(
                text = it,
                color = Color(0xFF4ADE80),
                fontWeight = FontWeight.Bold
            )
        }

        if (!loading && efetivo.isEmpty()) {
            Text(
                text = "Nenhum policial disponível.",
                color = Color(0xFFC0CCD9)
            )

            OutlinedButton(
                onClick = {
                    erro = null
                    reload++
                }
            ) {
                Text("Atualizar")
            }
        }

        if (!loading && efetivo.isNotEmpty()) {

            if (selecionado == null) {

                OutlinedTextField(
                    value = busca,
                    onValueChange = { busca = it },
                    label = {
                        Text("Buscar nome ou matrícula")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !busy
                )

                val filtrados = efetivo.filter {
                    it.nome.contains(busca, true) ||
                    it.matricula.contains(busca, true)
                }

                Text(
                    text = "${filtrados.size} policiais encontrados",
                    color = Color(0xFFC0CCD9),
                    fontSize = 12.sp
                )

                filtrados.take(30).forEach { item ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !busy) {
                                selecionado = item
                                novaPatente = null
                                autorizado = false
                                erro = null
                                sucesso = null
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF101F35)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = item.nome,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "${item.patente} • ${item.matricula}",
                                color = Color(0xFFC0CCD9),
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                if (filtrados.size > 30) {
                    Text(
                        text = "Refine a busca para encontrar outros policiais.",
                        color = Color(0xFFC0CCD9),
                        fontSize = 12.sp
                    )
                }

            } else {

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF101F35)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "POLICIAL SELECIONADO",
                            color = Color(0xFF007BFF),
                            fontSize = 11.sp
                        )

                        Text(
                            text = selecionado?.nome.orEmpty(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Color.White
                        )

                        Text(
                            text = selecionado?.matricula.orEmpty(),
                            color = Color(0xFFC0CCD9)
                        )

                        Text(
                            text = "Patente atual: ${selecionado?.patente}",
                            color = Color.White
                        )

                        TextButton(
                            enabled = !busy,
                            onClick = {
                                selecionado = null
                                novaPatente = null
                                autorizado = false
                                erro = null
                            }
                        ) {
                            Text("Trocar policial")
                        }
                    }
                }

                Text(
                    text = "Nova patente",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )

                Box {
                    OutlinedButton(
                        onClick = { expanded = true },
                        enabled = !busy && destinos.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            novaPatente?.nome
                                ?: "Selecionar patente"
                        )
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = {
                            expanded = false
                        }
                    ) {
                        destinos.forEach { patente ->
                            DropdownMenuItem(
                                text = {
                                    Text(patente.nome)
                                },
                                onClick = {
                                    autorizado = false
                                    novaPatente = patente
                                    expanded = false
                                    erro = null
                                }
                            )
                        }
                    }
                }

                if (destinos.isEmpty()) {
                    Text(
                        text = "Não existem patentes de destino disponíveis.",
                        color = Color(0xFFC0CCD9)
                    )
                }

                if (verificando) {
                    Text("Verificando autorização...")
                }

                if (autorizado) {
                    Text(
                        text = "Movimentação autorizada",
                        color = Color(0xFF4ADE80),
                        fontSize = 13.sp
                    )
                }

                OutlinedTextField(
                    value = motivo,
                    onValueChange = {
                        if (it.length <= 2000) {
                            motivo = it
                        }
                    },
                    label = {
                        Text("Justificativa obrigatória")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 8,
                    enabled = !busy,
                    supportingText = {
                        Text("${motivo.length}/2000")
                    }
                )

                Button(
                    onClick = { confirmar = true },
                    enabled = autorizado &&
                        !verificando &&
                        !busy &&
                        motivo.trim().length in 10..2000,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF050D19)
                    )
                ) {
                    Text(
                        if (busy)
                            "Processando..."
                        else
                            "$acao policial"
                    )
                }
            }
        }
    }

    if (confirmar) {
        AlertDialog(
            onDismissRequest = {
                confirmar = false
            },
            title = {
                Text("Confirmar movimentação")
            },
            text = {
                Text(
                    "Policial: ${selecionado?.nome}\n\n" +
                    "${selecionado?.patente} → ${novaPatente?.nome}\n\n" +
                    "Justificativa: $motivo\n\n" +
                    "Esta ação será registrada na auditoria e notificará o policial."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        val alvo = selecionado
                        val destino = novaPatente

                        confirmar = false

                        if (alvo != null && destino != null) {
                            busy = true
                            erro = null
                            sucesso = null

                            scope.launch {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    erro = "Sessão expirada."
                                } else {
                                    val resultado =
                                        PromotionService.alterarPatente(
                                            token,
                                            MovimentacaoPatente(
                                                policialId = alvo.id,
                                                novaPatente = destino.nome,
                                                patenteEsperada = alvo.patente,
                                                motivo = motivo.trim()
                                            )
                                        )

                                    if (resultado.success) {
                                        sucesso =
                                            "Movimentação concluída com sucesso!"

                                        motivo = ""
                                    } else {
                                        erro = resultado.message
                                    }

                                    selecionado = null
                                    novaPatente = null
                                    autorizado = false
                                    reload++
                                }

                                busy = false
                            }
                        }
                    }
                ) {
                    Text("Confirmar")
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
            }
        )
    }
}
