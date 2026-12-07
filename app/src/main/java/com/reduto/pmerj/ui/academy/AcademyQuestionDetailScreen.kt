package com.reduto.pmerj.ui.academy

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun AcademyQuestionDetailScreen(
    questaoId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var questao by remember { mutableStateOf<JSONObject?>(null) }
    var enunciado by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("") }
    var dificuldade by remember { mutableStateOf("media") }
    var alternativas by remember {
        mutableStateOf(listOf("", "", "", ""))
    }
    var correta by remember { mutableStateOf(0) }
    var explicacao by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }
    var acao by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var mensagem by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var alterado by remember { mutableStateOf(false) }

    val ocupado = loading || saving

    BackHandler {
        if (!ocupado) {
            if (alterado) acao = "sair"
            else onBack()
        }
    }

    LaunchedEffect(questaoId, reload) {
        loading = true
        erro = null
        questao = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = AcademyQuestionService.consultarQuestao(
                token, questaoId
            )

            val item = result.data

            if (result.success && item != null) {
                questao = item
                enunciado = item.optString("enunciado")
                categoria = item.optString("categoria")
                dificuldade = item.optString("dificuldade")

                val array = item.optJSONArray("alternativas")

                val lista = (0 until (array?.length() ?: 0))
                    .mapNotNull { array?.optJSONObject(it) }
                    .sortedBy { it.optInt("ordem") }

                alternativas = lista.map {
                    it.optString("texto")
                }.ifEmpty {
                    listOf("", "", "", "")
                }

                val gabarito = item.optJSONObject("gabarito")

                val idCorreto = gabarito
                    ?.optString("alternativa_id").orEmpty()

                correta = if (idCorreto.isNotBlank()) {
                    lista.indexOfFirst {
                        it.optString("id") == idCorreto
                    } + 1
                } else {
                    0
                }

                explicacao = gabarito?.optString("explicacao")
                    ?.takeUnless { it == "null" }.orEmpty()

                alterado = false
            } else {
                erro = result.message
            }
        }

        loading = false
    }

    fun executar(
        operacao: suspend (String) -> PermissionResult<Unit>
    ) {
        if (ocupado) return
        saving = true
        erro = null
        mensagem = null

        scope.launch {
            try {
                val token = SessionManager.getAccessToken(context)

                if (token.isNullOrBlank()) {
                    erro = "Sessão expirada."
                } else {
                    val result = operacao(token)

                    if (result.success) {
                        alterado = false
                        mensagem = "Operação realizada com sucesso."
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

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Editor de questões",
            "Alternativas e gabarito oficial."
        )

        val item = questao

        if (loading) {
            AcademyLoading()
        } else if (item == null) {
            AcademyError(erro.orEmpty()) { reload++ }
        } else {
            val status = item.optString("situacao")
            val editavel = status == "rascunho" && !ocupado

            AcademyStatus(status)

            OutlinedTextField(
                value = enunciado,
                onValueChange = {
                    enunciado = it.take(4000)
                    alterado = true
                },
                label = { Text("Enunciado") },
                enabled = editavel,
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = categoria,
                onValueChange = {
                    categoria = it.take(100)
                    alterado = true
                },
                label = { Text("Categoria") },
                enabled = editavel,
                modifier = Modifier.fillMaxWidth()
            )

            AcademySelectField(
                label = "Dificuldade",
                selected = dificuldade,
                options = listOf(
                    "facil" to "Fácil",
                    "media" to "Média",
                    "dificil" to "Difícil"
                ),
                enabled = editavel,
                onSelected = {
                    dificuldade = it
                    alterado = true
                }
            )

            AcademySection("Alternativas")

            Text(
                "Marque o círculo da alternativa correta.",
                color = AcademySilver
            )

            alternativas.forEachIndexed { index, texto ->
                AcademyCard {
                    Row {
                        RadioButton(
                            selected = correta == index + 1,
                            enabled = editavel,
                            onClick = {
                                correta = index + 1
                                alterado = true
                            }
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Alternativa ${('A'.code + index).toChar()}",
                                color = if (correta == index + 1)
                                    AcademyGreen else AcademySilver
                            )

                            OutlinedTextField(
                                value = texto,
                                enabled = editavel,
                                onValueChange = { novo ->
                                    alternativas = alternativas.mapIndexed {
                                        i, antigo ->
                                        if (i == index) novo.take(2000)
                                        else antigo
                                    }
                                    alterado = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (editavel && alternativas.size > 2) {
                        TextButton(
                            onClick = {
                                alternativas = alternativas.filterIndexed {
                                    i, _ -> i != index
                                }

                                correta = when {
                                    correta == index + 1 -> 0
                                    correta > index + 1 -> correta - 1
                                    else -> correta
                                }

                                alterado = true
                            }
                        ) {
                            Text("Remover alternativa", color = AcademyRed)
                        }
                    }
                }
            }

            if (editavel && alternativas.size < 6) {
                OutlinedButton(
                    onClick = {
                        alternativas = alternativas + ""
                        alterado = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Adicionar alternativa")
                }
            }

            OutlinedTextField(
                value = explicacao,
                onValueChange = {
                    explicacao = it.take(2000)
                    alterado = true
                },
                label = { Text("Explicação do gabarito") },
                enabled = editavel,
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            erro?.let { Text(it, color = AcademyRed) }
            mensagem?.let { Text(it, color = AcademyGreen) }

            val valido =
                enunciado.trim().length >= 10 &&
                categoria.isNotBlank() &&
                alternativas.size in 2..6 &&
                alternativas.all { it.isNotBlank() } &&
                correta in 1..alternativas.size

            if (status == "rascunho") {
                Button(
                    enabled = editavel && valido,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        executar { token ->
                            AcademyQuestionService.editarQuestao(
                                token, questaoId,
                                enunciado.trim(),
                                categoria.trim(),
                                dificuldade,
                                alternativas.map { it.trim() },
                                correta,
                                explicacao.trim()
                            )
                        }
                    }
                ) {
                    Text("Salvar questão e gabarito")
                }

                Button(
                    enabled = editavel && valido && !alterado,
                    onClick = { acao = "disponibilizar" },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Disponibilizar questão")
                }
            }

            if (status != "arquivada") {
                OutlinedButton(
                    enabled = !ocupado && !alterado,
                    onClick = {
                        motivo = ""
                        acao = "arquivar"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Arquivar questão", color = AcademyRed)
                }
            }
        }

        OutlinedButton(
            enabled = !ocupado,
            onClick = {
                if (alterado) acao = "sair"
                else onBack()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }
    }

    if (acao.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { acao = "" },
            title = {
                Text(
                    when (acao) {
                        "disponibilizar" -> "Disponibilizar questão?"
                        "arquivar" -> "Arquivar questão?"
                        else -> "Descartar alterações?"
                    }
                )
            },
            text = {
                Column {
                    Text(
                        when (acao) {
                            "disponibilizar" ->
                                "A questão poderá ser utilizada em provas e não poderá mais ser editada."
                            "arquivar" ->
                                "A questão será retirada do banco de questões disponíveis."
                            else ->
                                "As alterações não salvas serão perdidas."
                        }
                    )

                    if (acao == "arquivar") {
                        OutlinedTextField(
                            value = motivo,
                            onValueChange = { motivo = it.take(2000) },
                            label = { Text("Justificativa") },
                            minLines = 3
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !ocupado &&
                        (acao != "arquivar" || motivo.trim().length >= 10),
                    onClick = {
                        val operacao = acao
                        acao = ""

                        when (operacao) {
                            "sair" -> onBack()

                            "disponibilizar" -> executar { token ->
                                AcademyQuestionService.disponibilizarQuestao(
                                    token, questaoId
                                )
                            }

                            "arquivar" -> executar { token ->
                                AcademyQuestionService.arquivarQuestao(
                                    token, questaoId, motivo.trim()
                                )
                            }
                        }
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { acao = "" }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
