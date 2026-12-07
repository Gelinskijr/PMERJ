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
fun AcademyInstructorScreen(
    policial: Policial,
    turmaId: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var instrutores by remember(turmaId) {
        mutableStateOf<List<JSONObject>>(emptyList())
    }

    var efetivo by remember(turmaId) {
        mutableStateOf<List<PolicialResumo>>(emptyList())
    }

    var podeGerenciar by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var mensagem by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var incluirInativos by remember { mutableStateOf(false) }

    var acao by remember { mutableStateOf<String?>(null) }
    var alvo by remember { mutableStateOf<JSONObject?>(null) }
    var escolhido by remember { mutableStateOf("") }
    var busca by remember { mutableStateOf("") }
    var funcao by remember { mutableStateOf("instrutor") }
    var motivo by remember { mutableStateOf("") }

    val funcoes = listOf(
        "instrutor",
        "avaliador",
        "instrutor_avaliador"
    )

    LaunchedEffect(policial.id, turmaId, reload, incluirInativos) {
        loading = true
        erro = null
        instrutores = emptyList()
        podeGerenciar = false

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val turmas = AcademyClassService.listarTurmas(
                token, true
            )

            val turma = turmas.data.orEmpty().firstOrNull {
                it.optString("id") == turmaId
            }

            if (!turmas.success || turma == null) {
                erro = if (!turmas.success) {
                    turmas.message
                } else {
                    "Turma indisponível."
                }
            } else {
                podeGerenciar = turma.optBoolean(
                    "pode_gerenciar_instrutores"
                )

                val result = AcademyClassService.listarInstrutores(
                    token, turmaId, incluirInativos
                )

                if (result.success) {
                    instrutores = result.data.orEmpty()
                } else {
                    erro = result.message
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
            title = "Equipe de instrutores",
            description = "Gestão da equipe responsável pela formação."
        )

        mensagem?.let {
            Text(it, color = AcademyGreen)
        }

        erro?.let {
            Text(it, color = AcademyRed)
        }

        if (loading || saving) {
            AcademyLoading(
                if (saving) "Processando..."
                else "Carregando instrutores..."
            )
        } else {

            if (podeGerenciar) {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        saving = true
                        erro = null

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    erro = "Sessão expirada."
                                } else {
                                    val result =
                                        EfetivoService.listarEfetivo(token)

                                    if (result.success) {
                                        val designados = instrutores
                                            .filter {
                                                it.optBoolean("ativo")
                                            }
                                            .map {
                                                it.optString("policial_id")
                                            }.toSet()

                                        efetivo = result.data.orEmpty()
                                            .filter {
                                                it.situacao == "ativo" &&
                                                it.id !in designados
                                            }

                                        escolhido = ""
                                        busca = ""
                                        funcao = "instrutor"
                                        acao = "designar"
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
                    Text("Designar instrutor")
                }
            }

            Row {
                Checkbox(
                    checked = incluirInativos,
                    onCheckedChange = {
                        incluirInativos = it
                    }
                )

                Text(
                    "Incluir designações encerradas",
                    color = AcademySilver,
                    modifier = Modifier.padding(top = 14.dp)
                )
            }

            if (instrutores.isEmpty() && erro == null) {
                AcademyEmpty(
                    "Nenhum instrutor",
                    "Não existem instrutores para este filtro."
                )
            }

            instrutores.forEach { item ->
                AcademyCard {
                    Text(
                        item.optString("nome"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "${item.optString("patente")} • ${
                            item.optString("matricula")
                        }",
                        color = AcademySilver
                    )

                    Text(
                        academyInstructorRole(
                            item.optString("funcao")
                        ),
                        color = AcademyBlue
                    )

                    Text(
                        if (item.optBoolean("ativo")) {
                            "DESIGNAÇÃO ATIVA"
                        } else {
                            "DESIGNAÇÃO ENCERRADA"
                        },
                        color = if (item.optBoolean("ativo")) {
                            AcademyGreen
                        } else {
                            AcademyRed
                        }
                    )

                    if (item.optBoolean("pode_alterar")) {
                        OutlinedButton(
                            onClick = {
                                alvo = item
                                funcao = item.optString("funcao")
                                acao = "alterar"
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Alterar função")
                        }
                    }

                    if (item.optBoolean("pode_remover")) {
                        OutlinedButton(
                            onClick = {
                                alvo = item
                                motivo = ""
                                acao = "remover"
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Remover instrutor",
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

    val acaoAtual = acao

    if (acaoAtual != null) {
        AlertDialog(
            onDismissRequest = { acao = null },
            title = {
                Text(
                    when (acaoAtual) {
                        "designar" -> "Designar instrutor"
                        "alterar" -> "Alterar função"
                        else -> "Remover instrutor"
                    }
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (acaoAtual == "designar") {

                        OutlinedTextField(
                            value = busca,
                            onValueChange = { busca = it },
                            label = { Text("Pesquisar policial") },
                            singleLine = true
                        )

                        efetivo.filter {
                            it.nome.contains(busca, true) ||
                            it.matricula.contains(busca, true)
                        }.take(4).forEach { item ->

                            TextButton(
                                onClick = { escolhido = item.id }
                            ) {
                                Text(
                                    if (escolhido == item.id) {
                                        "✓ ${item.nome}"
                                    } else {
                                        "${item.patente} ${item.nome}"
                                    }
                                )
                            }
                        }

                        Text(
                            efetivo.firstOrNull {
                                it.id == escolhido
                            }?.nome ?: "Selecione um policial."
                        )

                    } else {
                        Text(alvo?.optString("nome").orEmpty())
                    }

                    if (acaoAtual != "remover") {
                        funcoes.forEach { item ->
                            Row {
                                RadioButton(
                                    selected = funcao == item,
                                    onClick = { funcao = item }
                                )

                                Text(
                                    academyInstructorRole(item),
                                    modifier = Modifier.padding(
                                        top = 14.dp
                                    )
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = motivo,
                            onValueChange = { motivo = it },
                            label = { Text("Motivo da remoção") },
                            minLines = 3
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving && when (acaoAtual) {
                        "designar" -> escolhido.isNotBlank()
                        "remover" -> motivo.trim().length >= 10
                        else -> alvo != null
                    },
                    onClick = {
                        acao = null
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
                                    val result = when (acaoAtual) {
                                        "designar" ->
                                            AcademyClassService.designarInstrutor(
                                                token,
                                                turmaId,
                                                escolhido,
                                                funcao
                                            )

                                        "alterar" ->
                                            AcademyClassService.alterarFuncaoInstrutor(
                                                token,
                                                alvo?.optString(
                                                    "designacao_id"
                                                ).orEmpty(),
                                                funcao
                                            )

                                        else ->
                                            AcademyClassService.removerInstrutor(
                                                token,
                                                alvo?.optString(
                                                    "designacao_id"
                                                ).orEmpty(),
                                                motivo.trim()
                                            )
                                    }

                                    if (result.success) {
                                        mensagem = "Equipe atualizada."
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
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { acao = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

internal fun academyInstructorRole(value: String): String {
    return when (value) {
        "instrutor" -> "Instrutor"
        "avaliador" -> "Avaliador"
        "instrutor_avaliador" -> "Instrutor e avaliador"
        else -> value
    }
}
