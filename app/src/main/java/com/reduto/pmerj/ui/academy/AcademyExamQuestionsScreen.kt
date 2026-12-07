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

@Composable
fun AcademyExamQuestionsScreen(
    provaId: String,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selecionadas by remember {
        mutableStateOf<List<String>>(emptyList())
    }
    var questoes by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }
    var quantidade by remember { mutableStateOf(0) }
    var busca by remember { mutableStateOf("") }
    var pesquisa by remember { mutableStateOf("") }
    var pagina by remember { mutableStateOf(0) }
    var autorizado by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var buscando by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(provaId) {
        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = AcademyExamService.consultarProva(
                token, provaId
            )
            val item = result.data

            if (result.success && item != null) {
                autorizado = item.optBoolean("pode_editar") &&
                    item.optString("situacao") == "rascunho"

                quantidade = item.optInt("quantidade_questoes")
                selecionadas = academyExamObjects(item, "questoes")
                    .map { it.optString("id") }
                    .filter { it.isNotBlank() }
                    .distinct()

                if (!autorizado) erro = "Avaliação não editável."
            } else {
                erro = result.message
            }
        }
        loading = false
    }

    LaunchedEffect(autorizado, pesquisa, pagina, reload) {
        if (!autorizado) return@LaunchedEffect

        buscando = true
        erro = null
        questoes = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = AcademyQuestionService.listarQuestoes(
                token = token,
                busca = pesquisa,
                limite = 30,
                offset = pagina * 30
            )

            if (result.success) {
                questoes = result.data.orEmpty()
            } else {
                erro = result.message
            }
        }
        buscando = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Montar avaliação",
            "Selecione as questões que integrarão a prova."
        )

        if (loading) {
            AcademyLoading()
        } else if (autorizado) {
            AcademyCard {
                Text(
                    "${selecionadas.size} de $quantidade questões",
                    color = AcademyBlue
                )

                LinearProgressIndicator(
                    progress = {
                        if (quantidade > 0)
                            (selecionadas.size.toFloat() / quantidade)
                                .coerceIn(0f, 1f)
                        else 0f
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = busca,
                onValueChange = { busca = it.take(150) },
                label = { Text("Pesquisar questões") },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            AcademyExamAction("Pesquisar", !saving) {
                pagina = 0
                pesquisa = busca.trim()
                reload++
            }

            AcademyExamAction("Limpar seleção", !saving) {
                selecionadas = emptyList()
            }

            if (buscando) {
                AcademyLoading()
            } else {
                val disponiveis = questoes.filter {
                    it.optString("situacao") == "disponivel"
                }

                if (disponiveis.isEmpty()) {
                    AcademyEmpty(
                        "Nenhuma questão disponível",
                        "Consulte outra página ou pesquisa."
                    )
                }

                disponiveis.forEach { q ->
                    val id = q.optString("id")
                    val marcado = id in selecionadas

                    AcademyCard {
                        Row {
                            Checkbox(
                                checked = marcado,
                                enabled = !saving &&
                                    (marcado || selecionadas.size < quantidade),
                                onCheckedChange = { checked ->
                                    selecionadas = if (checked)
                                        (selecionadas + id).distinct()
                                    else selecionadas - id
                                }
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(q.optString("enunciado"))
                                Text(
                                    q.optString("categoria"),
                                    color = AcademySilver
                                )
                                Text(
                                    academyDifficultyLabel(
                                        q.optString("dificuldade")
                                    ),
                                    color = AcademyBlue
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        enabled = pagina > 0 && !saving,
                        onClick = { pagina-- }
                    ) { Text("Anterior") }

                    Text("Página ${pagina + 1}")

                    TextButton(
                        enabled = questoes.size == 30 && !saving,
                        onClick = { pagina++ }
                    ) { Text("Próxima") }
                }
            }

            Button(
                enabled = !saving && !buscando &&
                    quantidade > 0 &&
                    selecionadas.size == quantidade,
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
                                    AcademyExamService.definirQuestoes(
                                        token, provaId, selecionadas
                                    )

                                if (result.success) onSaved()
                                else erro = result.message
                            }
                        } finally {
                            saving = false
                        }
                    }
                }
            ) {
                Text("Salvar questões selecionadas")
            }
        }

        erro?.let { Text(it, color = AcademyRed) }

        AcademyExamAction("Voltar", !saving, onBack)
    }
}
