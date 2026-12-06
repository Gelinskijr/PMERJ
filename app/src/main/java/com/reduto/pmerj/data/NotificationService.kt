package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

object NotificationService {

    private suspend fun <T> request(
        token: String,
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        parser: (String) -> T
    ): NotificationResult<T> = withContext(Dispatchers.IO) {

        var connection: HttpURLConnection? = null

        try {
            val conn = URL(
                "${SupabaseConfig.URL}$path"
            ).openConnection() as HttpURLConnection

            connection = conn

            conn.requestMethod = method
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.instanceFollowRedirects = false

            conn.setRequestProperty(
                "apikey", SupabaseConfig.KEY
            )

            conn.setRequestProperty(
                "Authorization", "Bearer $token"
            )

            conn.setRequestProperty(
                "Accept", "application/json"
            )

            if (body != null) {
                conn.doOutput = true

                conn.setRequestProperty(
                    "Content-Type",
                    "application/json"
                )

                conn.outputStream.use {
                    it.write(
                        body.toString()
                            .toByteArray(Charsets.UTF_8)
                    )
                }
            }

            val status = conn.responseCode

            val response = (
                if (status in 200..299)
                    conn.inputStream
                else
                    conn.errorStream
            )?.bufferedReader()?.use {
                it.readText()
            }.orEmpty()

            if (status in 200..299) {

                NotificationResult(
                    success = true,
                    message = "Operação realizada.",
                    data = parser(response)
                )

            } else {

                NotificationResult(
                    success = false,
                    message = when (status) {
                        401 -> "Sessão expirada."
                        403 -> "Acesso negado."
                        429 -> "Muitas solicitações."
                        else -> "Falha na operação ($status)."
                    }
                )
            }

        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {

            NotificationResult(
                success = false,
                message = "Não foi possível confirmar a operação."
            )

        } finally {

            connection?.disconnect()

        }
    }

    private fun nullableString(
        obj: JSONObject,
        key: String
    ): String? {
        return if (!obj.has(key) || obj.isNull(key))
            null
        else
            obj.getString(key)
    }

    private fun parseNotificacao(
        obj: JSONObject
    ): Notificacao {

        return Notificacao(
            id = obj.getString("id"),
            destinatarioId = obj.getString("destinatario_id"),
            titulo = obj.getString("titulo"),
            mensagem = obj.getString("mensagem"),
            categoria = obj.getString("categoria"),
            prioridade = obj.getString("prioridade"),
            referenciaTipo = nullableString(obj, "referencia_tipo"),
            referenciaId = nullableString(obj, "referencia_id"),
            lida = obj.getBoolean("lida"),
            lidaEm = nullableString(obj, "lida_em"),
            criadoEm = obj.getString("criado_em")
        )
    }

    suspend fun listarNotificacoes(
        token: String,
        limite: Int = 50,
        offset: Int = 0,
        somenteNaoLidas: Boolean = false
    ): NotificationResult<List<Notificacao>> {

        val filtro = if (somenteNaoLidas)
            "&lida=eq.false"
        else
            ""

        val path = "/rest/v1/notificacoes" +
            "?select=*" +
            "&order=criado_em.desc,id.desc" +
            "&limit=${limite.coerceIn(1, 100)}" +
            "&offset=${offset.coerceAtLeast(0)}" +
            filtro

        return request(token, path) { response ->

            val array = JSONArray(response)

            List(array.length()) { index ->
                parseNotificacao(
                    array.getJSONObject(index)
                )
            }
        }
    }

    suspend fun contarNaoLidas(
        token: String
    ): NotificationResult<Long> {

        return request(
            token = token,
            path = "/rest/v1/rpc/contar_notificacoes_nao_lidas",
            method = "POST",
            body = JSONObject()
        ) { response ->
            response.trim().toLong()
        }
    }

    suspend fun marcarComoLida(
        token: String,
        notificacaoId: String
    ): NotificationResult<Boolean> {

        val id = try {
            UUID.fromString(notificacaoId).toString()
        } catch (e: IllegalArgumentException) {
            return NotificationResult(
                false,
                "Notificação inválida."
            )
        }

        return request(
            token = token,
            path = "/rest/v1/rpc/marcar_notificacao_lida",
            method = "POST",
            body = JSONObject().put(
                "p_notificacao_id", id
            )
        ) { response ->
            response.trim().toBooleanStrict()
        }
    }

    suspend fun marcarTodasComoLidas(
        token: String
    ): NotificationResult<Long> {

        return request(
            token = token,
            path = "/rest/v1/rpc/marcar_todas_notificacoes_lidas",
            method = "POST",
            body = JSONObject()
        ) { response ->
            response.trim().toLong()
        }
    }
}
