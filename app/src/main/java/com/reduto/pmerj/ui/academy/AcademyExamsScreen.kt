package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import org.json.JSONObject

@Composable
fun AcademyExamsScreen(
    policial: Policial,
    onCreate: () -> Unit,
    onOpenExam: (String) -> Unit
) {
    val context = LocalContext.current
    var provas by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }
    var busca by remember { mutableStateOf("") }
    var pesquisa by remember { mutableStateOf("") }
    var filtro by remember { mutableStateOf("") }
    var arquivadas by remember { mutableStateOf(false) }
    var pagina by remember { mutableStateOf(0) }
    var reload by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(
        policial.id, pesquisa, arquivadas, pagina, reload
    ) {
        loading = true
        erro = null
        provas = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = AcademyExamService.listarProvas(
                token = token,
                busca = pesquisa,
                incluirArquivadas = arquivadas,
                limite = 30,
                offset = pagina * 30
            )

            if (result.success) provas = result.data.orEmpty()
            else erro = result.message
        }

        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Gerenciamento de provas",
            "Central de avaliações da Academia Policial."
        )

        Button(
            enabled = !loading && erro == null,
            onClick = onCreate,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Criar nova prova")
        }

        OutlinedTextField(
            value = busca,
            onValueChange = { busca = it.take(150) },
            label = { Text("Pesquisar avaliações") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedButton(
            onClick = {
                pagina = 0
                pesquisa = busca.trim()
                reload++
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Pesquisar")
        }

        AcademySelectField(
            label = "Tipo de avaliação",
            selected = filtro,
            options = listOf(
                "" to "Todas",
                "regular" to "Regular",
                "recuperacao" to "Recuperação"
            ),
            onSelected = { filtro = it }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Incluir arquivadas")
            Switch(
                checked = arquivadas,
                onCheckedChange = {
                    pagina = 0
                    arquivadas = it
                }
            )
        }

        if (loading) {
            AcademyLoading()
        } else if (erro != null) {
            AcademyError(erro.orEmpty()) { reload++ }
        } else {
            val lista = provas.filter {
                filtro.isBlank() ||
                    it.optString("tipo") == filtro
            }

            if (lista.isEmpty()) {
                AcademyEmpty(
                    "Nenhuma avaliação",
                    "Não existem provas nesta página."
                )
            }

            lista.forEach { prova ->
                AcademyCard {
                    Text(
                        "PROVA-${prova.optLong("numero").toString().padStart(4, '0')}",
                        color = AcademyBlue
                    )

                    Text(
                        prova.optString("titulo"),
                        fontWeight = FontWeight.Bold
                    )

                    AcademyStatus(prova.optString("situacao"))

                    Text(
                        if (prova.optString("tipo") == "recuperacao")
                            "Recuperação" else "Avaliação regular"
                    )

                    Text(
                        "${prova.optInt("quantidade_questoes")} questões | ${prova.optInt("duracao_minutos")} minutos",
                        color = AcademySilver
                    )

                    Text(
                        "Nota mínima: ${prova.optDouble("nota_minima", 0.0)}"
                    )

                    OutlinedButton(
                        onClick = {
                            onOpenExam(prova.optString("id"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Consultar avaliação")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    enabled = pagina > 0,
                    onClick = { pagina-- }
                ) { Text("Anterior") }

                Text("Página ${pagina + 1}")

                TextButton(
                    enabled = provas.size == 30,
                    onClick = { pagina++ }
                ) { Text("Próxima") }
            }
        }
    }
}
