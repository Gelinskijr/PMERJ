package com.reduto.pmerj.ui.occurrences

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch

@Composable
fun OccurrenceScreen(
    onOpenOccurrence: (String) -> Unit
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var permissoes by remember {
        mutableStateOf<Set<String>>(emptySet())
    }

    var ocorrencias by remember {
        mutableStateOf<List<OccurrenceSummary>>(emptyList())
    }

    var filtro by remember {
        mutableStateOf(OccurrenceStatus.PUBLICADA)
    }

    var pesquisa by remember {
        mutableStateOf("")
    }

    var pagina by remember {
        mutableStateOf(0)
    }

    var carregando by remember {
        mutableStateOf(true)
    }

    var criando by remember {
        mutableStateOf(false)
    }

    var erro by remember {
        mutableStateOf<String?>(null)
    }

    var atualizar by remember {
        mutableStateOf(0)
    }

    val limite = 30

    val podeVisualizar =
        "ocorrencias.ver" in permissoes

    val podeRegistrar =
        "ocorrencias.registrar" in permissoes

    LaunchedEffect(filtro, pagina, atualizar) {

        carregando = true
        erro = null
        ocorrencias = emptyList()
        permissoes = emptySet()

        try {

            val token =
                SessionManager.getAccessToken(context)

            if (token.isNullOrBlank()) {
                erro = "Sessão expirada. Entre novamente."
                return@LaunchedEffect
            }

            val acesso =
                PermissionService.minhasPermissoes(token)

            if (!acesso.success || acesso.data == null) {
                erro = acesso.message
                return@LaunchedEffect
            }

            val autorizadas = acesso.data.orEmpty()
                .filter { it.permitido == true }
                .map { it.codigo }
                .toSet()

            permissoes = autorizadas

            val ver =
                "ocorrencias.ver" in autorizadas

            val registrar =
                "ocorrencias.registrar" in autorizadas

            if (!ver && !registrar) {
                erro = "Você não possui acesso às ocorrências."
                return@LaunchedEffect
            }

            if (
                filtro != OccurrenceStatus.RASCUNHO &&
                !ver
            ) {
                pagina = 0
                filtro = OccurrenceStatus.RASCUNHO
                return@LaunchedEffect
            }

            if (
                filtro == OccurrenceStatus.RASCUNHO &&
                !registrar
            ) {
                pagina = 0
                filtro = OccurrenceStatus.PUBLICADA
                return@LaunchedEffect
            }

            val resultado =
                OccurrenceService.listarOcorrencias(
                    token = token,
                    situacao = filtro,
                    limite = limite,
                    offset = pagina * limite
                )

            if (resultado.success) {
                ocorrencias = resultado.data.orEmpty()
            } else {
                erro = resultado.message
            }

        } finally {
            carregando = false
        }
    }

    val filtradas = ocorrencias.filter { item ->

        val termo = pesquisa.trim()

        termo.isBlank() ||
            item.protocolo.contains(termo, true) ||
            item.titulo.contains(termo, true) ||
            item.jogador.contains(termo, true) ||
            item.autorNome.contains(termo, true) ||
            item.autorPatente.contains(termo, true) ||
            item.localOcorrencia.contains(termo, true)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = "Mural institucional",
            color = OccurrenceWhite,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Registros operacionais da PMERJ",
            color = OccurrenceSilver,
            fontSize = 13.sp
        )

        if (podeRegistrar) {

            Button(
                onClick = {

                    criando = true
                    erro = null

                    scope.launch {

                        try {

                            val token =
                                SessionManager.getAccessToken(
                                    context
                                )

                            if (token.isNullOrBlank()) {
                                erro = "Sessão expirada."
                                return@launch
                            }

                            val resultado =
                                OccurrenceService.criarRascunho(
                                    token
                                )

                            val id = resultado.data

                            if (
                                resultado.success &&
                                id != null
                            ) {
                                onOpenOccurrence(id)
                            } else {
                                erro = resultado.message
                            }

                        } finally {
                            criando = false
                        }
                    }
                },
                enabled = !criando && !carregando,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OccurrenceBlue
                )
            ) {
                Text(
                    if (criando) {
                        "Criando ocorrência..."
                    } else {
                        "+ Nova ocorrência"
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            val filtros = buildList {

                if (podeVisualizar) {
                    add(
                        OccurrenceStatus.PUBLICADA to "Mural"
                    )
                }

                if (podeRegistrar) {
                    add(
                        OccurrenceStatus.RASCUNHO to "Rascunhos"
                    )
                }

                if (podeVisualizar) {
                    add(
                        OccurrenceStatus.ARQUIVADA to "Arquivo"
                    )
                }
            }

            filtros.forEach { (status, label) ->

                FilterChip(
                    selected = filtro == status,
                    onClick = {
                        pagina = 0
                        pesquisa = ""
                        filtro = status
                    },
                    enabled = !criando && !carregando,
                    label = {
                        Text(
                            text = label,
                            fontSize = 11.sp
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (podeVisualizar || podeRegistrar) {

            OutlinedTextField(
                value = pesquisa,
                onValueChange = {
                    pesquisa = it.take(150)
                },
                label = {
                    Text("Pesquisar ocorrência")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (pesquisa.isNotBlank()) {
                Text(
                    text = "Pesquisa nos registros desta página.",
                    color = OccurrenceSilver,
                    fontSize = 11.sp
                )
            }
        }

        OutlinedButton(
            onClick = { atualizar++ },
            enabled = !carregando && !criando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Atualizar registros")
        }

        if (carregando) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = OccurrenceBlue
                )
            }

        } else if (erro != null) {

            Text(
                text = erro.orEmpty(),
                color = OccurrenceRed,
                fontSize = 13.sp
            )

        } else if (filtradas.isEmpty()) {

            OccurrenceEmptyState(
                titulo = "Nenhuma ocorrência",
                descricao = if (pesquisa.isNotBlank()) {
                    "Nenhum registro corresponde à pesquisa."
                } else {
                    when (filtro) {
                        OccurrenceStatus.RASCUNHO ->
                            "Você não possui rascunhos nesta página."

                        OccurrenceStatus.ARQUIVADA ->
                            "Nenhuma ocorrência arquivada nesta página."

                        else ->
                            "Nenhuma ocorrência publicada nesta página."
                    }
                }
            )

        } else {

            filtradas.forEach { occurrence ->

                OccurrenceCard(
                    occurrence = occurrence,
                    onClick = {
                        if (!criando) {
                            onOpenOccurrence(occurrence.id)
                        }
                    }
                )
            }
        }

        if (
            !carregando &&
            (pagina > 0 || ocorrencias.size >= limite)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                TextButton(
                    onClick = { pagina-- },
                    enabled = pagina > 0 && !criando
                ) {
                    Text("Anterior")
                }

                Text(
                    text = "Página ${pagina + 1}",
                    color = OccurrenceSilver,
                    fontSize = 12.sp
                )

                TextButton(
                    onClick = { pagina++ },
                    enabled = ocorrencias.size >= limite &&
                        !criando
                ) {
                    Text("Próxima")
                }
            }
        }
    }
}
