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
fun AcademyRecoveryLinkScreen(
    provaId: String,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var provas by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }
    var selecionada by remember { mutableStateOf("") }
    var autorizado by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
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
                item.optString("tipo") == "recuperacao" &&
                item.optString("situacao") == "rascunho"
            ) {
                val turma = item.optString("turma_origem_id")
                selecionada = item.optString("prova_original_id")
                    .takeUnless { it == "null" }.orEmpty()

                val lista = mutableListOf<JSONObject>()
                var offset = 0

                while (true) {
                    val page = AcademyExamService.listarProvas(
                        token = token,
                        turmaId = turma,
                        incluirArquivadas = true,
                        limite = 50,
                        offset = offset
                    )

                    if (!page.success) {
                        erro = page.message
                        break
                    }

                    val itens = page.data.orEmpty()
                    lista.addAll(itens)

                    if (itens.size < 50) {
                        autorizado = true
                        break
                    }
                    offset += 50
                }

                provas = lista.filter {
                    it.optString("id") != provaId &&
                    it.optString("tipo") == "regular" &&
                    it.optString("situacao") in setOf(
                        "encerrada", "arquivada"
                    )
                }
            } else {
                erro = if (result.success)
                    "Recuperação não editável."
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
            "Vincular recuperação",
            "Selecione a avaliação original."
        )

        if (loading) {
            AcademyLoading()
        } else if (autorizado) {
            if (provas.isEmpty()) {
                AcademyEmpty(
                    "Nenhuma avaliação disponível",
                    "A prova original precisa estar encerrada."
                )
            }

            provas.forEach { prova ->
                val id = prova.optString("id")

                AcademyCard {
                    Row {
                        RadioButton(
                            selected = selecionada == id,
                            enabled = !saving,
                            onClick = { selecionada = id }
                        )
                        Column {
                            Text(prova.optString("titulo"))
                            AcademyStatus(
                                prova.optString("situacao")
                            )
                        }
                    }
                }
            }

            Button(
                enabled = !saving && provas.any {
                    it.optString("id") == selecionada
                },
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
                                    AcademyExamService.vincularRecuperacao(
                                        token, provaId, selecionada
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
                Text("Confirmar vinculação")
            }
        }

        erro?.let { Text(it, color = AcademyRed) }
        AcademyExamAction("Voltar", !saving, onBack)
    }
}
