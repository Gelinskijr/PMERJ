package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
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

@Composable
fun AcademyClassScreen(
    policial: Policial,
    onCreate: () -> Unit,
    onOpenClass: (String) -> Unit
) {
    val context = LocalContext.current

    var turmas by remember(policial.id) {
        mutableStateOf<List<JSONObject>>(emptyList())
    }

    var allowed by remember(policial.id) {
        mutableStateOf<Set<String>>(emptySet())
    }

    var busca by remember {
        mutableStateOf("")
    }

    var incluirEncerradas by remember {
        mutableStateOf(false)
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var reload by remember {
        mutableStateOf(0)
    }

    LaunchedEffect(
        policial.id,
        incluirEncerradas,
        reload
    ) {

        loading = true
        error = null
        turmas = emptyList()
        allowed = emptySet()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {

            error = "Sessão expirada."

        } else {

            val permissions =
                PermissionService.minhasPermissoes(token)

            if (!permissions.success) {

                error = permissions.message

            } else {

                allowed = permissions.data.orEmpty()
                    .filter { it.permitido == true }
                    .map { it.codigo }
                    .toSet()

                if ("academia.ver" !in allowed) {

                    error = "Acesso negado."

                } else {

                    val result = AcademyClassService.listarTurmas(
                        token,
                        incluirEncerradas
                    )

                    if (result.success) {
                        turmas = result.data.orEmpty()
                    } else {
                        error = result.message
                    }
                }
            }
        }

        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        AcademyHeader(
            title = "Turmas acadêmicas",
            description = "Organização dos cursos de formação."
        )

        if (loading) {

            AcademyLoading()

        } else if (error != null) {

            AcademyError(
                message = error.orEmpty(),
                onRetry = { reload++ }
            )

        } else {

            if (
                "academia.gerenciar" in allowed &&
                "academia.turmas" in allowed
            ) {

                Button(
                    onClick = onCreate,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcademyBlue
                    )
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = null
                    )

                    Spacer(Modifier.width(8.dp))

                    Text("Criar nova turma")
                }
            }

            OutlinedTextField(
                value = busca,
                onValueChange = { busca = it },
                label = {
                    Text("Pesquisar turma")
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
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Checkbox(
                    checked = incluirEncerradas,
                    onCheckedChange = {
                        incluirEncerradas = it
                    }
                )

                Text(
                    text = "Incluir turmas encerradas",
                    color = AcademySilver,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { reload++ }
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Atualizar",
                        tint = AcademyBlue
                    )
                }
            }

            val filtradas = turmas.filter { turma ->

                busca.isBlank() ||
                    turma.optString("nome")
                        .contains(busca, ignoreCase = true) ||
                    turma.optString("coordenador_nome")
                        .contains(busca, ignoreCase = true) ||
                    turma.optString("numero")
                        .contains(busca)
            }

            AcademySection(
                "${filtradas.size} turma(s)"
            )

            if (filtradas.isEmpty()) {

                AcademyEmpty(
                    title = "Nenhuma turma encontrada",
                    description = "Não existem turmas para os filtros selecionados."
                )

            } else {

                filtradas.forEach { turma ->

                    AcademyClassItem(
                        turma = turma,
                        onClick = {
                            val id = turma.optString("id")

                            if (id.isNotBlank()) {
                                onOpenClass(id)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AcademyClassItem(
    turma: JSONObject,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = AcademyPanel
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "TURMA %04d".format(
                        turma.optLong("numero")
                    ),
                    color = AcademyBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )

                AcademyStatus(
                    turma.optString("situacao")
                )
            }

            Text(
                text = turma.optString("nome"),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            val descricao = turma.optString(
                "descricao",
                ""
            )

            if (descricao.isNotBlank()) {

                Text(
                    text = descricao,
                    color = AcademySilver,
                    fontSize = 13.sp
                )
            }

            HorizontalDivider(
                color = AcademySilver.copy(alpha = 0.12f)
            )

            Text(
                text = "Coordenador: ${
                    turma.optString(
                        "coordenador_nome",
                        "Não informado"
                    )
                }",
                color = AcademySilver,
                fontSize = 12.sp
            )

            Text(
                text = "Capacidade: ${
                    turma.optInt("limite_alunos")
                } alunos",
                color = AcademySilver,
                fontSize = 12.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "Gerenciar turma",
                    color = AcademyBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Icon(
                    Icons.Default.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AcademyBlue
                )
            }
        }
    }
}
