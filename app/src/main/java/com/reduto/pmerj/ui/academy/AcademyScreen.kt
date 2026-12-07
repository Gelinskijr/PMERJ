package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*

@Composable
fun AcademyScreen(
    policial: Policial,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current

    var allowed by remember(policial.id) {
        mutableStateOf<Set<String>>(emptySet())
    }

    var enrollment by remember(policial.id) {
        mutableStateOf<AcademyEnrollment?>(null)
    }

    var loading by remember(policial.id) {
        mutableStateOf(true)
    }

    var error by remember(policial.id) {
        mutableStateOf<String?>(null)
    }

    var enrollmentError by remember(policial.id) {
        mutableStateOf<String?>(null)
    }

    var reload by remember {
        mutableStateOf(0)
    }

    LaunchedEffect(policial.id, reload) {

        loading = true
        error = null
        enrollmentError = null
        allowed = emptySet()
        enrollment = null

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            error = "Sessão expirada."
        } else {

            val result = PermissionService.minhasPermissoes(token)

            if (!result.success) {
                error = result.message
            } else {

                allowed = result.data.orEmpty()
                    .filter { it.permitido == true }
                    .map { it.codigo }
                    .toSet()

                if ("academia.ver" !in allowed) {
                    error = "Você não possui acesso à Academia."
                } else {

                    val matricula =
                        AcademyService.minhaMatricula(token)

                    if (matricula.success) {
                        enrollment = matricula.data.orEmpty()
                            .firstOrNull()
                    } else {
                        enrollmentError = matricula.message
                    }
                }
            }
        }

        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        AcademyHeader(
            title = "Academia Policial",
            description = "Formação, conhecimento e disciplina."
        )

        if (loading) {

            AcademyLoading()

        } else if (error != null) {

            AcademyError(
                message = error.orEmpty(),
                onRetry = { reload++ }
            )

        } else {

            val matricula = enrollment

            AcademyCard {

                Text(
                    text = policial.nome,
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "${policial.patente} • ${policial.matricula}",
                    color = AcademySilver,
                    fontSize = 13.sp
                )

                if (matricula != null) {

                    HorizontalDivider(
                        color = AcademySilver.copy(alpha = 0.15f)
                    )

                    Text(
                        text = matricula.turmaNome,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )

                    AcademyStatus(matricula.situacao)

                    Text(
                        text = "Coordenação: ${matricula.coordenadorNome}",
                        color = AcademySilver,
                        fontSize = 12.sp
                    )

                } else if (enrollmentError == null) {

                    Text(
                        text = "Nenhuma matrícula acadêmica encontrada.",
                        color = AcademySilver,
                        fontSize = 12.sp
                    )
                }
            }

            if (enrollmentError != null) {
                AcademyError(
                    message = enrollmentError.orEmpty(),
                    onRetry = { reload++ }
                )
            }

            AcademySection("Portal acadêmico")

            AcademyOption(
                title = "Biblioteca digital",
                description = "Apostilas e materiais de estudo",
                icon = Icons.Default.List,
                onClick = {
                    onNavigate("academia_biblioteca")
                }
            )

            if (matricula != null) {

                AcademyOption(
                    title = "Minha formação",
                    description = "Informações da turma e matrícula",
                    icon = Icons.Default.Person,
                    onClick = {
                        onNavigate("academia_aluno")
                    }
                )

                AcademyOption(
                    title = "Aulas e frequência",
                    description = "Cronograma e presença acadêmica",
                    icon = Icons.Default.DateRange,
                    onClick = {
                        onNavigate("academia_frequencia")
                    }
                )

                if ("academia.realizar_provas" in allowed) {

                    AcademyOption(
                        title = "Minhas provas",
                        description = "Avaliações teóricas e recuperação",
                        icon = Icons.Default.Edit,
                        accent = AcademyYellow,
                        onClick = {
                            onNavigate("academia_minhas_provas")
                        }
                    )

                    AcademyOption(
                        title = "Histórico de avaliações",
                        description = "Tentativas e resultados",
                        icon = Icons.Default.List,
                        onClick = {
                            onNavigate("academia_historico_provas")
                        }
                    )
                }

                AcademyOption(
                    title = "Boletim acadêmico",
                    description = "Notas e desempenho na formação",
                    icon = Icons.Default.Info,
                    accent = AcademyGreen,
                    onClick = {
                        onNavigate("academia_boletim")
                    }
                )
            }

            AcademyOption(
                title = "Meus certificados",
                description = "Documentos de formação policial",
                icon = Icons.Default.CheckCircle,
                accent = AcademyGreen,
                onClick = {
                    onNavigate("academia_certificados")
                }
            )

            val managementPermissions = setOf(
                "academia.gerenciar",
                "academia.turmas",
                "academia.instrutores",
                "academia.matricular",
                "academia.materiais",
                "academia.aulas",
                "academia.frequencia",
                "academia.questoes",
                "academia.provas",
                "academia.notas",
                "academia.recuperacao",
                "academia.formar",
                "academia.certificados"
            )

            if (allowed.any { it in managementPermissions }) {

                AcademySection("Gestão acadêmica")

                AcademyOption(
                    title = "Painel administrativo",
                    description = "Gerenciamento da formação policial",
                    icon = Icons.Default.Settings,
                    onClick = {
                        onNavigate("academia_admin")
                    }
                )
            }
        }
    }
}
