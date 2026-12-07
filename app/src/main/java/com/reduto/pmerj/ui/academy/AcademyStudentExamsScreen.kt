package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun AcademyStudentExamsScreen(
    policial: Policial,
    onOpenAttempt: (String) -> Unit,
    onHistory: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var provas by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }
    var selecionada by remember {
        mutableStateOf<JSONObject?>(null)
    }
    var loading by remember { mutableStateOf(true) }
    var iniciando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(policial.id, reload) {
        loading = true
        erro = null
        provas = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = AcademyExamService.minhasProvas(token)

            if (result.success) {
                provas = result.data.orEmpty()
            } else {
                erro = result.message
            }
        }
        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Minhas avaliações",
            "Central de provas digitais da PMERJ."
        )

        AcademyExamAction("Histórico de avaliações", !iniciando) {
            onHistory()
        }

        if (loading) {
            AcademyLoading()
        } else {
            if (provas.isEmpty()) {
                AcademyEmpty(
                    "Nenhuma avaliação",
                    "As provas autorizadas aparecerão aqui."
                )
            }

            provas.forEach { prova ->
                val tentativaId = prova
                    .optString("tentativa_ativa_id")
                    .takeUnless { it == "null" }.orEmpty()

                val podeIniciar = prova.optBoolean("pode_iniciar")

                AcademyCard {
                    Text(
                        prova.optString("titulo"),
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        if (prova.optString("tipo") == "recuperacao")
                            "Recuperação" else "Avaliação regular",
                        color = AcademyBlue
                    )

                    Text(
                        "Questões: ${prova.optInt("quantidade_questoes")}"
                    )

                    Text(
                        "Duração: ${prova.optInt("duracao_minutos")} minutos"
                    )

                    Text(
                        "Nota mínima: ${prova.optDouble("nota_minima")}"
                    )

                    Text(
                        "Abertura: " + academyLessonDate(
                            prova.optString("disponivel_de")
                        ),
                        color = AcademySilver
                    )

                    Text(
                        "Encerramento: " + academyLessonDate(
                            prova.optString("disponivel_ate")
                        ),
                        color = AcademySilver
                    )

                    Button(
                        enabled = !iniciando &&
                            (podeIniciar || tentativaId.isNotBlank()),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (tentativaId.isNotBlank()) {
                                onOpenAttempt(tentativaId)
                            } else {
                                selecionada = prova
                            }
                        }
                    ) {
                        Text(
                            when {
                                tentativaId.isNotBlank() ->
                                    "Continuar avaliação"
                                podeIniciar ->
                                    "Iniciar avaliação"
                                else ->
                                    "Indisponível"
                            }
                        )
                    }
                }
            }
        }

        erro?.let { Text(it, color = AcademyRed) }

        AcademyExamAction("Atualizar avaliações", !iniciando) {
            reload++
        }

        AcademyExamAction("Voltar", !iniciando, onBack)
    }

    val prova = selecionada

    if (prova != null) {
        AlertDialog(
            onDismissRequest = {
                if (!iniciando) selecionada = null
            },
            title = { Text("Iniciar avaliação?") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(prova.optString("titulo"))

                    Text(
                        "O cronômetro começará assim que o servidor autorizar sua tentativa."
                    )

                    Text(
                        "Sair do aplicativo não interrompe a contagem do tempo.",
                        color = AcademyYellow
                    )

                    Text(
                        "As respostas confirmadas serão armazenadas no servidor."
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !iniciando,
                    onClick = {
                        iniciando = true
                        erro = null

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    erro = "Sessão expirada."
                                } else {
                                    val result =
                                        AcademyExamService.iniciarTentativa(
                                            token,
                                            prova.optString("id")
                                        )

                                    val id = result.data

                                    if (result.success && id != null) {
                                        selecionada = null
                                        onOpenAttempt(id)
                                    } else {
                                        erro = result.message
                                        selecionada = null
                                    }
                                }
                            } finally {
                                iniciando = false
                            }
                        }
                    }
                ) {
                    Text(
                        if (iniciando) "Iniciando..."
                        else "Começar prova"
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !iniciando,
                    onClick = { selecionada = null }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
