package com.reduto.pmerj.ui.promotions

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*

@Composable
fun PromotionHistoryScreen(
    policial: Policial,
    pessoal: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val limite = 30

    var registros by remember {
        mutableStateOf<List<Promocao>>(emptyList())
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var erro by remember {
        mutableStateOf<String?>(null)
    }

    var busca by remember {
        mutableStateOf("")
    }

    var filtro by remember {
        mutableStateOf("todos")
    }

    var pagina by remember {
        mutableStateOf(0)
    }

    var reload by remember {
        mutableStateOf(0)
    }

    var selecionado by remember {
        mutableStateOf<Promocao?>(null)
    }

    LaunchedEffect(
        policial.id,
        pessoal,
        pagina,
        reload
    ) {
        loading = true
        erro = null
        registros = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {

            val permissoes =
                PermissionService.minhasPermissoes(token)

            val autorizado = pessoal ||
                permissoes.data.orEmpty().any {
                    it.codigo == "promocoes.ver" &&
                    it.permitido == true
                }

            if (!pessoal && !permissoes.success) {
                erro = permissoes.message
            } else if (!autorizado) {
                erro = "Acesso ao histórico institucional negado."
            } else {
                val resultado =
                    PromotionService.listarPromocoes(
                        token = token,
                        policialId = if (pessoal)
                            policial.id
                        else
                            null,
                        limite = limite,
                        offset = pagina * limite
                    )

                if (resultado.success) {
                    registros = resultado.data.orEmpty()
                } else {
                    erro = resultado.message
                }
            }
        }

        loading = false
    }

    val filtrados = registros.filter { item ->

        val correspondeTipo =
            filtro == "todos" ||
            item.tipo == filtro

        val correspondeBusca =
            item.policialNome.contains(busca, true) ||
            item.autorNome.contains(busca, true) ||
            item.protocolo.contains(busca, true) ||
            item.patenteNova.contains(busca, true) ||
            item.patenteAnterior.contains(busca, true)

        correspondeTipo && correspondeBusca
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = if (pessoal)
                "MINHA TRAJETÓRIA"
            else
                "HISTÓRICO INSTITUCIONAL",
            color = Color(0xFF007BFF),
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )

        Text(
            text = if (pessoal)
                "Minha carreira"
            else
                "Movimentações funcionais",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        if (pessoal) {
            Text(
                text = policial.nome,
                color = Color(0xFFC0CCD9)
            )
        }

        OutlinedTextField(
            value = busca,
            onValueChange = { busca = it },
            label = {
                Text("Buscar nesta página")
            },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            horizontalArrangement =
                Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "todos" to "Todos",
                "promocao" to "Promoções",
                "rebaixamento" to "Rebaixamentos"
            ).forEach { (codigo, titulo) ->

                FilterChip(
                    selected = filtro == codigo,
                    onClick = { filtro = codigo },
                    label = {
                        Text(
                            titulo,
                            fontSize = 11.sp
                        )
                    }
                )
            }
        }

        Text(
            text = "Resumo desta página",
            color = Color(0xFFC0CCD9),
            fontSize = 12.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement =
                Arrangement.spacedBy(10.dp)
        ) {

            HistoryCounter(
                titulo = "Promoções",
                quantidade = registros.count {
                    it.isPromocao
                },
                cor = Color(0xFF4ADE80),
                modifier = Modifier.weight(1f)
            )

            HistoryCounter(
                titulo = "Rebaixamentos",
                quantidade = registros.count {
                    it.tipo == "rebaixamento"
                },
                cor = Color(0xFFF87171),
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedButton(
            onClick = { reload++ },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.Default.Refresh,
                contentDescription = null
            )

            Spacer(Modifier.width(8.dp))

            Text("Atualizar histórico")
        }

        if (loading) {

            CircularProgressIndicator(
                color = Color(0xFF007BFF)
            )

        } else if (erro != null) {

            Text(
                text = erro.orEmpty(),
                color = Color(0xFFF87171)
            )

        } else if (filtrados.isEmpty()) {

            Text(
                text = "Nenhuma movimentação encontrada.",
                color = Color(0xFFC0CCD9)
            )

        } else {

            filtrados.forEach { registro ->

                PromotionHistoryCard(
                    registro = registro,
                    pessoal = pessoal,
                    onClick = {
                        selecionado = registro
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement =
                Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            TextButton(
                enabled = pagina > 0 && !loading,
                onClick = { pagina-- }
            ) {
                Text("Anterior")
            }

            Text(
                text = "Página ${pagina + 1}",
                color = Color(0xFFC0CCD9),
                fontSize = 12.sp
            )

            TextButton(
                enabled = registros.size == limite &&
                    !loading &&
                    erro == null,
                onClick = { pagina++ }
            ) {
                Text("Próxima")
            }
        }
    }

    selecionado?.let { registro ->

        AlertDialog(
            onDismissRequest = {
                selecionado = null
            },
            title = {
                Text(registro.protocolo)
            },
            text = {
                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    Text(
                        text = registro.tipoFormatado,
                        fontWeight = FontWeight.Bold,
                        color = if (registro.isPromocao)
                            Color(0xFF4ADE80)
                        else
                            Color(0xFFF87171)
                    )

                    Text("Policial: ${registro.policialNome}")

                    Text(
                        "${registro.patenteAnterior} → " +
                        registro.patenteNova
                    )

                    Text("Responsável: ${registro.autorNome}")

                    Text(
                        "Data (UTC): " +
                        registro.criadoEm
                            .take(19)
                            .replace("T", " ")
                    )

                    HorizontalDivider()

                    Text(
                        text = "Justificativa",
                        fontWeight = FontWeight.Bold
                    )

                    Text(registro.motivo)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selecionado = null
                    }
                ) {
                    Text("Fechar")
                }
            }
        )
    }
}

@Composable
private fun HistoryCounter(
    titulo: String,
    quantidade: Int,
    cor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF101F35)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Text(
                text = quantidade.toString(),
                color = cor,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = titulo,
                color = Color(0xFFC0CCD9),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun PromotionHistoryCard(
    registro: Promocao,
    pessoal: Boolean,
    onClick: () -> Unit
) {

    val accent = if (registro.isPromocao)
        Color(0xFF4ADE80)
    else
        Color(0xFFF87171)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF101F35)
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Icon(
                    imageVector = if (registro.isPromocao)
                        Icons.Default.KeyboardArrowUp
                    else
                        Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = accent
                )

                Text(
                    text = registro.tipoFormatado.uppercase(),
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.weight(1f))

                Text(
                    text = registro.protocolo,
                    color = Color(0xFFC0CCD9),
                    fontSize = 11.sp
                )
            }

            if (!pessoal) {
                Text(
                    text = registro.policialNome,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "${registro.patenteAnterior} → ${registro.patenteNova}",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = "Responsável: ${registro.autorNome}",
                color = Color(0xFFC0CCD9),
                fontSize = 12.sp
            )

            Text(
                text = registro.criadoEm.take(10),
                color = Color(0xFFC0CCD9),
                fontSize = 11.sp
            )

            Text(
                text = "Toque para consultar os detalhes",
                color = Color(0xFF007BFF),
                fontSize = 12.sp
            )
        }
    }
}
