package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*

@Composable
fun AcademyAdminScreen(
    policial: Policial,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current

    var allowed by remember(policial.id) {
        mutableStateOf<Set<String>>(emptySet())
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var reload by remember {
        mutableStateOf(0)
    }

    LaunchedEffect(policial.id, reload) {

        loading = true
        error = null
        allowed = emptySet()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            error = "Sessão expirada."
        } else {

            val result = PermissionService.minhasPermissoes(token)

            if (result.success) {

                allowed = result.data.orEmpty()
                    .filter { it.permitido == true }
                    .map { it.codigo }
                    .toSet()

                if ("academia.ver" !in allowed) {
                    error = "Acesso à Academia negado."
                }

            } else {
                error = result.message
            }
        }

        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        AcademyHeader(
            title = "Gestão acadêmica",
            description = "Administração da formação policial."
        )

        if (loading) {

            AcademyLoading()

        } else if (error != null) {

            AcademyError(
                message = error.orEmpty(),
                onRetry = { reload++ }
            )

        } else {

            val turmaPermissions = setOf(
                "academia.gerenciar",
                "academia.turmas",
                "academia.instrutores",
                "academia.matricular",
                "academia.notas",
                "academia.recuperacao",
                "academia.formar"
            )

            if (allowed.any { it in turmaPermissions }) {

                AcademySection("Organização acadêmica")

                AcademyOption(
                    title = "Gestão de turmas",
                    description = "Turmas, instrutores e alunos",
                    icon = Icons.Default.Person,
                    onClick = {
                        onNavigate("academia_turmas")
                    }
                )
            }

            if (
                "academia.materiais" in allowed ||
                "academia.aulas" in allowed ||
                "academia.frequencia" in allowed
            ) {

                AcademySection("Ensino e instrução")

                if ("academia.materiais" in allowed) {

                    AcademyOption(
                        title = "Gerenciar biblioteca",
                        description = "Publicar apostilas e conteúdos",
                        icon = Icons.Default.List,
                        onClick = {
                            onNavigate("academia_materiais_admin")
                        }
                    )
                }

                if (
                    "academia.aulas" in allowed ||
                    "academia.frequencia" in allowed
                ) {

                    AcademyOption(
                        title = "Gestão de aulas",
                        description = "Agendamento e controle de presença",
                        icon = Icons.Default.DateRange,
                        onClick = {
                            onNavigate("academia_aulas_admin")
                        }
                    )
                }
            }

            if (
                "academia.questoes" in allowed ||
                "academia.provas" in allowed ||
                "academia.recuperacao" in allowed
            ) {

                AcademySection("Avaliações")

                if ("academia.questoes" in allowed) {

                    AcademyOption(
                        title = "Banco de questões",
                        description = "Questões, alternativas e gabaritos",
                        icon = Icons.Default.Edit,
                        accent = AcademyYellow,
                        onClick = {
                            onNavigate("academia_questoes")
                        }
                    )
                }

                if ("academia.provas" in allowed) {

                    AcademyOption(
                        title = "Gerenciar provas",
                        description = "Avaliações teóricas e configurações",
                        icon = Icons.Default.List,
                        accent = AcademyYellow,
                        onClick = {
                            onNavigate("academia_provas_admin")
                        }
                    )
                }

                if (
                    "academia.recuperacao" in allowed &&
                    "academia.provas" in allowed
                ) {

                    AcademyOption(
                        title = "Recuperação acadêmica",
                        description = "Avaliações de recuperação",
                        icon = Icons.Default.Refresh,
                        onClick = {
                            onNavigate("academia_recuperacao")
                        }
                    )
                }
            }

            if (
                "academia.formar" in allowed ||
                "academia.certificados" in allowed
            ) {

                AcademySection("Conclusão da formação")

                if ("academia.formar" in allowed) {

                    AcademyOption(
                        title = "Formaturas",
                        description = "Análise dos requisitos de aprovação",
                        icon = Icons.Default.CheckCircle,
                        accent = AcademyGreen,
                        onClick = {
                            onNavigate("academia_formaturas")
                        }
                    )
                }

                if ("academia.certificados" in allowed) {

                    AcademyOption(
                        title = "Certificados institucionais",
                        description = "Consultar documentos emitidos",
                        icon = Icons.Default.Info,
                        accent = AcademyGreen,
                        onClick = {
                            onNavigate("academia_certificados_admin")
                        }
                    )
                }
            }
        }
    }
}
