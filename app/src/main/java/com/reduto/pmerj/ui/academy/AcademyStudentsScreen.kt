package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun AcademyStudentsScreen(
    policial: Policial,
    turmaId: String,
    onOpenReport: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var alunos by remember(turmaId) {
        mutableStateOf<List<JSONObject>>(emptyList())
    }

    var allowed by remember {
        mutableStateOf<Set<String>>(emptySet())
    }

    var turma by remember(turmaId) {
        mutableStateOf<JSONObject?>(null)
    }

    var recrutas by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }

    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var buscando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var erroBusca by remember { mutableStateOf<String?>(null) }
    var mensagem by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var busca by remember { mutableStateOf("") }
    var buscaRecruta by remember { mutableStateOf("") }
    var incluirEncerrados by remember { mutableStateOf(false) }

    var matricular by remember { mutableStateOf(false) }
    var escolhido by remember {
        mutableStateOf<JSONObject?>(null)
    }

    var observacoes by remember { mutableStateOf("") }

    var desligar by remember {
        mutableStateOf<JSONObject?>(null)
    }

    var motivo by remember { mutableStateOf("") }

    LaunchedEffect(
        policial.id,
        turmaId,
        reload,
        incluirEncerrados
    ) {
        loading = true
        erro = null
        alunos = emptyList()
        allowed = emptySet()
        turma = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val permissions =
                PermissionService.minhasPermissoes(token)

            if (!permissions.success) {
                erro = permissions.message
            } else {
                allowed = permissions.data.orEmpty()
                    .filter { it.permitido == true }
                    .map { it.codigo }.toSet()

                val classes =
                    AcademyClassService.listarTurmas(token, true)

                turma = classes.data.orEmpty().firstOrNull {
                    it.optString("id") == turmaId
                }

                if (!classes.success || turma == null) {
                    erro = if (!classes.success) {
                        classes.message
                    } else {
                        "Turma indisponível."
                    }
                } else {
                    val result =
                        AcademyClassService.listarAlunos(
                            token,
                            turmaId,
                            incluirEncerrados
                        )

                    if (result.success) {
                        alunos = result.data.orEmpty()
                    } else {
                        erro = result.message
                    }
                }
            }
        }

        loading = false
    }

    val atual = turma

    val podeMatricular =
        atual != null &&
        "academia.ver" in allowed &&
        "academia.matricular" in allowed &&
        atual.optString("situacao") in setOf(
            "planejamento", "em_formacao"
        ) &&
        (
            "academia.gerenciar" in allowed ||
            atual.optString("coordenador_id") == policial.id
        )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            title = "Alunos e matrículas",
            description = "Acompanhamento dos recrutas em formação."
        )

        mensagem?.let {
            Text(it, color = AcademyGreen)
        }

        erro?.let {
            Text(it, color = AcademyRed)
        }

        if (loading || saving) {
            AcademyLoading()
        } else {

            if (podeMatricular) {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        escolhido = null
                        buscaRecruta = ""
                        observacoes = ""
                        recrutas = emptyList()
                        erroBusca = null
                        matricular = true
                    }
                ) {
                    Text("Matricular recruta")
                }
            }

            OutlinedTextField(
                value = busca,
                onValueChange = { busca = it },
                label = { Text("Pesquisar aluno") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row {
                Checkbox(
                    checked = incluirEncerrados,
                    onCheckedChange = {
                        incluirEncerrados = it
                    }
                )

                Text(
                    "Incluir matrículas encerradas",
                    color = AcademySilver,
                    modifier = Modifier.padding(top = 14.dp)
                )
            }

            val filtrados = alunos.filter {
                it.optString("nome").contains(busca, true) ||
                it.optString("matricula_funcional")
                    .contains(busca, true)
            }

            AcademySection("${filtrados.size} aluno(s)")

            if (filtrados.isEmpty() && erro == null) {
                AcademyEmpty(
                    "Nenhum aluno encontrado",
                    "Não existem matrículas para este filtro."
                )
            }

            filtrados.forEach { item ->

                val situacao = item.optString("situacao")

                AcademyCard {

                    Text(
                        item.optString("nome"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        item.optString("matricula_funcional"),
                        color = AcademySilver
                    )

                    Text(
                        "Matrícula acadêmica %04d".format(
                            item.optLong("numero")
                        ),
                        color = AcademyBlue
                    )

                    AcademyStatus(situacao)

                    val obs = item.optString("observacoes")

                    if (obs.isNotBlank() && obs != "null") {
                        Text(obs, color = AcademySilver)
                    }

                    if ("academia.notas" in allowed) {
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onOpenReport(
                                    item.optString("matricula_id")
                                )
                            }
                        ) {
                            Text("Consultar boletim")
                        }
                    }

                    if (
                        podeMatricular &&
                        situacao in setOf(
                            "matriculado",
                            "em_formacao",
                            "em_recuperacao",
                            "aprovado"
                        )
                    ) {
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                motivo = ""
                                desligar = item
                            }
                        ) {
                            Text(
                                "Desligar aluno",
                                color = AcademyRed
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { reload++ },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Atualizar")
            }
        }
    }

    LaunchedEffect(matricular, buscaRecruta, turmaId) {
        if (matricular) {
            buscando = true
            erroBusca = null
            recrutas = emptyList()

            val token = SessionManager.getAccessToken(context)

            if (token.isNullOrBlank()) {
                erroBusca = "Sessão expirada."
            } else {
                kotlinx.coroutines.delay(350)

                val result =
                    AcademyClassService.listarRecrutasDisponiveis(
                        token,
                        turmaId,
                        buscaRecruta,
                        50,
                        0
                    )

                if (result.success) {
                    recrutas = result.data.orEmpty()
                } else {
                    erroBusca = result.message
                }
            }

            buscando = false
        }
    }

    if (matricular) {
        AlertDialog(
            onDismissRequest = { matricular = false },
            title = { Text("Matricular recruta") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = buscaRecruta,
                        onValueChange = {
                            buscaRecruta = it
                            escolhido = null
                        },
                        label = { Text("Nome ou matrícula") },
                        singleLine = true
                    )

                    if (buscando) {
                        CircularProgressIndicator()
                    } else {
                        erroBusca?.let {
                            Text(it, color = AcademyRed)
                        }

                        recrutas.take(4).forEach { item ->
                            TextButton(
                                onClick = { escolhido = item }
                            ) {
                                Text(
                                    if (
                                        escolhido?.optString(
                                            "policial_id"
                                        ) == item.optString("policial_id")
                                    ) {
                                        "✓ ${item.optString("nome")}"
                                    } else {
                                        item.optString("nome")
                                    }
                                )
                            }
                        }

                        if (recrutas.isEmpty() && erroBusca == null) {
                            Text("Nenhum recruta disponível.")
                        }

                        if (recrutas.size > 4) {
                            Text("Refine a pesquisa para ver mais resultados.")
                        }
                    }

                    escolhido?.let {
                        Text(
                            "Selecionado: ${it.optString("nome")}",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = observacoes,
                        onValueChange = { observacoes = it },
                        label = { Text("Observações") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = escolhido != null && !buscando && !saving,
                    onClick = {
                        val id = escolhido?.optString(
                            "policial_id"
                        ).orEmpty()

                        matricular = false
                        saving = true
                        erro = null
                        mensagem = null

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    erro = "Sessão expirada."
                                } else {
                                    val result =
                                        AcademyClassService.matricularRecruta(
                                            token,
                                            turmaId,
                                            id,
                                            observacoes.trim()
                                        )

                                    if (result.success) {
                                        mensagem = "Recruta matriculado."
                                        reload++
                                    } else {
                                        erro = result.message
                                    }
                                }
                            } finally {
                                saving = false
                            }
                        }
                    }
                ) {
                    Text("Matricular")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { matricular = false }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    val alunoDesligamento = desligar

    if (alunoDesligamento != null) {
        AlertDialog(
            onDismissRequest = { desligar = null },
            title = { Text("Desligamento acadêmico") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Desligar ${alunoDesligamento.optString("nome")} da turma?"
                    )

                    Text(
                        "Esta ação não exonera o policial da corporação."
                    )

                    OutlinedTextField(
                        value = motivo,
                        onValueChange = { motivo = it },
                        label = { Text("Motivo do desligamento") },
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = motivo.trim().length >= 10 && !saving,
                    onClick = {
                        desligar = null
                        saving = true
                        erro = null
                        mensagem = null

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    erro = "Sessão expirada."
                                } else {
                                    val result =
                                        AcademyClassService.desligarAluno(
                                            token,
                                            alunoDesligamento.optString(
                                                "matricula_id"
                                            ),
                                            motivo.trim()
                                        )

                                    if (result.success) {
                                        mensagem = "Aluno desligado da turma."
                                        reload++
                                    } else {
                                        erro = result.message
                                    }
                                }
                            } finally {
                                saving = false
                            }
                        }
                    }
                ) {
                    Text("Confirmar desligamento", color = AcademyRed)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { desligar = null }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
