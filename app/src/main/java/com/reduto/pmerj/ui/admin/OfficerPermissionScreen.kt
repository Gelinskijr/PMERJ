package com.reduto.pmerj.ui.admin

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
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch

private val OfficerPanel = Color(0xFF101F35)
private val OfficerBlue = Color(0xFF007BFF)
private val OfficerSilver = Color(0xFFC0CCD9)
private val OfficerGreen = Color(0xFF42D392)
private val OfficerRed = Color(0xFFFF7777)

private data class PendingPermission(
    val policial: PolicialResumo,
    val permissao: Permissao,
    val valor: Boolean?
)

@Composable
fun OfficerPermissionScreen() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var policiais by remember {
        mutableStateOf<List<PolicialResumo>>(emptyList())
    }

    var permissoes by remember {
        mutableStateOf<List<Permissao>>(emptyList())
    }

    var selected by remember {
        mutableStateOf<PolicialResumo?>(null)
    }

    var search by remember { mutableStateOf("") }
    var loadingList by remember { mutableStateOf(true) }
    var loadingPermissions by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var listError by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    var pending by remember {
        mutableStateOf<PendingPermission?>(null)
    }

    LaunchedEffect(reload) {

        loadingList = true
        listError = ""

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            listError = "Sessao expirada."
            policiais = emptyList()
        } else {

            val result = EfetivoService.listarEfetivo(token)

            if (result.success) {
                policiais = result.data.orEmpty()
                    .filter { it.situacao == "ativo" }
            } else {
                policiais = emptyList()
                listError = result.message
            }
        }

        loadingList = false
    }

    LaunchedEffect(selected?.id, reload) {

        permissoes = emptyList()
        message = ""

        val policial = selected

        if (policial == null) {
            loadingPermissions = false
            return@LaunchedEffect
        }

        loadingPermissions = true

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            message = "Sessao expirada."
        } else {

            val result = PermissionService.consultarPolicial(
                token,
                policial.id
            )

            if (result.success) {
                permissoes = result.data.orEmpty()
            } else {
                message = result.message
            }
        }

        loadingPermissions = false
    }

    Text(
        "PERMISSOES INDIVIDUAIS",
        color = OfficerSilver,
        fontSize = 11.sp,
        letterSpacing = 2.sp
    )

    Spacer(Modifier.height(12.dp))

    Text(
        "Controle individual",
        color = Color.White,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(8.dp))

    Text(
        "Gerencie autorizacoes especificas de cada policial.",
        color = OfficerSilver,
        fontSize = 13.sp
    )

    Spacer(Modifier.height(20.dp))

    if (loadingList || loadingPermissions || saving) {

        CircularProgressIndicator(color = OfficerBlue)

        Spacer(Modifier.height(12.dp))

        Text(
            if (saving) "Salvando alteracao..."
            else "Carregando informacoes...",
            color = OfficerSilver
        )

        Spacer(Modifier.height(16.dp))
    }

    if (listError.isNotEmpty()) {
        Text(listError, color = OfficerRed)
    }

    if (message.isNotEmpty()) {
        Text(message, color = OfficerSilver)
        Spacer(Modifier.height(12.dp))
    }

    val policial = selected

    if (policial == null) {

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Pesquisar policial") },
            placeholder = { Text("Nome, patente ou matricula") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        val filtrados = policiais.filter {

            it.nome.contains(search, ignoreCase = true) ||
            it.matricula.contains(search, ignoreCase = true) ||
            it.patente.contains(search, ignoreCase = true)
        }

        Text(
            "${filtrados.size} policiais encontrados",
            color = OfficerSilver,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(12.dp))

        filtrados.forEach { item ->

            Card(
                onClick = { selected = item },
                enabled = !loadingList && !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                colors = CardDefaults.cardColors(
                    containerColor = OfficerPanel
                ),
                shape = RoundedCornerShape(14.dp)
            ) {

                Column(Modifier.padding(18.dp)) {

                    Text(
                        item.nome,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "${item.patente} - ${item.matricula}",
                        color = OfficerBlue,
                        fontSize = 13.sp
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        item.divisao,
                        color = OfficerSilver,
                        fontSize = 12.sp
                    )
                }
            }
        }

    } else {

        TextButton(
            onClick = {
                selected = null
                permissoes = emptyList()
                pending = null
            },
            enabled = !saving
        ) {
            Text("Trocar policial", color = OfficerBlue)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = OfficerPanel
            ),
            shape = RoundedCornerShape(16.dp)
        ) {

            Column(Modifier.padding(20.dp)) {

                Text(
                    policial.nome,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    policial.patente,
                    color = OfficerBlue,
                    fontSize = 15.sp
                )

                Text(
                    policial.matricula,
                    color = OfficerSilver,
                    fontSize = 12.sp
                )

                Spacer(Modifier.height(16.dp))

                HorizontalDivider(color = Color(0xFF20334D))

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Column {
                        Text(
                            "${permissoes.count { it.permitido == true }}",
                            color = OfficerGreen,
                            fontSize = 24.sp
                        )
                        Text("Permitidas", color = OfficerSilver, fontSize = 11.sp)
                    }

                    Column {
                        Text(
                            "${permissoes.count { it.permitido == false }}",
                            color = OfficerRed,
                            fontSize = 24.sp
                        )
                        Text("Negadas", color = OfficerSilver, fontSize = 11.sp)
                    }

                    Column {
                        Text(
                            "${permissoes.count { it.permitido == null }}",
                            color = OfficerBlue,
                            fontSize = 24.sp
                        )
                        Text("Herdadas", color = OfficerSilver, fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        if (!loadingPermissions) {

            permissoes.groupBy { it.categoria }
                .toSortedMap()
                .forEach { (categoria, items) ->

                    Text(
                        categoria.uppercase(),
                        color = OfficerBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(10.dp))

                    items.forEach { permissao ->

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = OfficerPanel
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {

                            Column(Modifier.padding(16.dp)) {

                                Text(
                                    permissao.nome,
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp
                                )

                                Text(
                                    permissao.codigo,
                                    color = OfficerSilver,
                                    fontSize = 10.sp
                                )

                                Spacer(Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {

                                    listOf<Pair<String, Boolean?>>(
                                        "Herdar" to null,
                                        "Permitir" to true,
                                        "Negar" to false
                                    ).forEach { (label, value) ->

                                        val active = permissao.permitido == value

                                        FilterChip(
                                            selected = active,
                                            enabled = !saving && !loadingList,
                                            onClick = {

                                                if (!active) {

                                                    pending = PendingPermission(
                                                        policial,
                                                        permissao,
                                                        value
                                                    )
                                                }
                                            },
                                            label = {
                                                Text(
                                                    label,
                                                    fontSize = 11.sp
                                                )
                                            },
                                            modifier = Modifier.weight(1f),
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = when (value) {
                                                    true -> Color(0xFF174D39)
                                                    false -> Color(0xFF542C35)
                                                    null -> Color(0xFF17395F)
                                                },
                                                selectedLabelColor = Color.White,
                                                labelColor = OfficerSilver
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                }
        }
    }

    TextButton(
        onClick = { reload++ },
        enabled = !saving && !loadingList && !loadingPermissions
    ) {
        Text("Atualizar informacoes", color = OfficerBlue)
    }

    val target = pending

    if (target != null) {

        val acao = when (target.valor) {
            true -> "Permitir"
            false -> "Negar"
            null -> "Herdar da patente"
        }

        AlertDialog(
            onDismissRequest = { pending = null },

            title = {
                Text("Confirmar alteracao")
            },

            text = {
                Text(
                    "Policial: ${target.policial.nome}\n\n" +
                    "Permissao: ${target.permissao.nome}\n\n" +
                    "Acao: $acao"
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        pending = null
                        saving = true
                        message = ""

                        scope.launch {

                            try {

                                val token = SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    message = "Sessao expirada."
                                } else {

                                    val result = PermissionService.definirPolicial(
                                        token,
                                        target.policial.id,
                                        target.permissao.codigo,
                                        target.valor
                                    )

                                    message = result.message

                                    val updated = PermissionService.consultarPolicial(
                                        token,
                                        target.policial.id
                                    )

                                    if (updated.success) {
                                        permissoes = updated.data.orEmpty()
                                    } else {
                                        permissoes = emptyList()
                                        message += " Atualize a lista para conferir."
                                    }
                                }

                            } finally {
                                saving = false
                            }
                        }
                    }
                ) {
                    Text("Confirmar")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = { pending = null }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
