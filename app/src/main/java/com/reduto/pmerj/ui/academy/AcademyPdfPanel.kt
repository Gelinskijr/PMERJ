package com.reduto.pmerj.ui.academy

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.reduto.pmerj.data.*
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
internal fun AcademyPdfPanel(
    material: JSONObject,
    podeEditar: Boolean,
    onRefresh: () -> Unit,
    onOpenPdf: (String, String) -> Unit,
    onBusyChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val materialId = material.optString("id")

    val caminho = material.optString("arquivo_caminho")
        .takeUnless {
            it.isBlank() || it == "null"
        }

    val nome = material.optString("arquivo_nome")
        .takeUnless {
            it.isBlank() || it == "null"
        } ?: "Documento.pdf"

    val tamanho = material.optLong("arquivo_tamanho")

    val confirmado =
        material.optBoolean("arquivo_confirmado")

    val removendo =
        material.optBoolean("arquivo_removendo")

    var busy by remember(materialId) {
        mutableStateOf(false)
    }

    var erro by remember(materialId) {
        mutableStateOf<String?>(null)
    }

    var mensagem by remember(materialId) {
        mutableStateOf<String?>(null)
    }

    var confirmarRemocao by remember {
        mutableStateOf(false)
    }

    fun executar(
        operacao: suspend (String) -> PermissionResult<Boolean>
    ) {
        if (busy) return

        busy = true
        onBusyChanged(true)
        erro = null
        mensagem = null

        scope.launch {
            try {
                val token =
                    SessionManager.getAccessToken(context)

                if (token.isNullOrBlank()) {
                    erro = "Sessão expirada."
                } else {
                    val result = operacao(token)

                    if (result.success) {
                        mensagem = result.message
                    } else {
                        erro = result.message
                    }
                }
            } finally {
                busy = false
                onBusyChanged(false)
                onRefresh()
            }
        }
    }

    val seletor = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->

        if (uri != null && !busy && podeEditar) {

            executar { token ->

                val leitura = AcademyPdfReader.ler(
                    context,
                    uri
                )

                val arquivo = leitura.data

                if (
                    !leitura.success ||
                    arquivo == null
                ) {
                    PermissionResult(
                        false,
                        leitura.message
                    )
                } else {
                    AcademyPdfManager.enviar(
                        token,
                        materialId,
                        arquivo
                    )
                }
            }
        }
    }

    AcademySection("Documento PDF")

    AcademyCard {

        Icon(
            imageVector = Icons.Default.List,
            contentDescription = null,
            tint = AcademyBlue,
            modifier = Modifier.size(32.dp)
        )

        if (caminho == null) {

            Text(
                "Nenhum documento anexado",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Arquivos PDF de até 20 MiB.",
                color = AcademySilver
            )

            if (podeEditar) {
                Button(
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        seletor.launch("application/pdf")
                    }
                ) {
                    Text("Selecionar documento")
                }
            }

        } else {

            Text(
                nome,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Text(
                "${tamanho / 1024} KB",
                color = AcademySilver
            )

            Text(
                when {
                    removendo -> "REMOÇÃO PENDENTE"
                    confirmado -> "DOCUMENTO CONFIRMADO"
                    else -> "AGUARDANDO CONFIRMAÇÃO"
                },
                color = if (
                    confirmado && !removendo
                ) {
                    AcademyGreen
                } else {
                    AcademyYellow
                },
                fontWeight = FontWeight.Bold
            )

            if (confirmado && !removendo) {
                Button(
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onOpenPdf(caminho, nome)
                    }
                ) {
                    Text("Abrir documento")
                }
            }

            if (podeEditar) {

                if (!confirmado && !removendo) {

                    Text(
                        "Se o envio foi interrompido, tente confirmar o arquivo. Caso não exista no armazenamento, remova a reserva e envie novamente.",
                        color = AcademySilver
                    )

                    OutlinedButton(
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            executar { token ->
                                AcademyPdfManager.confirmar(
                                    token,
                                    materialId
                                )
                            }
                        }
                    ) {
                        Text("Tentar confirmar arquivo")
                    }
                }

                OutlinedButton(
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        confirmarRemocao = true
                    }
                ) {
                    Text(
                        if (removendo) {
                            "Continuar remoção"
                        } else {
                            "Remover documento"
                        },
                        color = AcademyRed
                    )
                }
            }
        }

        if (busy) {
            AcademyLoading(
                "Processando documento..."
            )
        }

        erro?.let {
            Text(it, color = AcademyRed)
        }

        mensagem?.let {
            Text(it, color = AcademyGreen)
        }
    }

    if (confirmarRemocao) {
        AlertDialog(
            onDismissRequest = {
                confirmarRemocao = false
            },
            title = {
                Text("Remover documento?")
            },
            text = {
                Text(
                    "O arquivo será removido do armazenamento. O material acadêmico continuará existindo."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarRemocao = false

                        executar { token ->
                            AcademyPdfManager.remover(
                                token,
                                materialId
                            )
                        }
                    }
                ) {
                    Text(
                        "Remover",
                        color = AcademyRed
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        confirmarRemocao = false
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
