package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.io.ByteArrayOutputStream

object EvidenceService {

    private const val BUCKET = "ocorrencias-evidencias"

    private val caminhoRegex = Regex(
        "^[a-fA-F0-9-]{36}/[a-fA-F0-9-]{36}/[a-fA-F0-9-]{36}\\.(jpg|png|webp)$"
    )

    private suspend fun <T> storageRequest(
        token: String,
        endpoint: String,
        method: String,
        contentType: String? = null,
        body: ByteArray? = null,
        parser: (ByteArray) -> T
    ): OccurrenceResult<T> = withContext(Dispatchers.IO) {

        if (token.isBlank()) {
            return@withContext OccurrenceResult<T>(
                false,
                "Sessão expirada. Entre novamente."
            )
        }

        var connection: HttpURLConnection? = null

        try {
            connection = (
                URL(
                    "${SupabaseConfig.URL}/storage/v1/$endpoint"
                ).openConnection() as HttpURLConnection
            ).apply {
                requestMethod = method
                connectTimeout = 15000
                readTimeout = 30000
                instanceFollowRedirects = false

                setRequestProperty(
                    "apikey",
                    SupabaseConfig.KEY
                )

                setRequestProperty(
                    "Authorization",
                    "Bearer $token"
                )

                if (contentType != null) {
                    setRequestProperty(
                        "Content-Type",
                        contentType
                    )
                }

                if (method == "POST") {
                    setRequestProperty("x-upsert", "false")
                }

                if (body != null) {
                    doOutput = true
                    setFixedLengthStreamingMode(body.size)
                }
            }

            if (body != null) {
                connection.outputStream.use {
                    it.write(body)
                }
            }

            val status = connection.responseCode

            if (status !in 200..299) {

                val message = when (status) {
                    401 -> "Sessão expirada."
                    403 -> "Acesso à evidência negado."
                    404 -> "Imagem não encontrada."
                    409 -> "A imagem já existe."
                    413 -> "Imagem acima do limite permitido."
                    else -> "Não foi possível acessar o armazenamento."
                }

                return@withContext OccurrenceResult<T>(
                    false,
                    message
                )
            }

            val response = connection.inputStream.use { input ->

                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0L

                while (true) {
                    val count = input.read(buffer)

                    if (count == -1) break

                    total += count

                    require(
                        total <= OccurrenceLimits.MAX_IMAGEM_BYTES
                    )

                    output.write(buffer, 0, count)
                }

                output.toByteArray()
            }

            OccurrenceResult(
                success = true,
                message = "Operação realizada com sucesso.",
                data = parser(response)
            )

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {
            OccurrenceResult<T>(
                false,
                "Falha na transferência da evidência."
            )

        } finally {
            connection?.disconnect()
        }
    }

    suspend fun enviarImagem(
        token: String,
        caminho: String,
        tipoMime: String,
        imagem: ByteArray
    ): OccurrenceResult<Boolean> {

        if (!caminhoRegex.matches(caminho)) {
            return OccurrenceResult(
                false,
                "Caminho da evidência inválido."
            )
        }

        if (tipoMime !in OccurrenceLimits.formatosPermitidos) {
            return OccurrenceResult(
                false,
                "Formato de imagem não permitido."
            )
        }

        if (
            imagem.isEmpty() ||
            imagem.size.toLong() >
                OccurrenceLimits.MAX_IMAGEM_BYTES
        ) {
            return OccurrenceResult(
                false,
                "Imagem inválida ou acima de 5 MB."
            )
        }

        return storageRequest(
            token = token,
            endpoint = "object/$BUCKET/$caminho",
            method = "POST",
            contentType = tipoMime,
            body = imagem
        ) {
            true
        }
    }

    suspend fun baixarImagem(
        token: String,
        caminho: String
    ): OccurrenceResult<ByteArray> {

        if (!caminhoRegex.matches(caminho)) {
            return OccurrenceResult(
                false,
                "Caminho da evidência inválido."
            )
        }

        return storageRequest(
            token = token,
            endpoint = "object/authenticated/$BUCKET/$caminho",
            method = "GET"
        ) { bytes ->
            require(bytes.isNotEmpty())
            bytes
        }
    }

    suspend fun excluirImagem(
        token: String,
        caminho: String
    ): OccurrenceResult<Boolean> {

        if (!caminhoRegex.matches(caminho)) {
            return OccurrenceResult(
                false,
                "Caminho da evidência inválido."
            )
        }

        val body = JSONObject().apply {
            put(
                "prefixes",
                JSONArray().put(caminho)
            )
        }

        return storageRequest(
            token = token,
            endpoint = "object/$BUCKET",
            method = "DELETE",
            contentType = "application/json",
            body = body.toString()
                .toByteArray(Charsets.UTF_8)
        ) { response ->
            JSONArray(
                response.toString(Charsets.UTF_8)
            )
            true
        }
    }
}
