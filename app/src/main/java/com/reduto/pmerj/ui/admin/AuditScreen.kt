package com.reduto.pmerj.ui.admin

import androidx.compose.foundation.layout.*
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
import org.json.JSONObject

private val AuditPanel = Color(0xFF101F35)
private val AuditBlue = Color(0xFF007BFF)
private val AuditSilver = Color(0xFFC0CCD9)
private val AuditGreen = Color(0xFF42D392)
private val AuditRed = Color(0xFFFF7777)

@Composable
fun AuditScreen() {

    val context = LocalContext.current

    var registros by remember {
        mutableStateOf<List<RegistroAuditoria>>(emptyList())
    }

    var search by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }
    var page by remember { mutableStateOf(0) }

    LaunchedEffect(reload, page) {

        loading = true
        error = ""
        registros = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {

            error = "Sessao expirada. Entre novamente."

        } else {

            val permissions = PermissionService.minhasPermissoes(token)

            if (!permissions.success) {

                error = permissions.message

            } else if (
                permissions.data.orEmpty().none {
                    it.codigo == "auditoria.ver" &&
                    it.permitido == true
                }
            ) {

                error = "Acesso a auditoria nao autorizado."

            } else {

                val result = AuditService.listarRegistros(
                    token = token,
                    limite = 50,
                    offset = page * 50
                )

                if (result.success) {
                    registros = result.data.orEmpty()
                } else {
                    error = result.message
                }
            }
        }

        loading = false
    }

    Text(
        "AUDITORIA INSTITUCIONAL",
        color = AuditSilver,
        fontSize = 11.sp,
        letterSpacing = 2.sp
    )

    Spacer(Modifier.height(12.dp))

    Text(
        "Historico administrativo",
        color = Color.White,
        fontSize = 25.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(8.dp))

    Text(
        "Monitoramento das acoes administrativas registradas no sistema.",
        color = AuditSilver,
        fontSize = 13.sp
    )

    Spacer(Modifier.height(20.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = AuditPanel
        ),
        shape = RoundedCornerShape(16.dp)
    ) {

        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Icon(
                Icons.Default.Shield,
                null,
                tint = AuditBlue,
                modifier = Modifier.size(40.dp)
            )

            Spacer(Modifier.width(16.dp))

            Column {

                Text(
                    "REGISTRO INSTITUCIONAL",
                    color = AuditBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Auditoria de seguranca",
                    color = Color.White,
                    fontSize = 17.sp
                )

                Text(
                    "Historico somente para consulta",
                    color = AuditSilver,
                    fontSize = 11.sp
                )
            }
        }
    }

    Spacer(Modifier.height(24.dp))

    if (loading) {

        CircularProgressIndicator(color = AuditBlue)

        Spacer(Modifier.height(12.dp))

        Text(
            "Consultando registros...",
            color = AuditSilver
        )

        return
    }

    if (error.isNotEmpty()) {

        Text(error, color = AuditRed)

        TextButton(onClick = { reload++ }) {
            Text("Tentar novamente", color = AuditBlue)
        }

        return
    }

    OutlinedTextField(
        value = search,
        onValueChange = { search = it },
        label = { Text("Pesquisar registros") },
        placeholder = { Text("Autor, acao ou categoria") },
        leadingIcon = {
            Icon(
                Icons.Default.Search,
                null,
                tint = AuditBlue
            )
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(Modifier.height(16.dp))

    val filtrados = registros.filter {

        it.autorNome.contains(search, ignoreCase = true) ||
        it.acao.contains(search, ignoreCase = true) ||
        it.categoria.contains(search, ignoreCase = true) ||
        it.detalhes.contains(search, ignoreCase = true)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            "${filtrados.size} registros nesta pagina",
            color = AuditSilver,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )

        IconButton(onClick = { reload++ }) {

            Icon(
                Icons.Default.Refresh,
                "Atualizar auditoria",
                tint = AuditBlue
            )
        }
    }

    if (filtrados.isEmpty()) {

        Text(
            "Nenhum registro encontrado.",
            color = AuditSilver
        )

        Spacer(Modifier.height(16.dp))
    }

    filtrados.forEach { registro ->

        key(registro.id) {
            AuditRecordCard(registro)
        }
    }

    Spacer(Modifier.height(16.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {

        TextButton(
            onClick = { page-- },
            enabled = page > 0
        ) {
            Text("Anterior")
        }

        Text(
            "Pagina ${page + 1}",
            color = AuditSilver,
            fontSize = 12.sp
        )

        TextButton(
            onClick = { page++ },
            enabled = registros.size == 50
        ) {
            Text("Proxima")
        }
    }

    Spacer(Modifier.height(16.dp))

    Text(
        "PMERJ - Historico administrativo",
        color = AuditSilver,
        fontSize = 10.sp
    )
}

@Composable
private fun AuditRecordCard(
    registro: RegistroAuditoria
) {

    var expanded by remember { mutableStateOf(false) }

    val titulo = when (registro.acao) {

        "ALTERAR_PERMISSAO_INDIVIDUAL" ->
            "Permissao individual alterada"

        "ALTERAR_PERMISSAO_PATENTE" ->
            "Permissao por patente alterada"

        else -> registro.acao.replace("_", " ")
    }

    val detalhes = remember(registro.detalhes) {

        try {
            JSONObject(registro.detalhes)
        } catch (e: Exception) {
            JSONObject()
        }
    }

    val novo = detalhes.opt("novo")

    val resultado = when {

        novo == true -> "Autorizacao concedida"

        novo == false -> "Autorizacao negada"

        detalhes.has("novo") &&
            detalhes.isNull("novo") -> "Permissao herdada"

        else -> "Acao registrada"
    }

    val resultadoColor = when (novo) {

        true -> AuditGreen

        false -> AuditRed

        else -> AuditBlue
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = AuditPanel
        ),
        shape = RoundedCornerShape(14.dp)
    ) {

        Column(Modifier.padding(18.dp)) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Icon(
                    Icons.Default.Assignment,
                    null,
                    tint = AuditBlue,
                    modifier = Modifier.size(32.dp)
                )

                Spacer(Modifier.width(12.dp))

                Column(Modifier.weight(1f)) {

                    Text(
                        titulo,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        registro.categoria,
                        color = AuditSilver,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                resultado,
                color = resultadoColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(8.dp))

            Text(
                detalhes.optString("permissao", ""),
                color = AuditSilver,
                fontSize = 11.sp
            )

            Spacer(Modifier.height(12.dp))

            HorizontalDivider(color = Color(0xFF20334D))

            Spacer(Modifier.height(12.dp))

            Text(
                "Responsavel: ${registro.autorNome}",
                color = Color.White,
                fontSize = 13.sp
            )

            Text(
                registro.criadoEm,
                color = AuditSilver,
                fontSize = 11.sp
            )

            TextButton(
                onClick = { expanded = !expanded }
            ) {

                Text(
                    if (expanded) "Ocultar detalhes"
                    else "Visualizar detalhes",
                    color = AuditBlue
                )
            }

            if (expanded) {

                Text(
                    "Registro #${registro.id}",
                    color = AuditSilver,
                    fontSize = 12.sp
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "Alvo: ${registro.alvoId ?: "Nao informado"}",
                    color = AuditSilver,
                    fontSize = 12.sp
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    registro.detalhes,
                    color = Color.White,
                    fontSize = 12.sp
                )
            }
        }
    }
}
