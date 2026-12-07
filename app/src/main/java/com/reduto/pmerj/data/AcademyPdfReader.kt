package com.reduto.pmerj.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import java.io.ByteArrayOutputStream

data class AcademyPdfFile(
    val nome: String,
    val bytes: ByteArray
)

object AcademyPdfReader {

    private const val MAX_BYTES = 20 * 1024 * 1024

    suspend fun ler(
        context: Context,
        uri: Uri
    ): PermissionResult<AcademyPdfFile> =
        withContext(Dispatchers.IO) {

            try {

                val resolver = context.contentResolver

                var nome = "apostila.pdf"

                resolver.query(
                    uri,
                    arrayOf(
                        OpenableColumns.DISPLAY_NAME,
                        OpenableColumns.SIZE
                    ),
                    null,
                    null,
                    null
                )?.use { cursor ->

                    if (cursor.moveToFirst()) {

                        val nomeIndex = cursor.getColumnIndex(
                            OpenableColumns.DISPLAY_NAME
                        )

                        val sizeIndex = cursor.getColumnIndex(
                            OpenableColumns.SIZE
                        )

                        if (
                            nomeIndex >= 0 &&
                            !cursor.isNull(nomeIndex)
                        ) {
                            nome = cursor.getString(nomeIndex)
                        }

                        if (
                            sizeIndex >= 0 &&
                            !cursor.isNull(sizeIndex)
                        ) {

                            val tamanho = cursor.getLong(sizeIndex)

                            require(
                                tamanho <= MAX_BYTES.toLong()
                            )
                        }
                    }
                }

                nome = nome
                    .substringAfterLast('/')
                    .substringAfterLast('\\')
                    .replace(
                        Regex("[\\p{Cntrl}]"),
                        ""
                    )
                    .take(120)

                if (nome.isBlank()) {
                    nome = "apostila.pdf"
                }

                if (!nome.endsWith(".pdf", true)) {
                    nome += ".pdf"
                }

                val bytes = resolver.openInputStream(uri)
                    ?.use { input ->

                        val output = ByteArrayOutputStream()

                        val buffer = ByteArray(8192)

                        var total = 0L

                        while (true) {

                            val count = input.read(buffer)

                            if (count == -1) break

                            total += count

                            require(
                                total <= MAX_BYTES.toLong()
                            )

                            output.write(buffer, 0, count)
                        }

                        output.toByteArray()

                    } ?: error("Arquivo indisponível.")

                require(bytes.size >= 5)

                require(
                    bytes.copyOfRange(0, 5)
                        .toString(Charsets.US_ASCII) == "%PDF-"
                )

                PermissionResult(
                    true,
                    "PDF selecionado.",
                    AcademyPdfFile(
                        nome = nome,
                        bytes = bytes
                    )
                )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                PermissionResult<AcademyPdfFile>(
                    false,
                    "PDF inválido, indisponível ou acima de 20 MB."
                )
            }
        }
}
