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

private val RankPanel = Color(0xFF101F35)
private val RankBlue = Color(0xFF007BFF)
private val RankSilver = Color(0xFFC0CCD9)

@Composable
fun RankPermissionScreen() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var patentes by remember {
        mutableStateOf<List<Patente>>(emptyList())
    }

    var permissoes by remember {
        mutableStateOf<List<Permissao>>(emptyList())
    }

    var selected by remember {
        mutableStateOf<Patente?>(null)
    }

    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    var pending by remember {
        mutableStateOf<Permissao?>(null)
    }

    LaunchedEffect(reload) {

        loading = true
        message = ""

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            message = "Sessao expirada."
        } else {

            val result = PermissionService.listarPatentes(token)

            if (result.success) {
                patentes = result.data.orEmpty()
            } else {
                message = result.message
            }
        }

        loading = false
    }

    LaunchedEffect(selected?.id, reload) {

        permissoes = emptyList()

        val patente = selected ?: return@LaunchedEffect

        loading = true
        message = ""

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            message = "Sessao expirada."
        } else {

            val result = PermissionService.consultarPatente(
                token,
                patente.id
            )

            if (result.success) {
                permissoes = result.data.orEmpty()
            } else {
                message = result.message
            }
        }

        loading = false
    }

    Text(
        "PERMISSOES POR PATENTE",
        color = RankSilver,
        fontSize = 11.sp,
        letterSpacing = 2.sp
    )

    Spacer(Modifier.height(12.dp))

    Text(
        "Controle hierarquico",
        color = Color.White,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(8.dp))

    Text(
        "Selecione uma patente para consultar suas autorizacoes.",
        color = RankSilver,
        fontSize = 13.sp
    )

    Spacer(Modifier.height(20.dp))

    Box(Modifier.fillMaxWidth()) {

        OutlinedButton(
            onClick = { expanded = true },
            enabled = !loading && !saving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                selected?.nome ?: "Selecionar patente",
                color = RankBlue
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {

            patentes.forEach { patente ->

                DropdownMenuItem(
                    text = { Text(patente.nome) },
                    onClick = {
                        selected = patente
                        expanded = false
                    }
                )
            }
        }
    }

    Spacer(Modifier.height(16.dp))

    if (message.isNotEmpty()) {

        Text(
            message,
            color = RankSilver,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(12.dp))
    }

    if (loading || saving) {

        CircularProgressIndicator(color = RankBlue)

        Spacer(Modifier.height(12.dp))

        Text(
            if (saving) "Salvando alteracao..."
            else "Carregando informacoes...",
            color = RankSilver
        )
    }

    if (selected != null && !loading) {

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = RankPanel
            ),
            shape = RoundedCornerShape(14.dp)
        ) {

            Column(Modifier.padding(18.dp)) {

                Text(
                    selected!!.nome,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "${permissoes.count { it.permitido == true }} de ${permissoes.size} permissoes concedidas",
                    color = RankBlue,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        permissoes.groupBy { it.categoria }
            .toSortedMap()
            .forEach { (categoria, items) ->

                Text(
                    categoria.uppercase(),
                    color = RankBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Spacer(Modifier.height(10.dp))

                items.forEach { permissao ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = RankPanel
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {

                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Column(Modifier.weight(1f)) {

                                Text(
                                    permissao.nome,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )

                                Text(
                                    permissao.codigo,
                                    color = RankSilver,
                                    fontSize = 10.sp
                                )
                            }

                            Switch(
                                checked = permissao.permitido == true,
                                enabled = !saving && !loading,
                                onCheckedChange = {
                                    pending = permissao
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = RankBlue
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
    }

    TextButton(
        onClick = { reload++ },
        enabled = !loading && !saving
    ) {
        Text("Atualizar permissoes", color = RankBlue)
    }

    val target = pending

    if (target != null) {

        val novoValor = target.permitido != true

        AlertDialog(
            onDismissRequest = { pending = null },

            title = {
                Text("Confirmar alteracao")
            },

            text = {
                Text(
                    "Deseja ${if (novoValor) "conceder" else "revogar"} a permissao ${target.nome} para a patente ${selected?.nome}?"
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        val patente = selected
                        pending = null

                        if (patente != null) {

                            saving = true
                            message = ""

                            scope.launch {

                                try {

                                    val token = SessionManager.getAccessToken(context)

                                    if (token.isNullOrBlank()) {

                                        message = "Sessao expirada."

                                    } else {

                                        val result = PermissionService.definirPatente(
                                            token,
                                            patente.id,
                                            target.codigo,
                                            novoValor
                                        )

                                        message = result.message

                                        if (result.success) {

                                            val updated = PermissionService.consultarPatente(
                                                token,
                                                patente.id
                                            )

                                            if (updated.success) {
                                                permissoes = updated.data.orEmpty()
                                            } else {
                                                permissoes = emptyList()
                                                message = "Alteracao salva. Atualize a lista."
                                            }
                                        } else {
                                            permissoes = emptyList()
                                            message = result.message + " Atualize a lista para conferir."
                                        }
                                    }

                                } finally {
                                    saving = false
                                }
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
