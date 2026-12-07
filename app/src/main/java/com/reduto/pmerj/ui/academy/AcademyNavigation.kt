package com.reduto.pmerj.ui.academy

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.Policial
import org.json.JSONObject

@Composable
fun AcademyNavigation(policial: Policial, onExit: () -> Unit) {
    var stack by remember { mutableStateOf(listOf("inicio")) }
    val route = stack.last()
    var turmaId by remember { mutableStateOf("") }
    var turma by remember { mutableStateOf<JSONObject?>(null) }
    var materialId by remember { mutableStateOf("") }
    var pdfPath by remember { mutableStateOf("") }
    var pdfName by remember { mutableStateOf("") }
    var aula by remember { mutableStateOf(JSONObject()) }
    var aulaId by remember { mutableStateOf("") }
    var questaoId by remember { mutableStateOf("") }
    var provaId by remember { mutableStateOf("") }
    var tentativaId by remember { mutableStateOf("") }
    var matriculaId by remember { mutableStateOf("") }
    fun go(next: String) { stack = stack + next }
    fun back() { if (stack.size > 1) stack = stack.dropLast(1) else onExit() }
    fun replace(next: String) { stack = stack.dropLast(1) + next }
    BackHandler { back() }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (route in setOf("inicio", "academia_admin", "academia_turmas", "turma_detalhe", "academia_turma_instrutores", "academia_turma_alunos", "academia_biblioteca", "academia_materiais_admin", "academia_aulas_admin", "aulas_aluno", "academia_questoes", "academia_provas_admin", "academia_recuperacao")) {
            TextButton(onClick = { back() }) { Text("Voltar") }
        }
        key(route) {
            when (route) {
                "inicio" -> AcademyScreen(policial, ::go)
                "academia_admin" -> AcademyAdminScreen(policial, ::go)
                "academia_aluno" -> AcademyStudentScreen(policial, ::go, ::back)
                "academia_turmas" -> AcademyClassScreen(policial, { turma = null; go("turma_form") }, { turmaId = it; go("turma_detalhe") })
                "turma_form" -> AcademyClassFormScreen(policial, turma, ::back, ::back)
                "turma_detalhe" -> AcademyClassDetailScreen(policial, turmaId, { turma = it; go("turma_form") }, ::go)
                "academia_turma_instrutores" -> AcademyInstructorScreen(policial, turmaId)
                "academia_turma_alunos" -> AcademyStudentsScreen(policial, turmaId) { matriculaId = it; go("boletim_admin") }
                "academia_turma_requisitos" -> AcademyRequirementsScreen(policial, turmaId, ::back)
                "academia_turma_coordenador" -> AcademyCoordinatorScreen(policial, turmaId, ::back)
                "academia_biblioteca", "academia_materiais_admin" -> AcademyLibraryScreen(policial, route == "academia_materiais_admin", { go("material_criar") }, { materialId = it; go("material_detalhe") })
                "material_criar" -> AcademyMaterialCreateScreen(policial, { materialId = it; replace("material_detalhe") }, ::back)
                "material_detalhe" -> AcademyMaterialDetailScreen(policial, materialId, { path, name -> pdfPath = path; pdfName = name; go("pdf") }, ::back)
                "pdf" -> AcademyPdfViewerScreen(pdfPath, pdfName, ::back)
                "academia_aulas_admin", "aulas_aluno" -> AcademyLessonsScreen(policial, route == "academia_aulas_admin", { go("aula_criar") }, { aula = it; go("aula_detalhe") })
                "aula_criar" -> AcademyLessonFormScreen(policial, ::back, ::back)
                "aula_detalhe" -> AcademyLessonDetailScreen(aula, "academia_aulas_admin" in stack, { aulaId = it; go("chamada") }, ::back)
                "chamada" -> AcademyRollCallScreen(aulaId, ::back)
                "academia_frequencia" -> { TextButton(onClick = { go("aulas_aluno") }) { Text("Consultar aulas") }; AcademyAttendanceScreen(policial, ::back) }
                "academia_questoes" -> AcademyQuestionsScreen(policial, { go("questao_criar") }, { questaoId = it; go("questao_detalhe") })
                "questao_criar" -> AcademyQuestionCreateScreen(policial, { questaoId = it; replace("questao_detalhe") }, ::back)
                "questao_detalhe" -> AcademyQuestionDetailScreen(questaoId, ::back)
                "academia_provas_admin", "academia_recuperacao" -> AcademyExamsScreen(policial, { go("prova_criar") }, { provaId = it; go("prova_detalhe") })
                "prova_criar" -> AcademyExamCreateScreen(policial, { provaId = it; replace("prova_detalhe") }, ::back)
                "prova_detalhe" -> AcademyExamDetailScreen(provaId, ::go, ::back)
                "academia_prova_config" -> AcademyExamConfigScreen(provaId, ::back, ::back)
                "academia_prova_questoes" -> AcademyExamQuestionsScreen(provaId, ::back, ::back)
                "academia_prova_turmas" -> AcademyExamClassesScreen(provaId, ::back, ::back)
                "academia_prova_recuperacao" -> AcademyRecoveryLinkScreen(provaId, ::back, ::back)
                "academia_minhas_provas" -> AcademyStudentExamsScreen(policial, { tentativaId = it; go("tentativa") }, { go("academia_historico_provas") }, ::back)
                "tentativa" -> AcademyExamAttemptScreen(tentativaId, { replace("academia_historico_provas") }, ::back)
                "academia_historico_provas" -> AcademyExamHistoryScreen(policial, ::back)
                "academia_boletim" -> AcademyReportScreen(policial, onBack = ::back)
                "boletim_admin" -> AcademyReportScreen(policial, matriculaId, true, ::back)
                "academia_formaturas" -> AcademyGraduationScreen(policial, { matriculaId = it; go("formatura_detalhe") }, ::back)
                "formatura_detalhe" -> AcademyGraduationDetailScreen(matriculaId, ::back)
                "academia_certificados", "academia_certificados_admin" -> AcademyCertificatesScreen(policial, route == "academia_certificados_admin", { go("verificar") }, ::back)
                "verificar" -> AcademyCertificateVerifyScreen(::back)
                else -> { Text("Tela indisponível."); TextButton(onClick = { back() }) { Text("Voltar") } }
            }
        }
    }
}
