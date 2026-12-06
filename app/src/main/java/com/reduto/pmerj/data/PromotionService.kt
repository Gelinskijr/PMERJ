package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.URL
import javax.net.ssl.HttpsURLConnection

object PromotionService {

    private suspend fun <T> request(
        token: String,
        endpoint: String,
        body: JSONObject,
        parse: (String) -> T
    ): PromotionResult<T> = withContext(Dispatchers.IO) {

        var connection: HttpsURLConnection? = null

        try {
            if (token.isBlank()) {
                return@withContext PromotionResult(
                    false,
                    "Sessão expirada. Entre novamente."
                )
            }

            connection = URL(
                "${SupabaseConfig.URL}/rest/v1/rpc/$endpoint"
            ).openConnection() as HttpsURLConnection

            connection.apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 30000
                instanceFollowRedirects = false
                doOutput = true

                setRequestProperty(
                    "apikey",
                    SupabaseConfig.KEY
                )

                setRequestProperty(
                    "Authorization",
                    "Bearer $token"
                )

                setRequestProperty(
                    "Content-Type",
                    "application/json"
                )

                setRequestProperty(
                    "Accept",
                    "application/json"
                )
            }

            connection.outputStream.use {
                it.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val status = connection.responseCode

            val response = (
                if (status in 200..299)
                    connection.inputStream
                else
                    connection.errorStream
            )?.bufferedReader()?.use {
                it.readText()
            }.orEmpty()

            if (status in 200..299) {
                PromotionResult(
                    true,
                    "Operação concluída.",
                    parse(response)
                )
            } else {
                val serverMessage = runCatching {
                    JSONObject(response)
                        .optString("message")
                }.getOrDefault("")

                val message = when (status) {
                    401 -> "Sessão expirada. Entre novamente."
                    403 -> "Acesso negado."
                    429 -> "Muitas solicitações. Aguarde."
                    in 500..599 ->
                        "Falha no servidor. Verifique o histórico."
                    else -> serverMessage.ifBlank {
                        "Não foi possível concluir a operação."
                    }
                }

                PromotionResult(false, message)
            }

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {
            PromotionResult(
                false,
                "Não foi possível confirmar a operação. Verifique sua conexão e consulte o histórico."
            )

        } finally {
            connection?.disconnect()
        }
    }

    suspend fun podeAlterarPatente(
        token: String,
        policialId: String,
        novaPatente: String
    ): PromotionResult<Boolean> {

        val body = JSONObject()
            .put("p_policial_id", policialId)
            .put("p_nova_patente", novaPatente)

        return request(
            token,
            "pode_alterar_patente",
            body
        ) { response ->
            when (response.trim()) {
                "true" -> true
                "false" -> false
                else -> error("Resposta inválida.")
            }
        }
    }

    suspend fun alterarPatente(
        token: String,
        movimentacao: MovimentacaoPatente
    ): PromotionResult<String> {

        val motivo = movimentacao.motivo.trim()

        if (motivo.length !in 10..2000) {
            return PromotionResult(
                false,
                "A justificativa deve possuir entre 10 e 2000 caracteres."
            )
        }

        val body = JSONObject()
            .put(
                "p_policial_id",
                movimentacao.policialId
            )
            .put(
                "p_nova_patente",
                movimentacao.novaPatente
            )
            .put("p_motivo", motivo)
            .put(
                "p_patente_esperada",
                movimentacao.patenteEsperada
            )

        return request(
            token,
            "alterar_patente_policial",
            body
        ) { response ->
            val id = JSONTokener(response).nextValue()

            require(id is String)
            java.util.UUID.fromString(id).toString()
        }
    }

    suspend fun listarPromocoes(
        token: String,
        policialId: String? = null,
        limite: Int = 50,
        offset: Int = 0
    ): PromotionResult<List<Promocao>> {

        val body = JSONObject()
            .put(
                "p_policial_id",
                policialId ?: JSONObject.NULL
            )
            .put(
                "p_limite",
                limite.coerceIn(1, 100)
            )
            .put(
                "p_offset",
                offset.coerceAtLeast(0)
            )

        return request(
            token,
            "listar_promocoes",
            body
        ) { response ->

            val array = JSONArray(response)

            List(array.length()) { index ->

                val item = array.getJSONObject(index)

                Promocao(
                    id = item.getString("id"),
                    numero = item.getLong("numero"),
                    policialId = item.getString("policial_id"),
                    policialNome = item.getString("policial_nome"),
                    autorId = item.getString("autor_id"),
                    autorNome = item.getString("autor_nome"),
                    patenteAnterior = item.getString("patente_anterior"),
                    patenteNova = item.getString("patente_nova"),
                    nivelAnterior = item.getInt("nivel_anterior"),
                    nivelNovo = item.getInt("nivel_novo"),
                    tipo = item.getString("tipo"),
                    motivo = item.getString("motivo"),
                    criadoEm = item.getString("criado_em")
                )
            }
        }
    }
}
