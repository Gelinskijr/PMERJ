package com.reduto.pmerj.ui.admin

import androidx.compose.foundation.layout.*
import androidx.activity.compose.BackHandler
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

private val EfPanel = Color(0xFF101F35)
private val EfBlue = Color(0xFF007BFF)
private val EfSilver = Color(0xFFC0CCD9)
private val EfGreen = Color(0xFF42D392)
private val EfRed = Color(0xFFFF7777)
private val EfGold = Color(0xFFE9C46A)

@Composable
fun EfetivoScreen(onExit: () -> Unit = {}) {

    val context = LocalContext.current

    var policiais by remember {
        mutableStateOf<List<PolicialResumo>>(emptyList())
    }

    var search by remember { mutableStateOf("") }
    var filtro by remember { mutableStateOf("todos") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    var tela by remember { mutableStateOf("lista") }
    var policialId by remember { mutableStateOf("") }

    var fichaSelecionada by remember {
        mutableStateOf<FichaPolicial?>(null)
    }

    var podeCadastrar by remember {
        mutableStateOf(false)
    }

    fun voltarLista() {
        tela = "lista"
        policialId = ""
        fichaSelecionada = null
        reload++
    }

    BackHandler(enabled = tela != "lista") {
        if (tela == "editar" || tela == "historico") {
            tela = "ficha"
        } else {
            voltarLista()
        }
    }

    LaunchedEffect(reload) {

        loading = true
        error = ""
        policiais = emptyList()
        podeCadastrar = false

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {

            error = "Sessao expirada. Entre novamente."

        } else {

            val permissoes =
                PermissionService.minhasPermissoes(token)

            podeCadastrar = permissoes.success &&
                permissoes.data.orEmpty().any {
                    it.codigo == "efetivo.cadastrar" &&
                    it.permitido == true
                }

            val result = EfetivoService.listarEfetivo(token)

            if (result.success) {
                policiais = result.data.orEmpty()
            } else {
                error = result.message
            }
        }

        loading = false
    }

    when (tela) {

        "cadastro" -> {
            CadastroPolicialScreen(
                onBack = { voltarLista() },
                onSuccess = { voltarLista() }
            )
            return
        }

        "ficha" -> {
            FichaPolicialScreen(
                policialId = policialId,
                onBack = { voltarLista() },
                onEditar = {
                    fichaSelecionada = it
                    tela = "editar"
                },
                onHistorico = {
                    fichaSelecionada = it
                    tela = "historico"
                }
            )
            return
        }

        "editar" -> {
            val ficha = fichaSelecionada

            if (ficha != null) {
                EditarPolicialScreen(
                    policial = ficha,
                    onBack = { tela = "ficha" },
                    onSuccess = { tela = "ficha" }
                )
            } else {
                TextButton(onClick = { voltarLista() }) {
                    Text("Voltar ao efetivo")
                }
            }
            return
        }

        "historico" -> {
            val ficha = fichaSelecionada

            if (ficha != null) {
                HistoricoPolicialScreen(
                    policial = ficha,
                    onBack = { tela = "ficha" }
                )
            } else {
                TextButton(onClick = { voltarLista() }) {
                    Text("Voltar ao efetivo")
                }
            }
            return
        }
    }

    TextButton(onClick = onExit) {
        Icon(Icons.Default.ArrowBack, null)
        Spacer(Modifier.width(8.dp))
        Text("Voltar")
    }

    Text(
        "EFETIVO INSTITUCIONAL",
        color = EfSilver,
        fontSize = 11.sp,
        letterSpacing = 2.sp
    )

    Spacer(Modifier.height(12.dp))

    Text(
        "Gestao do efetivo",
        color = Color.White,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(8.dp))

    Text(
        "Cadastro, consulta e gerenciamento funcional da corporacao.",
        color = EfSilver,
        fontSize = 13.sp
    )

    Spacer(Modifier.height(20.dp))

    if (podeCadastrar && !loading) {

        Button(
            onClick = { tela = "cadastro" },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = EfBlue
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.PersonAdd, null)
            Spacer(Modifier.width(8.dp))
            Text("Cadastrar novo policial")
        }

        Spacer(Modifier.height(20.dp))
    }

    if (loading) {

        CircularProgressIndicator(color = EfBlue)

        Spacer(Modifier.height(12.dp))

        Text("Consultando efetivo...", color = EfSilver)

        return
    }

    if (error.isNotEmpty()) {

        Text(error, color = EfRed)

        TextButton(onClick = { reload++ }) {
            Text("Tentar novamente", color = EfBlue)
        }

        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        EfetivoStat(
            "Total",
            policiais.size,
            EfBlue,
            Modifier.weight(1f)
        )

        EfetivoStat(
            "Ativos",
            policiais.count { it.situacao == "ativo" },
            EfGreen,
            Modifier.weight(1f)
        )
    }

    Spacer(Modifier.height(10.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        EfetivoStat(
            "Afastados",
            policiais.count { it.situacao == "afastado" },
            EfGold,
            Modifier.weight(1f)
        )

        EfetivoStat(
            "Exonerados",
            policiais.count { it.situacao == "exonerado" },
            EfRed,
            Modifier.weight(1f)
        )
    }

    Spacer(Modifier.height(24.dp))

    OutlinedTextField(
        value = search,
        onValueChange = { search = it },
        label = { Text("Pesquisar policial") },
        placeholder = { Text("Nome ou matricula") },
        leadingIcon = {
            Icon(Icons.Default.Search, null, tint = EfBlue)
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(Modifier.height(12.dp))

    listOf(
        listOf("todos" to "Todos", "ativo" to "Ativos"),
        listOf("afastado" to "Afastados", "exonerado" to "Exonerados")
    ).forEach { items ->

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            items.forEach { (value, label) ->

                FilterChip(
                    selected = filtro == value,
                    onClick = { filtro = value },
                    label = { Text(label) },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF17395F),
                        selectedLabelColor = Color.White,
                        labelColor = EfSilver
                    )
                )
            }
        }
    }

    Spacer(Modifier.height(16.dp))

    val filtrados = policiais.filter { policial ->

        val statusValido =
            filtro == "todos" || policial.situacao == filtro

        val pesquisaValida =
            policial.nome.contains(search, ignoreCase = true) ||
            policial.matricula.contains(search, ignoreCase = true) ||
            policial.patente.contains(search, ignoreCase = true) ||
            policial.divisao.contains(search, ignoreCase = true)

        statusValido && pesquisaValida
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            "${filtrados.size} policiais encontrados",
            color = EfSilver,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )

        IconButton(onClick = { reload++ }) {
            Icon(
                Icons.Default.Refresh,
                "Atualizar efetivo",
                tint = EfBlue
            )
        }
    }

    if (filtrados.isEmpty()) {

        Text(
            "Nenhum policial encontrado.",
            color = EfSilver
        )
    }

    filtrados.forEach { policial ->

        val statusColor = when (policial.situacao) {
            "ativo" -> EfGreen
            "afastado" -> EfGold
            "exonerado" -> EfRed
            else -> EfSilver
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            colors = CardDefaults.cardColors(
                containerColor = EfPanel
            ),
            shape = RoundedCornerShape(14.dp)
        ) {

            Column(Modifier.padding(18.dp)) {

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        Icons.Default.Badge,
                        null,
                        tint = EfBlue,
                        modifier = Modifier.size(36.dp)
                    )

                    Spacer(Modifier.width(14.dp))

                    Column(Modifier.weight(1f)) {

                        Text(
                            policial.nome,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            policial.patente,
                            color = EfBlue,
                            fontSize = 13.sp
                        )
                    }

                    Text(
                        policial.situacao.uppercase(),
                        color = statusColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(14.dp))

                HorizontalDivider(color = Color(0xFF20334D))

                Spacer(Modifier.height(14.dp))

                Text(
                    "MATRICULA",
                    color = EfSilver,
                    fontSize = 10.sp
                )

                Text(
                    policial.matricula,
                    color = Color.White,
                    fontSize = 14.sp
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    "DIVISAO",
                    color = EfSilver,
                    fontSize = 10.sp
                )

                Text(
                    policial.divisao,
                    color = Color.White,
                    fontSize = 14.sp
                )

                Spacer(Modifier.height(16.dp))

                OutlinedButton(
                    onClick = {
                        policialId = policial.id
                        fichaSelecionada = null
                        tela = "ficha"
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {

                    Icon(
                        Icons.Default.Badge,
                        null,
                        tint = EfBlue
                    )

                    Spacer(Modifier.width(8.dp))

                    Text(
                        "Consultar ficha funcional",
                        color = EfBlue,
                        modifier = Modifier.weight(1f)
                    )

                    Icon(
                        Icons.Default.ChevronRight,
                        null,
                        tint = EfSilver
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(16.dp))

    Text(
        "PMERJ - Cadastro institucional",
        color = EfSilver,
        fontSize = 10.sp
    )
}

@Composable
private fun EfetivoStat(
    label: String,
    value: Int,
    color: Color,
    modifier: Modifier = Modifier
) {

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = EfPanel
        ),
        shape = RoundedCornerShape(14.dp)
    ) {

        Column(Modifier.padding(16.dp)) {

            Text(
                value.toString().padStart(2, '0'),
                color = color,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                label,
                color = EfSilver,
                fontSize = 12.sp
            )
        }
    }
}
