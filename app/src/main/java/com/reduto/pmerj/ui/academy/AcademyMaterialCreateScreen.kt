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
fun AcademyMaterialCreateScreen(
    policial: Policial,
    onCreated: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var titulo by remember { mutableStateOf("") }
    var descricao by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("apostila") }
    var tipo by remember { mutableStateOf("pdf") }
    var turmaId by remember { mutableStateOf<String?>(null) }

    var turmas by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }

    var admin by remember { mutableStateOf(false) }
    var autorizado by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    val categorias = listOf(
        "apostila",
        "regulamento",
        "comunicacao",
        "procedimento",
        "video",
        "outros"
    )

    LaunchedEffect(policial.id, reload) {
        loading = true
        autorizado = false
        erro = null
        turmaId = null
        turmas = emptyList()

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {
            val permissions =
                PermissionService.minhasPermissoes(token)

            if (!permissions.success) {
                erro = permissions.message
            } else {
                val allowed = permissions.data.orEmpty()
                    .filter { it.permitido == true }
                    .map { it.codigo }
                    .toSet()

                admin = "academia.gerenciar" in allowed

                if (!allowed.containsAll(
                    setOf(
                        "academia.ver",
                        "academia.materiais"
                    )
                )) {
                    erro = "Acesso negado."
                } else {
                    val result =
                        AcademyClassService.listarTurmas(
                            token, false
                        )

                    if (result.success) {
                        turmas = result.data.orEmpty()
                            .filter {
                                it.optString("situacao") in setOf(
                                    "planejamento",
                                    "em_formacao"
                                )
                            }

                        autorizado = true
                    } else {
                        erro = result.message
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
            title = "Novo material",
            description = "Cadastro de conteúdo acadêmico."
        )

        if (loading) {
            AcademyLoading()
        } else if (!autorizado) {
            AcademyError(
                message = erro ?: "Acesso negado.",
                onRetry = { reload++ }
            )
        } else {

            OutlinedTextField(
                value = titulo,
                onValueChange = { titulo = it.take(150) },
                label = { Text("Título do material") },
                singleLine = true,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = descricao,
                onValueChange = {
                    descricao = it.take(2000)
                },
                label = { Text("Descrição") },
                minLines = 3,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            )

            AcademySelectField(
                label = "Categoria",
                selected = categoria,
                options = categorias.map {
                    it to academyMaterialCategory(it)
                },
                enabled = !saving,
                onSelected = { categoria = it }
            )

            AcademySelectField(
                label = "Formato",
                selected = tipo,
                options = listOf(
                    "pdf" to "Documento PDF",
                    "texto" to "Material de leitura",
                    "link" to "Link externo"
                ),
                enabled = !saving,
                onSelected = { tipo = it }
            )

            val destinos =
                mutableListOf<Pair<String, String>>()

            if (admin) {
                destinos.add(
                    "" to "Material institucional"
                )
            }

            turmas.forEach { turma ->
                destinos.add(
                    turma.optString("id") to
                        turma.optString("nome")
                )
            }

            AcademySelectField(
                label = "Destinatários",
                selected = turmaId ?: "",
                options = destinos,
                enabled = !saving,
                onSelected = {
                    turmaId = it.ifBlank { null }
                }
            )

            AcademyCard {
                Text(
                    "Publicação em duas etapas",
                    color = AcademyBlue
                )

                Text(
                    "O material será criado como rascunho. Depois você poderá adicionar o conteúdo e publicar.",
                    color = AcademySilver
                )
            }

            erro?.let {
                Text(it, color = AcademyRed)
            }

            Button(
                enabled = !saving &&
                    titulo.isNotBlank() &&
                    (admin || turmaId != null),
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
                                    AcademyMaterialService.criarMaterial(
                                        token,
                                        turmaId,
                                        titulo.trim(),
                                        descricao.trim(),
                                        categoria,
                                        tipo
                                    )

                                val id = result.data

                                if (
                                    result.success &&
                                    !id.isNullOrBlank()
                                ) {
                                    onCreated(id)
                                } else {
                                    erro = result.message
                                }
                            }
                        } finally {
                            saving = false
                        }
                    }
                }
            ) {
                Text(
                    if (saving) "Criando..."
                    else "Criar rascunho"
                )
            }
        }

        OutlinedButton(
            onClick = onBack,
            enabled = !saving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }
    }
}

@Composable
internal fun AcademySelectField(
    label: String,
    selected: String,
    options: List<Pair<String, String>>,
    enabled: Boolean = true,
    onSelected: (String) -> Unit
) {
    var expanded by remember {
        mutableStateOf(false)
    }

    Column {
        Text(
            label,
            color = AcademySilver
        )

        Box {
            OutlinedButton(
                enabled = enabled && options.isNotEmpty(),
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    options.firstOrNull {
                        it.first == selected
                    }?.second ?: "Selecionar"
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = {
                    expanded = false
                }
            ) {
                options.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item.second) },
                        onClick = {
                            expanded = false
                            onSelected(item.first)
                        }
                    )
                }
            }
        }
    }
}
