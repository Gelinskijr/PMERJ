package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AcademyClassFormScreen(
    policial: Policial,
    turma: JSONObject? = null,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val turmaId = turma?.optString("id")
    val editando = turma != null

    var nome by remember(turmaId) {
        mutableStateOf(turma?.optString("nome").orEmpty())
    }

    var descricao by remember(turmaId) {
        mutableStateOf(turma?.optString("descricao").orEmpty())
    }

    var limite by remember(turmaId) {
        mutableStateOf(
            turma?.optInt("limite_alunos", 30)?.toString()
                ?: "30"
        )
    }

    var inicio by remember(turmaId) {
        mutableStateOf(
            turma?.optString("data_inicio")
                ?.takeUnless { it == "null" }.orEmpty()
        )
    }

    var fim by remember(turmaId) {
        mutableStateOf(
            turma?.optString("data_previsao_fim")
                ?.takeUnless { it == "null" }.orEmpty()
        )
    }

    var coordenador by remember(turmaId) {
        mutableStateOf(turma?.optString("coordenador_id").orEmpty())
    }

    var efetivo by remember {
        mutableStateOf<List<PolicialResumo>>(emptyList())
    }

    var busca by remember { mutableStateOf("") }
    var selecionar by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var autorizado by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(policial.id, turmaId, reload) {
        loading = true
        autorizado = false
        erro = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = PermissionService.minhasPermissoes(token)

            if (!result.success) {
                erro = result.message
            } else {
                val allowed = result.data.orEmpty()
                    .filter { it.permitido == true }
                    .map { it.codigo }.toSet()

                autorizado =
                    "academia.ver" in allowed &&
                    "academia.turmas" in allowed &&
                    if (editando) {
                        turma?.optBoolean("pode_editar") == true
                    } else {
                        "academia.gerenciar" in allowed
                    }

                if (!autorizado) {
                    erro = "Acesso negado."
                } else if (!editando) {
                    val lista = EfetivoService.listarEfetivo(token)

                    if (lista.success) {
                        efetivo = lista.data.orEmpty()
                            .filter { it.situacao == "ativo" }
                    } else {
                        autorizado = false
                        erro = lista.message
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
            title = if (editando) "Editar turma" else "Nova turma",
            description = "Configuração da formação policial."
        )

        if (loading) {
            AcademyLoading()
        } else if (!autorizado) {
            AcademyError(
                message = erro ?: "Acesso negado.",
                onRetry = { reload++ }
            )
        } else {

            OutlinedTextField(
                value = nome,
                onValueChange = { nome = it },
                label = { Text("Nome da turma") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
                singleLine = true
            )

            OutlinedTextField(
                value = descricao,
                onValueChange = { descricao = it },
                label = { Text("Descrição") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
                minLines = 3
            )

            OutlinedTextField(
                value = limite,
                onValueChange = {
                    limite = it.filter { c -> c.isDigit() }
                        .take(4)
                },
                label = { Text("Limite de alunos") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
                singleLine = true
            )

            OutlinedTextField(
                value = inicio,
                onValueChange = { inicio = it.take(10) },
                label = { Text("Início — AAAA-MM-DD") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
                singleLine = true
            )

            OutlinedTextField(
                value = fim,
                onValueChange = { fim = it.take(10) },
                label = { Text("Previsão de término — AAAA-MM-DD") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
                singleLine = true
            )

            if (!editando) {

                AcademySection("Coordenação")

                val escolhido = efetivo.firstOrNull {
                    it.id == coordenador
                }

                OutlinedButton(
                    onClick = { selecionar = true },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        escolhido?.let {
                            "${it.patente} ${it.nome}"
                        } ?: "Selecionar coordenador"
                    )
                }

                if (selecionar) {
                    AlertDialog(
                        onDismissRequest = { selecionar = false },
                        title = { Text("Selecionar coordenador") },
                        text = {
                            Column(
                                verticalArrangement =
                                    Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = busca,
                                    onValueChange = { busca = it },
                                    label = { Text("Pesquisar policial") },
                                    singleLine = true
                                )

                                val filtrados = efetivo.filter {
                                    it.nome.contains(busca, true) ||
                                    it.matricula.contains(busca, true)
                                }

                                filtrados.take(6).forEach { item ->
                                    TextButton(
                                        onClick = {
                                            coordenador = item.id
                                            selecionar = false
                                        }
                                    ) {
                                        Text("${item.patente} ${item.nome}")
                                    }
                                }

                                if (filtrados.isEmpty()) {
                                    Text("Nenhum policial encontrado.")
                                }

                                if (filtrados.size > 6) {
                                    Text("Refine a pesquisa para ver mais resultados.")
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = { selecionar = false }
                            ) {
                                Text("Fechar")
                            }
                        }
                    )
                }
            }

            erro?.let {
                Text(it, color = AcademyRed)
            }

            Button(
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val capacidade = limite.toIntOrNull()

                    when {
                        nome.isBlank() ->
                            erro = "Informe o nome da turma."

                        capacidade == null || capacidade <= 0 ->
                            erro = "Informe uma capacidade válida."

                        !editando && coordenador.isBlank() ->
                            erro = "Selecione o coordenador."

                        !academyValidDate(inicio) ||
                        !academyValidDate(fim) ->
                            erro = "Informe datas válidas."

                        inicio.isNotBlank() &&
                        fim.isNotBlank() && fim < inicio ->
                            erro = "O término não pode anteceder o início."

                        else -> {
                            saving = true
                            erro = null

                            scope.launch {
                                try {
                                    val token =
                                        SessionManager.getAccessToken(context)

                                    if (token.isNullOrBlank()) {
                                        erro = "Sessão expirada."
                                    } else {
                                        val result = if (editando) {
                                            AcademyClassService.editarTurma(
                                                token,
                                                turmaId.orEmpty(),
                                                nome.trim(),
                                                descricao.trim(),
                                                capacidade,
                                                inicio.ifBlank { null },
                                                fim.ifBlank { null }
                                            )
                                        } else {
                                            AcademyClassService.criarTurma(
                                                token,
                                                nome.trim(),
                                                descricao.trim(),
                                                coordenador,
                                                capacidade,
                                                inicio.ifBlank { null },
                                                fim.ifBlank { null }
                                            )
                                        }

                                        if (result.success) {
                                            onSaved()
                                        } else {
                                            erro = result.message
                                        }
                                    }
                                } finally {
                                    saving = false
                                }
                            }
                        }
                    }
                }
            ) {
                Text(
                    if (saving) "Salvando..."
                    else if (editando) "Salvar alterações"
                    else "Criar turma"
                )
            }
        }

        OutlinedButton(
            onClick = onBack,
            enabled = !saving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }
    }
}

private fun academyValidDate(value: String): Boolean {
    if (value.isBlank()) return true
    if (!Regex("\\d{4}-\\d{2}-\\d{2}").matches(value)) {
        return false
    }

    return try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
        }.parse(value) != null
    } catch (e: Exception) {
        false
    }
}
