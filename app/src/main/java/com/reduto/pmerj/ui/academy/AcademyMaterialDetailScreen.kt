package com.reduto.pmerj.ui.academy

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
fun AcademyMaterialDetailScreen(
    policial: Policial,
    materialId: String,
    onOpenPdf: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var material by remember(materialId) {
        mutableStateOf<JSONObject?>(null)
    }

    var titulo by remember { mutableStateOf("") }
    var descricao by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("apostila") }
    var conteudo by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }

    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var pdfBusy by remember { mutableStateOf(false) }
    var editando by remember { mutableStateOf(false) }
    var podeArquivar by remember { mutableStateOf(false) }
    var acao by remember { mutableStateOf<String?>(null) }
    var erro by remember { mutableStateOf<String?>(null) }
    var mensagem by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    val ocupado = saving || pdfBusy || loading

    val categorias = listOf(
        "apostila", "regulamento", "comunicacao",
        "procedimento", "video", "outros"
    )

    BackHandler {
        if (!ocupado) {
            if (editando) acao = "descartar"
            else onBack()
        }
    }

    LaunchedEffect(policial.id, materialId, reload) {
        loading = true
        erro = null
        podeArquivar = false

        val token = SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            material = null
            erro = "Sessão expirada."
        } else {
            val result = AcademyMaterialService.consultarMaterial(
                token, materialId
            )

            val item = result.data

            if (result.success && item != null) {
                material = item
                titulo = academyDetailText(item, "titulo")
                descricao = academyDetailText(item, "descricao")
                categoria = academyDetailText(item, "categoria")
                conteudo = academyDetailText(item, "conteudo")
                link = academyDetailText(item, "link_externo")

                if (item.optString("situacao") == "publicado") {
                    val lista = AcademyMaterialService.listarMateriais(
                        token = token,
                        turmaId = academyDetailText(
                            item, "turma_id"
                        ).ifBlank { null },
                        busca = titulo,
                        limite = 50
                    )

                    podeArquivar = lista.success &&
                        lista.data.orEmpty().any {
                            it.optString("id") == materialId &&
                            it.optBoolean("pode_arquivar")
                        }
                }
            } else {
                material = null
                erro = result.message
            }
        }

        loading = false
    }

    fun executar(
        operacao: suspend (String) -> PermissionResult<*>
    ) {
        if (ocupado) return

        saving = true
        erro = null
        mensagem = null

        scope.launch {
            try {
                val token = SessionManager.getAccessToken(context)

                if (token.isNullOrBlank()) {
                    erro = "Sessão expirada."
                } else {
                    val result = operacao(token)

                    if (result.success) {
                        editando = false
                        mensagem = "Operação realizada com sucesso."
                        reload++
                    } else {
                        erro = result.message
                    }
                }
            } finally {
                saving = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AcademyHeader(
            title = "Material acadêmico",
            description = "Biblioteca Digital da PMERJ"
        )

        val atual = material

        if (loading) {
            AcademyLoading()
        } else if (atual == null) {
            AcademyError(
                message = erro ?: "Material indisponível.",
                onRetry = { reload++ }
            )
        } else {
            val tipo = atual.optString("tipo")
            val podeEditar = atual.optBoolean("pode_editar")

            AcademyCard {
                Text(
                    academyMaterialCategory(
                        atual.optString("categoria")
                    ),
                    color = AcademyBlue
                )

                Text(
                    atual.optString("titulo"),
                    fontWeight = FontWeight.Bold
                )

                AcademyStatus(atual.optString("situacao"))

                Text(atual.optString("descricao"))

                HorizontalDivider()

                Text(
                    "Autor: ${atual.optString("autor_nome")}",
                    color = AcademySilver
                )

                Text(
                    academyMaterialType(tipo),
                    color = AcademySilver
                )

                Text(
                    academyDetailText(atual, "turma_nome")
                        .ifBlank { "Material institucional" },
                    color = AcademySilver
                )
            }

            erro?.let { Text(it, color = AcademyRed) }
            mensagem?.let { Text(it, color = AcademyGreen) }

            if (editando && podeEditar) {
                AcademySection("Editar material")

                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it.take(150) },
                    label = { Text("Título") },
                    enabled = !ocupado,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it.take(2000) },
                    label = { Text("Descrição") },
                    minLines = 3,
                    enabled = !ocupado,
                    modifier = Modifier.fillMaxWidth()
                )

                AcademySelectField(
                    label = "Categoria",
                    selected = categoria,
                    options = categorias.map {
                        it to academyMaterialCategory(it)
                    },
                    enabled = !ocupado,
                    onSelected = { categoria = it }
                )

                if (tipo == "texto") {
                    OutlinedTextField(
                        value = conteudo,
                        onValueChange = { conteudo = it },
                        label = { Text("Conteúdo da apostila") },
                        minLines = 8,
                        enabled = !ocupado,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (tipo == "link") {
                    OutlinedTextField(
                        value = link,
                        onValueChange = { link = it.take(2000) },
                        label = { Text("Endereço HTTPS") },
                        enabled = !ocupado,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    enabled = !ocupado && titulo.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (
                            tipo == "link" &&
                            link.isNotBlank() &&
                            !academyDetailHttps(link.trim())
                        ) {
                            erro = "Informe um endereço HTTPS válido."
                        } else {
                            executar { token ->
                                AcademyMaterialService.editarMaterial(
                                    token,
                                    materialId,
                                    titulo.trim(),
                                    descricao.trim(),
                                    categoria,
                                    if (tipo == "texto")
                                        conteudo.trim() else null,
                                    if (tipo == "link")
                                        link.trim() else null
                                )
                            }
                        }
                    }
                ) {
                    Text("Salvar alterações")
                }

                OutlinedButton(
                    enabled = !ocupado,
                    onClick = { acao = "descartar" },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancelar edição")
                }
            } else {
                when (tipo) {
                    "pdf" -> AcademyPdfPanel(
                        material = atual,
                        podeEditar = podeEditar && !saving,
                        onRefresh = { reload++ },
                        onOpenPdf = onOpenPdf,
                        onBusyChanged = { pdfBusy = it }
                    )

                    "texto" -> {
                        AcademySection("Conteúdo")

                        AcademyCard {
                            Text(
                                academyDetailText(atual, "conteudo")
                                    .ifBlank {
                                        "Nenhum conteúdo adicionado."
                                    }
                            )
                        }
                    }

                    "link" -> {
                        val endereco = academyDetailText(
                            atual, "link_externo"
                        )

                        AcademyCard {
                            Text(
                                endereco.ifBlank {
                                    "Nenhum link adicionado."
                                }
                            )

                            if (academyDetailHttps(endereco)) {
                                Button(
                                    enabled = !ocupado,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        try {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse(endereco)
                                                )
                                            )
                                        } catch (e: Exception) {
                                            erro = "Não foi possível abrir o link."
                                        }
                                    }
                                ) {
                                    Text("Abrir link externo")
                                }
                            }
                        }
                    }
                }

                if (podeEditar) {
                    AcademySection("Administração")

                    OutlinedButton(
                        enabled = !ocupado,
                        onClick = { editando = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Editar material")
                    }

                    val pronto = when (tipo) {
                        "pdf" ->
                            atual.optBoolean("arquivo_confirmado") &&
                            !atual.optBoolean("arquivo_removendo")

                        "texto" ->
                            academyDetailText(atual, "conteudo")
                                .isNotBlank()

                        "link" ->
                            academyDetailHttps(
                                academyDetailText(atual, "link_externo")
                            )

                        else -> false
                    }

                    Button(
                        enabled = pronto && !ocupado,
                        onClick = { acao = "publicar" },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Publicar material")
                    }

                    if (!pronto) {
                        Text(
                            "Adicione o conteúdo antes de publicar.",
                            color = AcademyYellow
                        )
                    }
                }

                if (podeArquivar) {
                    OutlinedButton(
                        enabled = !ocupado,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            motivo = ""
                            acao = "arquivar"
                        }
                    ) {
                        Text("Arquivar material", color = AcademyRed)
                    }
                }

                OutlinedButton(
                    enabled = !ocupado,
                    onClick = { reload++ },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Atualizar informações")
                }
            }
        }

        OutlinedButton(
            enabled = !ocupado,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (editando) acao = "descartar"
                else onBack()
            }
        ) {
            Text("Voltar")
        }
    }

    val acaoAtual = acao

    if (acaoAtual != null) {
        AlertDialog(
            onDismissRequest = { acao = null },
            title = {
                Text(
                    when (acaoAtual) {
                        "publicar" -> "Publicar material?"
                        "arquivar" -> "Arquivar material?"
                        else -> "Descartar alterações?"
                    }
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        when (acaoAtual) {
                            "publicar" ->
                                "O conteúdo ficará disponível aos destinatários autorizados."

                            "arquivar" ->
                                "O material sairá da biblioteca regular."

                            else ->
                                "As alterações não salvas serão descartadas."
                        }
                    )

                    if (acaoAtual == "arquivar") {
                        OutlinedTextField(
                            value = motivo,
                            onValueChange = { motivo = it.take(2000) },
                            label = { Text("Motivo do arquivamento") },
                            minLines = 3
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !ocupado &&
                        (acaoAtual != "arquivar" ||
                            motivo.trim().length >= 10),
                    onClick = {
                        acao = null

                        when (acaoAtual) {
                            "descartar" -> {
                                editando = false
                                reload++
                            }

                            "publicar" -> executar { token ->
                                AcademyMaterialService.publicarMaterial(
                                    token, materialId
                                )
                            }

                            "arquivar" -> executar { token ->
                                AcademyMaterialService.arquivarMaterial(
                                    token, materialId, motivo.trim()
                                )
                            }
                        }
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { acao = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

private fun academyDetailText(
    item: JSONObject,
    campo: String
): String {
    return item.optString(campo)
        .takeUnless { it == "null" }
        .orEmpty()
}

private fun academyDetailHttps(
    endereco: String
): Boolean {
    return try {
        val uri = Uri.parse(endereco)

        uri.scheme.equals("https", true) &&
            !uri.host.isNullOrBlank() &&
            uri.userInfo == null &&
            endereco.none {
                it.isWhitespace() || it.isISOControl()
            }
    } catch (e: Exception) {
        false
    }
}
