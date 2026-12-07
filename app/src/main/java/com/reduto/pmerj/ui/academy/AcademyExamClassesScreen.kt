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
fun AcademyExamClassesScreen(
    provaId: String,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var turmas by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }
    var selecionadas by remember {
        mutableStateOf<List<String>>(emptyList())
    }
    var origem by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var autorizado by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(provaId) {
        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = AcademyExamService.consultarProva(
                token, provaId
            )
            val item = result.data

            if (result.success && item != null &&
                item.optBoolean("pode_editar") &&
                item.optString("situacao") == "rascunho"
            ) {
                origem = item.optString("turma_origem_id")
                    .takeUnless { it == "null" }.orEmpty()

                selecionadas = academyExamObjects(item, "turmas")
                    .map { it.optString("id") }
                    .filter { it.isNotBlank() }.distinct()

                if (origem.isNotBlank()) {
                    selecionadas = (selecionadas + origem).distinct()
                }

                val lista = AcademyClassService.listarTurmas(
                    token, false
                )

                if (lista.success) {
                    autorizado = true
                    turmas = lista.data.orEmpty().filter {
                        it.optString("situacao") in setOf(
                            "planejamento", "em_formacao"
                        ) && (
                            origem.isBlank() ||
                            it.optString("id") == origem
                        )
                    }
                } else erro = lista.message
            } else {
                erro = if (result.success)
                    "Avaliação não editável."
                else result.message
            }
        }
        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Distribuir avaliação",
            "Selecione as turmas autorizadas."
        )

        if (loading) {
            AcademyLoading()
        } else if (autorizado) {
            Text(
                "${selecionadas.size} turma(s) selecionada(s)",
                color = AcademyBlue
            )

            turmas.forEach { turma ->
                val id = turma.optString("id")

                AcademyCard {
                    Row {
                        Checkbox(
                            checked = id in selecionadas,
                            enabled = !saving && id != origem,
                            onCheckedChange = { checked ->
                                selecionadas = if (checked)
                                    (selecionadas + id).distinct()
                                else selecionadas - id
                            }
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(turma.optString("nome"))
                            AcademyStatus(turma.optString("situacao"))

                            if (id == origem) {
                                Text(
                                    "Turma de origem",
                                    color = AcademyBlue
                                )
                            }
                        }
                    }
                }
            }

            Button(
                enabled = !saving && selecionadas.isNotEmpty(),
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
                                    AcademyExamService.definirTurmas(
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
                Text(
                    if (saving) "Salvando..."
                    else "Salvar distribuição"
                )
            }
        }

        erro?.let { Text(it, color = AcademyRed) }

        AcademyExamAction("Voltar", !saving, onBack)
    }
}
