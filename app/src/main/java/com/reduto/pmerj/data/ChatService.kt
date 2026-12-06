package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

object ChatService {

    private suspend fun <T> request(
        token: String,
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        parser: (String) -> T
    ): ChatResult<T> = withContext(Dispatchers.IO) {

        var connection: HttpsURLConnection? = null

        try {

            connection = URL(
                "${SupabaseConfig.URL}$path"
            ).openConnection() as HttpsURLConnection

            connection.requestMethod = method
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.instanceFollowRedirects = false

            connection.setRequestProperty(
                "apikey",
                SupabaseConfig.KEY
            )

            connection.setRequestProperty(
                "Authorization",
                "Bearer $token"
            )

            connection.setRequestProperty(
                "Content-Type",
                "application/json"
            )

            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            if (body != null) {
                connection.doOutput = true

                connection.outputStream.use {
                    it.write(
                        body.toString().toByteArray(Charsets.UTF_8)
                    )
                }
            }

            val status = connection.responseCode

            val stream = if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val response = stream
                ?.bufferedReader()
                ?.use { it.readText() }
                ?: ""

            if (status in 200..299) {

                ChatResult(
                    success = true,
                    message = "Operação realizada com sucesso.",
                    data = parser(response)
                )

            } else {

                val json = runCatching {
                    JSONObject(response)
                }.getOrNull()

                val error = when (status) {

                    401 -> "Sessão expirada. Entre novamente."

                    403 -> "Acesso negado."

                    429 -> "Muitas solicitações. Aguarde."

                    else -> {
                        if (json?.optString("code") == "P0001") {
                            json.optString(
                                "message",
                                "Operação não autorizada."
                            )
                        } else {
                            "Não foi possível realizar a operação ($status)."
                        }
                    }
                }

                ChatResult<T>(
                    success = false,
                    message = error
                )
            }

        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {

            ChatResult<T>(
                success = false,
                message = "Não foi possível confirmar a operação. Atualize a conversa antes de tentar novamente."
            )

        } finally {

            connection?.disconnect()
        }
    }

    private fun parseMensagem(
        json: JSONObject
    ): ChatMensagem {

        return ChatMensagem(
            id = json.getString("id"),
            denunciaId = json.getString("denuncia_id"),
            autorId = json.getString("autor_id"),
            autorNome = json.getString("autor_nome"),
            autorTipo = json.getString("autor_tipo"),
            mensagem = json.getString("mensagem"),
            criadoEm = json.getString("criado_em")
        )
    }

    suspend fun podeAcessar(
        token: String,
        denunciaId: String
    ): ChatResult<Boolean> {

        val body = JSONObject()
            .put("p_denuncia_id", denunciaId)

        return request(
            token = token,
            path = "/rest/v1/rpc/pode_acessar_chat",
            method = "POST",
            body = body
        ) {
            it.trim() == "true"
        }
    }

    suspend fun listarMensagens(
        token: String,
        denunciaId: String,
        limite: Int = 50,
        offset: Int = 0
    ): ChatResult<List<ChatMensagem>> {

        val id = runCatching {
            UUID.fromString(denunciaId).toString()
        }.getOrNull() ?: return ChatResult(
            success = false,
            message = "Protocolo inválido."
        )

        val quantidade = limite.coerceIn(1, 100)
        val inicio = offset.coerceAtLeast(0)

        return request(
            token = token,
            path = "/rest/v1/denuncia_mensagens" +
                "?denuncia_id=eq.$id" +
                "&select=*" +
                "&order=criado_em.desc,id.desc" +
                "&limit=$quantidade" +
                "&offset=$inicio"
        ) { response ->

            val array = JSONArray(response)

            val mensagens = mutableListOf<ChatMensagem>()

            for (i in 0 until array.length()) {

                mensagens.add(
                    parseMensagem(
                        array.getJSONObject(i)
                    )
                )
            }

            mensagens.reversed()
        }
    }

    suspend fun enviarMensagem(
        token: String,
        denunciaId: String,
        mensagem: String
    ): ChatResult<String> {

        val texto = mensagem.trim()

        if (texto.isEmpty() || texto.length > 3000) {

            return ChatResult(
                success = false,
                message = "A mensagem deve ter entre 1 e 3000 caracteres."
            )
        }

        val body = JSONObject()
            .put("p_denuncia_id", denunciaId)
            .put("p_mensagem", texto)

        return request(
            token = token,
            path = "/rest/v1/rpc/enviar_mensagem_denuncia",
            method = "POST",
            body = body
        ) { response ->

            UUID.fromString(
                response.trim().removeSurrounding("\"")
            ).toString()
        }
    }
}
