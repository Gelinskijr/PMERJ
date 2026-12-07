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
import java.util.TimeZone

@Composable
fun AcademyLessonFormScreen(
    policial: Policial,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var turmas by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }

    var instrutores by remember {
        mutableStateOf<List<Pair<String, String>>>(emptyList())
    }

    var turmaId by remember { mutableStateOf("") }
    var instrutorId by remember { mutableStateOf("") }
    var titulo by remember { mutableStateOf("") }
    var descricao by remember { mutableStateOf("") }
    var data by remember { mutableStateOf("") }
    var horario by remember { mutableStateOf("") }
    var duracao by remember { mutableStateOf("60") }

    var loading by remember { mutableStateOf(true) }
    var carregandoInstrutores by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(policial.id) {
        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result =
                AcademyClassService.listarTurmas(token, false)

            if (result.success) {
                turmas = result.data.orEmpty().filter {
                    it.optString("situacao") in setOf(
                        "planejamento", "em_formacao"
                    )
                }
            } else {
                erro = result.message
            }
        }

        loading = false
    }

    LaunchedEffect(turmaId) {
        instrutorId = ""
        instrutores = emptyList()

        if (turmaId.isNotBlank()) {
            carregandoInstrutores = true

            try {
                val token = SessionManager.getAccessToken(context)

                if (token.isNullOrBlank()) {
                    erro = "Sessão expirada."
                } else {
                    val result =
                        AcademyClassService.listarInstrutores(
                            token, turmaId, false
                        )

                    if (result.success) {
                        val options =
                            mutableListOf<Pair<String, String>>()

                        turmas.firstOrNull {
                            it.optString("id") == turmaId
                        }?.let {
                            options.add(
                                it.optString("coordenador_id") to
                                "${it.optString("coordenador_nome")} (Coordenador)"
                            )
                        }

                        result.data.orEmpty().filter {
                            it.optBoolean("ativo") &&
                            it.optBoolean("policial_disponivel") &&
                            it.optString("funcao") in setOf(
                                "instrutor", "instrutor_avaliador"
                            )
                        }.forEach {
                            options.add(
                                it.optString("policial_id") to
                                it.optString("nome")
                            )
                        }

                        instrutores = options.filter {
                            it.first.isNotBlank()
                        }.distinctBy { it.first }
                    } else {
                        erro = result.message
                    }
                }
            } finally {
                carregandoInstrutores = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Agendar aula",
            "Planejamento das atividades acadêmicas."
        )

        if (loading) {
            AcademyLoading()
        } else {
            AcademySelectField(
                label = "Turma",
                selected = turmaId,
                options = turmas.map {
                    it.optString("id") to it.optString("nome")
                },
                enabled = !saving,
                onSelected = { turmaId = it }
            )

            AcademySelectField(
                label = "Instrutor responsável",
                selected = instrutorId,
                options = instrutores,
                enabled = !saving && !carregandoInstrutores,
                onSelected = { instrutorId = it }
            )

            OutlinedTextField(
                value = titulo,
                onValueChange = { titulo = it.take(150) },
                label = { Text("Título da aula") },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = descricao,
                onValueChange = { descricao = it.take(2000) },
                label = { Text("Conteúdo programático") },
                minLines = 3,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = data,
                onValueChange = { data = it.take(10) },
                label = { Text("Data (DD/MM/AAAA)") },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = horario,
                onValueChange = { horario = it.take(5) },
                label = { Text("Horário (HH:MM)") },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = duracao,
                onValueChange = {
                    duracao = it.filter(Char::isDigit).take(3)
                },
                label = { Text("Duração em minutos") },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                "Horário oficial de Brasília.",
                color = AcademySilver
            )

            Button(
                enabled = !saving &&
                    !carregandoInstrutores &&
                    turmaId.isNotBlank() &&
                    instrutorId.isNotBlank() &&
                    titulo.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val inicio = academyLessonTimestamp(
                        data, horario
                    )

                    val minutos = duracao.toIntOrNull()

                    if (inicio == null) {
                        erro = "Data ou horário inválido."
                    } else if (
                        minutos == null || minutos !in 5..720
                    ) {
                        erro = "Duração entre 5 e 720 minutos."
                    } else {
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
                                        AcademyAttendanceService.agendarAula(
                                            token, turmaId, instrutorId,
                                            titulo.trim(), descricao.trim(),
                                            inicio, minutos
                                        )

                                    if (result.success) onSaved()
                                    else erro = result.message
                                }
                            } finally {
                                saving = false
                            }
                        }
                    }
                }
            ) {
                Text(
                    if (saving) "Agendando..."
                    else "Confirmar agendamento"
                )
            }
        }

        erro?.let { Text(it, color = AcademyRed) }

        OutlinedButton(
            enabled = !saving,
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }
    }
}

internal fun academyLessonTimestamp(
    data: String,
    horario: String
): String? {
    return try {
        if (!data.matches(Regex("\\d{2}/\\d{2}/\\d{4}")))
            return null

        if (!horario.matches(Regex("\\d{2}:\\d{2}")))
            return null

        val input = SimpleDateFormat(
            "dd/MM/yyyy HH:mm", Locale.US
        ).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("America/Sao_Paulo")
        }

        val parsed = input.parse("$data $horario")
            ?: return null

        SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US
        ).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(parsed)
    } catch (e: Exception) {
        null
    }
}
