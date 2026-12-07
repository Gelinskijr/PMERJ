package com.reduto.pmerj.ui.academy

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import org.json.JSONObject
import kotlinx.coroutines.delay

@Composable
fun AcademyLibraryScreen(
    policial: Policial,
    administrativo: Boolean,
    onCreate: () -> Unit,
    onOpenMaterial: (String) -> Unit
) {
    val context = LocalContext.current

    var materiais by remember {
        mutableStateOf<List<JSONObject>>(emptyList())
    }

    var busca by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf<String?>(null) }
    var filtroAberto by remember { mutableStateOf(false) }
    var incluirArquivados by remember { mutableStateOf(false) }
    var podeCriar by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var pagina by remember { mutableStateOf(0) }

    val limite = 30

    val categorias = listOf(
        "apostila",
        "regulamento",
        "comunicacao",
        "procedimento",
        "video",
        "outros"
    )

    LaunchedEffect(
        policial.id,
        administrativo,
        busca,
        categoria,
        incluirArquivados,
        pagina,
        reload
    ) {
        loading = true
        erro = null
        materiais = emptyList()
        podeCriar = false

        delay(250)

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

                if ("academia.ver" !in allowed) {
                    erro = "Acesso à biblioteca negado."
                } else if (
                    administrativo &&
                    "academia.materiais" !in allowed
                ) {
                    erro = "Acesso administrativo negado."
                } else {

                    podeCriar = administrativo &&
                        "academia.materiais" in allowed

                    val result =
                        AcademyMaterialService.listarMateriais(
                            token = token,
                            categoria = categoria,
                            busca = busca.trim(),
                            incluirArquivados =
                                administrativo && incluirArquivados,
                            limite = limite,
                            offset = pagina * limite
                        )

                    if (result.success) {
                        materiais = result.data.orEmpty()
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
            title = if (administrativo) {
                "Gestão da biblioteca"
            } else {
                "Biblioteca digital"
            },
            description = "Conhecimento e formação institucional."
        )

        if (podeCriar && !loading) {
            Button(
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = null
                )

                Spacer(Modifier.width(8.dp))

                Text("Novo material")
            }
        }

        OutlinedTextField(
            value = busca,
            onValueChange = {
                busca = it.take(150)
                pagina = 0
            },
            label = { Text("Pesquisar material") },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Box {
            OutlinedButton(
                onClick = { filtroAberto = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    categoria?.let {
                        academyMaterialCategory(it)
                    } ?: "Todas as categorias"
                )

                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = null
                )
            }

            DropdownMenu(
                expanded = filtroAberto,
                onDismissRequest = {
                    filtroAberto = false
                }
            ) {
                DropdownMenuItem(
                    text = { Text("Todas as categorias") },
                    onClick = {
                        categoria = null
                        pagina = 0
                        filtroAberto = false
                    }
                )

                categorias.forEach { item ->
                    DropdownMenuItem(
                        text = {
                            Text(academyMaterialCategory(item))
                        },
                        onClick = {
                            categoria = item
                            pagina = 0
                            filtroAberto = false
                        }
                    )
                }
            }
        }

        if (administrativo) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = incluirArquivados,
                    onCheckedChange = {
                        incluirArquivados = it
                        pagina = 0
                    }
                )

                Text(
                    "Incluir materiais arquivados",
                    color = AcademySilver
                )
            }
        }

        if (loading) {
            AcademyLoading("Carregando biblioteca...")
        } else if (erro != null) {
            AcademyError(
                message = erro.orEmpty(),
                onRetry = { reload++ }
            )
        } else {

            val visiveis = if (administrativo) {
                materiais
            } else {
                materiais.filter {
                    it.optString("situacao") == "publicado"
                }
            }

            if (visiveis.isEmpty()) {
                AcademyEmpty(
                    "Nenhum material encontrado",
                    "Não existem materiais para os filtros selecionados."
                )
            }

            visiveis.forEach { item ->
                AcademyMaterialItem(
                    material = item,
                    administrativo = administrativo,
                    onClick = {
                        val id = item.optString("id")

                        if (id.isNotBlank()) {
                            onOpenMaterial(id)
                        }
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    enabled = pagina > 0,
                    onClick = { pagina-- }
                ) {
                    Text("Anterior")
                }

                Text(
                    "Página ${pagina + 1}",
                    color = AcademySilver,
                    fontSize = 12.sp
                )

                TextButton(
                    enabled = materiais.size == limite,
                    onClick = { pagina++ }
                ) {
                    Text("Próxima")
                }
            }

            OutlinedButton(
                onClick = { reload++ },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Atualizar biblioteca")
            }
        }
    }
}

@Composable
private fun AcademyMaterialItem(
    material: JSONObject,
    administrativo: Boolean,
    onClick: () -> Unit
) {
    AcademyCard {

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when (
                    material.optString("tipo")
                ) {
                    "pdf" -> Icons.Default.List
                    "link" -> Icons.Default.Share
                    else -> Icons.Default.Info
                },
                contentDescription = null,
                tint = AcademyBlue,
                modifier = Modifier.size(28.dp)
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    academyMaterialCategory(
                        material.optString("categoria")
                    ),
                    color = AcademyBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    material.optString("titulo"),
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text(
            material.optString("descricao"),
            color = AcademySilver,
            fontSize = 13.sp
        )

        Text(
            "Formato: ${
                academyMaterialType(
                    material.optString("tipo")
                )
            }",
            color = AcademySilver,
            fontSize = 12.sp
        )

        Text(
            "Autor: ${material.optString("autor_nome")}",
            color = AcademySilver,
            fontSize = 12.sp
        )

        val turma = material.optString("turma_nome")

        Text(
            if (turma.isBlank() || turma == "null") {
                "Material institucional"
            } else {
                "Turma: $turma"
            },
            color = AcademySilver,
            fontSize = 12.sp
        )

        if (administrativo) {
            AcademyStatus(
                material.optString("situacao")
            )
        }

        OutlinedButton(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (administrativo) "Consultar material"
                else "Acessar conteúdo"
            )
        }
    }
}

internal fun academyMaterialCategory(
    value: String
): String {
    return when (value) {
        "apostila" -> "Apostila"
        "regulamento" -> "Regulamento"
        "comunicacao" -> "Comunicação"
        "procedimento" -> "Procedimento"
        "video" -> "Vídeo"
        "outros" -> "Outros"
        else -> value
    }
}

internal fun academyMaterialType(
    value: String
): String {
    return when (value) {
        "pdf" -> "Documento PDF"
        "texto" -> "Material de leitura"
        "link" -> "Link externo"
        else -> value
    }
}
