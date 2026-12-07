package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import org.json.JSONArray
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.io.ByteArrayOutputStream

object AcademyPdfService {

    private const val BUCKET = "academia-materiais"

    private const val MAX_BYTES = 20 * 1024 * 1024

    private fun caminhoValido(caminho: String): Boolean {

        return caminho.length in 5..500 &&
            caminho.endsWith(".pdf", ignoreCase = true) &&
            caminho.split("/").all { parte ->
                parte.isNotBlank() &&
                    parte != "." &&
                    parte != ".." &&
                    parte.matches(
                        Regex("[a-zA-Z0-9_.-]+")
                    )
            }
    }

    private fun pdfValido(bytes: ByteArray): Boolean {

        if (bytes.size !in 5..MAX_BYTES) {
            return false
        }

        return bytes.copyOfRange(0, 5)
            .toString(Charsets.US_ASCII) == "%PDF-"
    }

    private suspend fun <T> storageRequest(
        token: String,
        endpoint: String,
        method: String,
        contentType: String? = null,
        body: ByteArray? = null,
        parser: (ByteArray) -> T
    ): PermissionResult<T> = withContext(Dispatchers.IO) {

        if (token.isBlank()) {
            return@withContext PermissionResult<T>(
                false,
                "Sessão expirada. Entre novamente."
            )
        }

        var connection: HttpsURLConnection? = null

        try {

            val conn = URL(
                "${SupabaseConfig.URL}/storage/v1/$endpoint"
            ).openConnection() as HttpsURLConnection

            connection = conn

            conn.requestMethod = method
            conn.connectTimeout = 15000
            conn.readTimeout = 60000
            conn.instanceFollowRedirects = false

            conn.setRequestProperty(
                "apikey",
                SupabaseConfig.KEY
            )

            conn.setRequestProperty(
                "Authorization",
                "Bearer $token"
            )

            if (contentType != null) {
                conn.setRequestProperty(
                    "Content-Type",
                    contentType
                )
            }

            if (method == "POST") {
                conn.setRequestProperty(
                    "x-upsert",
                    "false"
                )
            }

            if (body != null) {

                conn.doOutput = true

                conn.setFixedLengthStreamingMode(
                    body.size
                )

                conn.outputStream.use {
                    it.write(body)
                }
            }

            val status = conn.responseCode

            if (status !in 200..299) {

                val mensagem = when (status) {
                    401 -> "Sessão expirada."
                    403 -> "Acesso ao material negado."
                    404 -> "Arquivo não encontrado."
                    409 -> "O arquivo já existe."
                    413 -> "PDF acima do limite permitido."
                    429 -> "Muitas solicitações. Aguarde."
                    else -> "Falha no armazenamento ($status)."
                }

                return@withContext PermissionResult<T>(
                    false,
                    mensagem
                )
            }

            val response = conn.inputStream.use { input ->

                val output = ByteArrayOutputStream()

                val buffer = ByteArray(8192)

                var total = 0L

                while (true) {

                    val count = input.read(buffer)

                    if (count == -1) break

                    total += count

                    require(total <= MAX_BYTES.toLong())

                    output.write(buffer, 0, count)
                }

                output.toByteArray()
            }

            PermissionResult(
                true,
                "Operação realizada.",
                parser(response)
            )

        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {

            PermissionResult<T>(
                false,
                "Falha na transferência do PDF."
            )

        } finally {

            connection?.disconnect()
        }
    }

    suspend fun enviarPdf(
        token: String,
        caminho: String,
        bytes: ByteArray
    ): PermissionResult<Boolean> {

        if (!caminhoValido(caminho)) {
            return PermissionResult(
                false,
                "Caminho do arquivo inválido."
            )
        }

        if (!pdfValido(bytes)) {
            return PermissionResult(
                false,
                "PDF inválido ou acima de 20 MB."
            )
        }

        return storageRequest(
            token = token,
            endpoint = "object/$BUCKET/$caminho",
            method = "POST",
            contentType = "application/pdf",
            body = bytes
        ) {
            true
        }
    }

    suspend fun baixarPdf(
        token: String,
        caminho: String
    ): PermissionResult<ByteArray> {

        if (!caminhoValido(caminho)) {
            return PermissionResult(
                false,
                "Caminho do arquivo inválido."
            )
        }

        return storageRequest(
            token = token,
            endpoint = "object/authenticated/$BUCKET/$caminho",
            method = "GET"
        ) { bytes ->

            require(pdfValido(bytes))

            bytes
        }
    }

    suspend fun excluirPdf(
        token: String,
        caminho: String
    ): PermissionResult<Boolean> {

        if (!caminhoValido(caminho)) {
            return PermissionResult(
                false,
                "Caminho do arquivo inválido."
            )
        }

        val body = JSONObject()
            .put(
                "prefixes",
                JSONArray().put(caminho)
            )
            .toString()
            .toByteArray(Charsets.UTF_8)

        return storageRequest(
            token = token,
            endpoint = "object/$BUCKET",
            method = "DELETE",
            contentType = "application/json",
            body = body
        ) { response ->

            val removidos = JSONArray(
                response.toString(Charsets.UTF_8)
            )

            removidos.length() > 0
        }
    }
}
