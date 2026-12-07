package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch

@Composable
fun AcademyExamConfigScreen(
    provaId: String,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var titulo by remember { mutableStateOf("") }
    var descricao by remember { mutableStateOf("") }
    var instrucoes by remember { mutableStateOf("") }
    var quantidade by remember { mutableStateOf("10") }
    var duracao by remember { mutableStateOf("30") }
    var nota by remember { mutableStateOf("7") }
    var tentativas by remember { mutableStateOf("1") }
    var embaralharQuestoes by remember { mutableStateOf(true) }
    var embaralharAlternativas by remember { mutableStateOf(true) }
    var mostrarGabarito by remember { mutableStateOf(false) }
    var abertura by remember { mutableStateOf("") }
    var encerramento by remember { mutableStateOf("") }

    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var autorizado by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(provaId) {
        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result =
                AcademyExamService.consultarProva(token, provaId)

            val item = result.data

            if (result.success && item != null) {
                autorizado = item.optBoolean("pode_editar") &&
                    item.optString("situacao") == "rascunho"

                titulo = item.optString("titulo")
                descricao = item.optString("descricao")
                    .takeUnless { it == "null" }.orEmpty()
                instrucoes = item.optString("instrucoes")
                    .takeUnless { it == "null" }.orEmpty()

                quantidade = item.optInt(
                    "quantidade_questoes", 10
                ).toString()

                duracao = item.optInt(
                    "duracao_minutos", 30
                ).toString()

                nota = item.optDouble(
                    "nota_minima", 7.0
                ).toString()

                tentativas = item.optInt(
                    "max_tentativas", 1
                ).toString()

                embaralharQuestoes =
                    item.optBoolean("embaralhar_questoes", true)

                embaralharAlternativas =
                    item.optBoolean("embaralhar_alternativas", true)

                mostrarGabarito =
                    item.optBoolean("mostrar_gabarito", false)

                abertura = academyExamDateInput(
                    item.optString("disponivel_de")
                )

                encerramento = academyExamDateInput(
                    item.optString("disponivel_ate")
                )

                if (!autorizado)
                    erro = "Esta avaliação não pode ser editada."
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
            "Configurar avaliação",
            "Defina as regras de aplicação da prova."
        )

        if (loading) {
            AcademyLoading()
        } else if (autorizado) {
            AcademyExamField(
                "Título", titulo, !saving
            ) { titulo = it.take(150) }

            AcademyExamField(
                "Descrição", descricao, !saving, 3
            ) { descricao = it.take(2000) }

            AcademyExamField(
                "Instruções ao aluno", instrucoes, !saving, 4
            ) { instrucoes = it.take(4000) }

            AcademySection("Parâmetros")

            AcademyExamField(
                "Quantidade de questões", quantidade, !saving
            ) { quantidade = it.filter(Char::isDigit).take(3) }

            AcademyExamField(
                "Duração em minutos", duracao, !saving
            ) { duracao = it.filter(Char::isDigit).take(3) }

            AcademyExamField(
                "Nota mínima", nota, !saving
            ) { nota = it.take(5) }

            AcademyExamField(
                "Máximo de tentativas", tentativas, !saving
            ) { tentativas = it.filter(Char::isDigit).take(1) }

            AcademySection("Regras de aplicação")

            AcademyExamToggle(
                "Embaralhar questões",
                embaralharQuestoes, !saving
            ) { embaralharQuestoes = it }

            AcademyExamToggle(
                "Embaralhar alternativas",
                embaralharAlternativas, !saving
            ) { embaralharAlternativas = it }

            AcademyExamToggle(
                "Exibir gabarito quando autorizado",
                mostrarGabarito, !saving
            ) { mostrarGabarito = it }

            AcademySection("Disponibilidade")

            AcademyExamField(
                "Abertura (DD/MM/AAAA HH:MM)",
                abertura, !saving
            ) { abertura = it.take(16) }

            AcademyExamField(
                "Encerramento (DD/MM/AAAA HH:MM)",
                encerramento, !saving
            ) { encerramento = it.take(16) }

            Text(
                "Horário de Brasília.",
                color = AcademySilver
            )

            Button(
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val q = quantidade.toIntOrNull()
                    val d = duracao.toIntOrNull()
                    val n = nota.replace(",", ".").toDoubleOrNull()
                    val t = tentativas.toIntOrNull()
                    val inicio = academyExamTimestamp(abertura)
                    val fim = academyExamTimestamp(encerramento)

                    erro = when {
                        titulo.trim().length < 5 ->
                            "Informe um título válido."

                        q == null || q !in 1..100 ->
                            "Informe de 1 a 100 questões."

                        d == null || d !in 5..180 ->
                            "Duração entre 5 e 180 minutos."

                        n == null || n !in 0.0..10.0 ->
                            "Nota mínima entre 0 e 10."

                        t == null || t !in 1..5 ->
                            "Informe de 1 a 5 tentativas."

                        inicio == null || fim == null ->
                            "Informe datas e horários válidos."

                        fim <= inicio ->
                            "O encerramento deve ser posterior à abertura."

                        else -> null
                    }

                    if (erro == null) {
                        saving = true

                        scope.launch {
                            try {
                                val token =
                                    SessionManager.getAccessToken(context)

                                if (token.isNullOrBlank()) {
                                    erro = "Sessão expirada."
                                } else {
                                    val result =
                                        AcademyExamService.configurarProva(
                                            token, provaId,
                                            titulo.trim(),
                                            descricao.trim(),
                                            instrucoes.trim(),
                                            q!!, d!!, n!!, t!!,
                                            embaralharQuestoes,
                                            embaralharAlternativas,
                                            mostrarGabarito,
                                            inicio, fim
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
                    if (saving) "Salvando..."
                    else "Salvar configurações"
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

@Composable
private fun AcademyExamField(
    label: String,
    value: String,
    enabled: Boolean,
    lines: Int = 1,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        enabled = enabled,
        minLines = lines,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AcademyExamToggle(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onChange
        )
    }
}

private fun academyExamTimestamp(value: String): String? {
    val parts = value.trim().split(" ")
    if (parts.size != 2) return null
    return academyLessonTimestamp(parts[0], parts[1])
}

private fun academyExamDateInput(value: String): String {
    if (value.isBlank() || value == "null") return ""
    return academyLessonDate(value).replace(" às ", " ")
}
