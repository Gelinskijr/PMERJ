package com.reduto.pmerj.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import java.io.ByteArrayOutputStream

data class SelectedEvidenceImage(
    val nomeArquivo: String,
    val tipoMime: String,
    val tamanhoBytes: Long,
    val bytes: ByteArray
)

object EvidenceImageReader {

    suspend fun read(
        context: Context,
        uri: Uri
    ): OccurrenceResult<SelectedEvidenceImage> =
        withContext(Dispatchers.IO) {

            try {

                val resolver = context.contentResolver

                val tipoMime = resolver.getType(uri)
                    ?.lowercase()
                    ?: ""

                if (
                    tipoMime !in
                    OccurrenceLimits.formatosPermitidos
                ) {
                    return@withContext OccurrenceResult(
                        false,
                        "Selecione uma imagem JPG, PNG ou WEBP."
                    )
                }

                var nomeArquivo = "print"
                var tamanhoInformado = -1L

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

                        val tamanhoIndex = cursor.getColumnIndex(
                            OpenableColumns.SIZE
                        )

                        if (
                            nomeIndex >= 0 &&
                            !cursor.isNull(nomeIndex)
                        ) {
                            nomeArquivo =
                                cursor.getString(nomeIndex)
                        }

                        if (
                            tamanhoIndex >= 0 &&
                            !cursor.isNull(tamanhoIndex)
                        ) {
                            tamanhoInformado =
                                cursor.getLong(tamanhoIndex)
                        }
                    }
                }

                if (
                    tamanhoInformado >
                    OccurrenceLimits.MAX_IMAGEM_BYTES
                ) {
                    return@withContext OccurrenceResult(
                        false,
                        "A imagem excede o limite de 5 MB."
                    )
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

                            if (
                                total >
                                OccurrenceLimits.MAX_IMAGEM_BYTES
                            ) {
                                return@withContext OccurrenceResult(
                                    false,
                                    "A imagem excede o limite de 5 MB."
                                )
                            }

                            output.write(buffer, 0, count)
                        }

                        output.toByteArray()
                    }

                if (bytes == null || bytes.isEmpty()) {
                    return@withContext OccurrenceResult(
                        false,
                        "Não foi possível ler a imagem."
                    )
                }

                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }

                BitmapFactory.decodeByteArray(
                    bytes,
                    0,
                    bytes.size,
                    options
                )

                if (
                    options.outWidth <= 0 ||
                    options.outHeight <= 0 ||
                    options.outMimeType != tipoMime
                ) {
                    return@withContext OccurrenceResult(
                        false,
                        "Imagem inválida ou corrompida."
                    )
                }

                nomeArquivo = nomeArquivo
                    .replace("/", "_")
                    .replace("\\", "_")
                    .trim()
                    .take(255)
                    .ifBlank { "print" }

                OccurrenceResult(
                    success = true,
                    message = "Imagem selecionada.",
                    data = SelectedEvidenceImage(
                        nomeArquivo = nomeArquivo,
                        tipoMime = tipoMime,
                        tamanhoBytes = bytes.size.toLong(),
                        bytes = bytes
                    )
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                OccurrenceResult(
                    false,
                    "Não foi possível carregar a imagem."
                )
            }
        }
}
