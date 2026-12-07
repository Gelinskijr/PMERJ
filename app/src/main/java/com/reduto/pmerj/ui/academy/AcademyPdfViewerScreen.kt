package com.reduto.pmerj.ui.academy

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reduto.pmerj.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun AcademyPdfViewerScreen(
    caminho: String,
    nome: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var documento by remember(caminho) {
        mutableStateOf<ByteArray?>(null)
    }

    var bitmap by remember(caminho) {
        mutableStateOf<Bitmap?>(null)
    }

    var pagina by remember(caminho) {
        mutableStateOf(0)
    }

    var totalPaginas by remember(caminho) {
        mutableStateOf(0)
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var renderizando by remember {
        mutableStateOf(false)
    }

    var erro by remember {
        mutableStateOf<String?>(null)
    }

    var reload by remember {
        mutableStateOf(0)
    }

    LaunchedEffect(caminho, reload) {

        loading = true
        erro = null
        documento = null
        bitmap = null
        pagina = 0
        totalPaginas = 0

        val token =
            SessionManager.getAccessToken(context)

        if (token.isNullOrBlank()) {
            erro = "Sessão expirada."
        } else {

            val result =
                AcademyPdfService.baixarPdf(
                    token,
                    caminho
                )

            if (result.success && result.data != null) {
                documento = result.data
            } else {
                erro = result.message
            }
        }

        loading = false
    }

    LaunchedEffect(documento, pagina) {

        val bytes = documento

        if (bytes != null) {

            renderizando = true
            erro = null
            bitmap = null

            try {

                val resultado = withContext(
                    Dispatchers.IO
                ) {

                    val arquivo = File.createTempFile(
                        "academia_",
                        ".pdf",
                        context.cacheDir
                    )

                    try {

                        arquivo.writeBytes(bytes)

                        val descriptor =
                            ParcelFileDescriptor.open(
                                arquivo,
                                ParcelFileDescriptor.MODE_READ_ONLY
                            )

                        val renderer = try {
                            PdfRenderer(descriptor)
                        } catch (e: Exception) {
                            descriptor.close()
                            throw e
                        }

                        renderer.use { pdf ->

                            require(pdf.pageCount > 0)

                            val indice = pagina.coerceIn(
                                0,
                                pdf.pageCount - 1
                            )

                            pdf.openPage(indice).use { page ->

                                val escala = minOf(
                                    1600f / page.width,
                                    2200f / page.height
                                )

                                val largura =
                                    (page.width * escala)
                                        .toInt()
                                        .coerceAtLeast(1)

                                val altura =
                                    (page.height * escala)
                                        .toInt()
                                        .coerceAtLeast(1)

                                val imagem =
                                    Bitmap.createBitmap(
                                        largura,
                                        altura,
                                        Bitmap.Config.ARGB_8888
                                    )

                                imagem.eraseColor(
                                    android.graphics.Color.WHITE
                                )

                                page.render(
                                    imagem,
                                    null,
                                    null,
                                    PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                                )

                                Pair(
                                    imagem,
                                    pdf.pageCount
                                )
                            }
                        }

                    } finally {
                        arquivo.delete()
                    }
                }

                bitmap = resultado.first
                totalPaginas = resultado.second

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                erro = "Não foi possível abrir este PDF. O documento pode estar protegido ou danificado."

            } finally {

                renderizando = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        AcademyHeader(
            title = "Leitor de documentos",
            description = nome
        )

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar à biblioteca")
        }

        when {

            loading -> {
                AcademyLoading(
                    "Baixando documento..."
                )
            }

            renderizando -> {
                AcademyLoading(
                    "Renderizando página..."
                )
            }

            erro != null -> {
                AcademyError(
                    message = erro.orEmpty(),
                    onRetry = { reload++ }
                )
            }

            bitmap != null -> {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.SpaceBetween,
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    TextButton(
                        enabled = pagina > 0,
                        onClick = { pagina-- }
                    ) {
                        Text("Anterior")
                    }

                    Text(
                        "${pagina + 1} / $totalPaginas",
                        color = AcademySilver
                    )

                    TextButton(
                        enabled = pagina + 1 < totalPaginas,
                        onClick = { pagina++ }
                    ) {
                        Text("Próxima")
                    }
                }

                bitmap?.let { imagem ->

                    Image(
                        bitmap = imagem.asImageBitmap(),
                        contentDescription =
                            "Página ${pagina + 1}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(
                                imagem.width.toFloat() /
                                    imagem.height.toFloat()
                            )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    OutlinedButton(
                        enabled = pagina > 0,
                        onClick = { pagina-- },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Anterior")
                    }

                    Button(
                        enabled = pagina + 1 < totalPaginas,
                        onClick = { pagina++ },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Próxima")
                    }
                }
            }
        }
    }
}
