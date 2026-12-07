package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*

@Composable
fun AcademyStudentScreen(
    policial: Policial,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var matriculas by remember {
        mutableStateOf<List<AcademyEnrollment>>(emptyList())
    }
    var loading by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(policial.id, reload) {
        loading = true
        erro = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val result = AcademyService.minhaMatricula(token)

            if (result.success) {
                matriculas = result.data.orEmpty()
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
            "Portal do aluno",
            "Sua jornada na Academia Policial."
        )

        if (loading) {
            AcademyLoading()
        } else if (erro != null) {
            AcademyError(erro.orEmpty()) { reload++ }
        } else {
            AcademyCard {
                Text(
                    policial.nome,
                    fontWeight = FontWeight.Bold
                )
                Text(policial.patente, color = AcademyBlue)
                Text(policial.matricula, color = AcademySilver)
            }

            AcademySection("Matrículas acadêmicas")

            if (matriculas.isEmpty()) {
                AcademyEmpty(
                    "Nenhuma matrícula",
                    "Aguarde a inclusão em uma turma."
                )
            }

            matriculas.forEach { item ->
                AcademyCard {
                    Text(
                        item.turmaNome,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Matrícula acadêmica: ACA-" +
                            item.numero.toString().padStart(6, '0')
                    )

                    AcademyStatus(item.situacao)

                    Text(
                        "Coordenador: ${item.coordenadorNome}"
                    )
                    Text(item.coordenadorPatente)
                }
            }

            AcademySection("Área acadêmica")

            AcademyExamAction("Biblioteca digital") {
                onNavigate("academia_biblioteca")
            }

            AcademyExamAction("Aulas e frequência") {
                onNavigate("academia_frequencia")
            }

            AcademyExamAction("Minhas avaliações") {
                onNavigate("academia_minhas_provas")
            }

            AcademyExamAction("Histórico de avaliações") {
                onNavigate("academia_historico_provas")
            }

            AcademyExamAction("Boletim acadêmico") {
                onNavigate("academia_boletim")
            }

            AcademyExamAction("Meus certificados") {
                onNavigate("academia_certificados")
            }
        }

        AcademyExamAction("Voltar", true, onBack)
    }
}
