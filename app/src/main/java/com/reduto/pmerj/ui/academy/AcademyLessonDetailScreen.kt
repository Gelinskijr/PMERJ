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
fun AcademyLessonDetailScreen(
    aula: JSONObject,
    administrativo: Boolean,
    onRollCall: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aulaId = aula.optString("id")

    var atual by remember(aulaId) {
        mutableStateOf<JSONObject?>(null)
    }

    var acao by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }
    var data by remember { mutableStateOf("") }
    var horario by remember { mutableStateOf("") }
    var duracao by remember { mutableStateOf("60") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(aulaId, reload) {
        loading = true
        erro = null
        atual = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            var offset = 0
            var continuar = true

            while (continuar) {
                val result = AcademyAttendanceService.listarAulas(
                    token,
                    turmaId = aula.optString("turma_id"),
                    limite = 50,
                    offset = offset
                )

                if (!result.success) {
                    erro = result.message
                    break
                }

                val lista = result.data.orEmpty()

                atual = lista.firstOrNull {
                    it.optString("id") == aulaId
                }

                continuar = atual == null && lista.size == 50
                offset += 50
            }

            if (atual == null && erro == null) {
                erro = "Aula indisponível."
            }
        }

        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            "Detalhes da aula",
            "Controle de atividades acadêmicas."
        )

        val item = atual

        if (loading) {
            AcademyLoading()
        } else if (item == null) {
            AcademyError(erro.orEmpty()) { reload++ }
        } else {
            val status = item.optString("situacao")
            val gerenciar = administrativo &&
                item.optBoolean("pode_gerenciar")

            AcademyCard {
                Text(
                    item.optString("titulo"),
                    fontWeight = FontWeight.Bold
                )

                AcademyStatus(status)

                Text(item.optString("descricao"))

                HorizontalDivider()

                Text("Turma: ${item.optString("turma_nome")}")
                Text("Instrutor: ${item.optString("instrutor_nome")}")

                Text(
                    academyLessonDate(
                        item.optString("inicio_previsto")
                    )
                )

                Text(
                    "Duração: ${item.optInt("duracao_minutos")} minutos",
                    color = AcademySilver
                )
            }

            if (administrativo &&
                item.optBoolean("pode_registrar_frequencia")
            ) {
                Button(
                    enabled = !saving,
                    onClick = { onRollCall(aulaId) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Abrir chamada digital")
                }
            }

            if (gerenciar) {
                AcademySection("Administração da aula")

                if (status == "agendada") {
                    Button(
                        enabled = !saving,
                        onClick = { acao = "iniciar" },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Iniciar aula")
                    }

                    OutlinedButton(
                        enabled = !saving,
                        onClick = {
                            data = ""
                            horario = ""
                            motivo = ""
                            duracao = item.optInt(
                                "duracao_minutos", 60
                            ).toString()
                            acao = "reagendar"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reagendar aula")
                    }
                }

                if (status == "em_andamento") {
                    Button(
                        enabled = !saving,
                        onClick = { acao = "concluir" },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Concluir aula")
                    }
                }

                if (status in setOf("agendada", "em_andamento")) {
                    OutlinedButton(
                        enabled = !saving,
                        onClick = {
                            motivo = ""
                            acao = "cancelar"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancelar aula", color = AcademyRed)
                    }
                }
            }

            erro?.let { Text(it, color = AcademyRed) }

            OutlinedButton(
                enabled = !saving,
                onClick = { reload++ },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Atualizar informações")
            }
        }

        OutlinedButton(
            enabled = !saving,
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }
    }

    if (acao.isNotBlank()) {
        AlertDialog(
            onDismissRequest = {
                if (!saving) acao = ""
            },
            title = {
                Text(
                    when (acao) {
                        "iniciar" -> "Iniciar aula?"
                        "concluir" -> "Concluir aula?"
                        "reagendar" -> "Reagendar aula"
                        else -> "Cancelar aula?"
                    }
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        when (acao) {
                            "iniciar" ->
                                "Confirme o início da atividade acadêmica."

                            "concluir" ->
                                "Confira os registros de frequência antes de concluir."

                            "reagendar" ->
                                "Informe a nova data e horário."

                            else ->
                                "Informe a justificativa do cancelamento."
                        }
                    )

                    if (acao == "reagendar") {
                        OutlinedTextField(
                            value = data,
                            onValueChange = { data = it.take(10) },
                            label = { Text("DD/MM/AAAA") },
                            enabled = !saving
                        )

                        OutlinedTextField(
                            value = horario,
                            onValueChange = { horario = it.take(5) },
                            label = { Text("HH:MM") },
                            enabled = !saving
                        )

                        OutlinedTextField(
                            value = duracao,
                            onValueChange = {
                                duracao = it.filter(Char::isDigit).take(3)
                            },
                            label = { Text("Duração em minutos") },
                            enabled = !saving
                        )
                    }

                    if (acao in setOf("cancelar", "reagendar")) {
                        OutlinedTextField(
                            value = motivo,
                            onValueChange = { motivo = it.take(2000) },
                            label = { Text("Justificativa") },
                            enabled = !saving,
                            minLines = 3
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving &&
                        (
                            acao !in setOf("cancelar", "reagendar") ||
                            motivo.trim().length >= 10
                        ),
                    onClick = {
                        val operacao = acao
                        val inicio = academyLessonTimestamp(data, horario)
                        val minutos = duracao.toIntOrNull()

                        if (
                            operacao == "reagendar" &&
                            (
                                inicio == null ||
                                minutos == null ||
                                minutos !in 5..720
                            )
                        ) {
                            erro = "Data, horário ou duração inválidos."
                            acao = ""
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
                                        val result = when (operacao) {
                                            "iniciar" ->
                                                AcademyAttendanceService.iniciarAula(
                                                    token, aulaId
                                                )

                                            "concluir" ->
                                                AcademyAttendanceService.concluirAula(
                                                    token, aulaId
                                                )

                                            "cancelar" ->
                                                AcademyAttendanceService.cancelarAula(
                                                    token, aulaId, motivo.trim()
                                                )

                                            else ->
                                                AcademyAttendanceService.reagendarAula(
                                                    token, aulaId,
                                                    inicio!!, minutos!!,
                                                    motivo.trim()
                                                )
                                        }

                                        if (result.success) reload++
                                        else erro = result.message
                                    }

                                    acao = ""
                                } finally {
                                    saving = false
                                }
                            }
                        }
                    }
                ) {
                    Text(if (saving) "Processando..." else "Confirmar")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !saving,
                    onClick = { acao = "" }
                ) {
                    Text("Voltar")
                }
            }
        )
    }
}

    if (acao.isNotBlank()) {
        AlertDialog(
            onDismissRequest = {
                if (!saving) acao = ""
            },
            title = {
                Text(
                    when (acao) {
                        "iniciar" -> "Iniciar aula?"
                        "concluir" -> "Concluir aula?"
                        "reagendar" -> "Reagendar aula"
                        else -> "Cancelar aula?"
                    }
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        when (acao) {
                            "iniciar" ->
                                "Confirme o início da atividade acadêmica."

                            "concluir" ->
                                "Confira os registros de frequência antes de concluir."

                            "reagendar" ->
                                "Informe a nova data e horário."

                            else ->
                                "Informe a justificativa do cancelamento."
                        }
                    )

                    if (acao == "reagendar") {
                        OutlinedTextField(
                            value = data,
                            onValueChange = { data = it.take(10) },
                            label = { Text("DD/MM/AAAA") },
                            enabled = !saving
                        )

                        OutlinedTextField(
                            value = horario,
                            onValueChange = { horario = it.take(5) },
                            label = { Text("HH:MM") },
                            enabled = !saving
                        )

                        OutlinedTextField(
                            value = duracao,
                            onValueChange = {
                                duracao = it.filter(Char::isDigit).take(3)
                            },
                            label = { Text("Duração em minutos") },
                            enabled = !saving
                        )
                    }

                    if (acao in setOf("cancelar", "reagendar")) {
                        OutlinedTextField(
                            value = motivo,
                            onValueChange = { motivo = it.take(2000) },
                            label = { Text("Justificativa") },
                            enabled = !saving,
                            minLines = 3
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving &&
                        (
                            acao !in setOf("cancelar", "reagendar") ||
                            motivo.trim().length >= 10
                        ),
                    onClick = {
                        val operacao = acao
                        val inicio = academyLessonTimestamp(data, horario)
                        val minutos = duracao.toIntOrNull()

                        if (
                            operacao == "reagendar" &&
                            (
                                inicio == null ||
                                minutos == null ||
                                minutos !in 5..720
                            )
                        ) {
                            erro = "Data, horário ou duração inválidos."
                            acao = ""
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
                                        val result = when (operacao) {
                                            "iniciar" ->
                                                AcademyAttendanceService.iniciarAula(
                                                    token, aulaId
                                                )

                                            "concluir" ->
                                                AcademyAttendanceService.concluirAula(
                                                    token, aulaId
                                                )

                                            "cancelar" ->
                                                AcademyAttendanceService.cancelarAula(
                                                    token, aulaId, motivo.trim()
                                                )

                                            else ->
                                                AcademyAttendanceService.reagendarAula(
                                                    token, aulaId,
                                                    inicio!!, minutos!!,
                                                    motivo.trim()
                                                )
                                        }

                                        if (result.success) reload++
                                        else erro = result.message
                                    }

                                    acao = ""
                                } finally {
                                    saving = false
                                }
                            }
                        }
                    }
                ) {
                    Text(if (saving) "Processando..." else "Confirmar")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !saving,
                    onClick = { acao = "" }
                ) {
                    Text("Voltar")
                }
            }
        )
    }
}
