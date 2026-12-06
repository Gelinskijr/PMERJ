package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

object DenunciaService {

    private suspend fun <T> request(
        token: String,
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        representation: Boolean = false,
        parser: (String) -> T
    ): DenunciaResult<T> = withContext(Dispatchers.IO) {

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

            if (representation) {
                connection.setRequestProperty(
                    "Prefer",
                    "return=representation"
                )
            }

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

                DenunciaResult(
                    success = true,
                    message = "Operação realizada com sucesso",
                    data = parser(response)
                )

            } else {

                val error = when (status) {
                    401 -> "Sessão expirada. Entre novamente."
                    403 -> "Acesso negado."
                    429 -> "Muitas solicitações. Aguarde."
                    else -> {
                        val json = runCatching {
                            JSONObject(response)
                        }.getOrNull()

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

                DenunciaResult<T>(
                    success = false,
                    message = error
                )
            }

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {

            DenunciaResult<T>(
                success = false,
                message = "Não foi possível confirmar a operação. Consulte os protocolos antes de tentar novamente."
            )

        } finally {
            connection?.disconnect()
        }
    }

    private fun nullableString(
        json: JSONObject,
        key: String
    ): String? {
        return if (!json.has(key) || json.isNull(key)) {
            null
        } else {
            json.getString(key)
        }
    }

    private fun parseDenuncia(
        json: JSONObject
    ): Denuncia {

        return Denuncia(
            id = json.getString("id"),
            numero = json.getLong("numero"),
            cidadaoId = json.getString("cidadao_id"),
            nomeCidadao = json.getString("nome_cidadao"),
            rgCidadao = json.getString("rg_cidadao"),
            policialDenunciado = json.getString("policial_denunciado"),
            motivo = json.getString("motivo"),
            descricao = json.getString("descricao"),
            evidencias = nullableString(json, "evidencias"),
            situacao = json.getString("situacao"),
            responsavelId = nullableString(json, "responsavel_id"),
            parecerFinal = nullableString(json, "parecer_final"),
            criadoEm = json.getString("criado_em"),
            atualizadoEm = json.getString("atualizado_em"),
            concluidoEm = nullableString(json, "concluido_em")
        )
    }

    private fun parseLista(
        response: String
    ): List<Denuncia> {

        val array = JSONArray(response)

        return List(array.length()) { index ->
            parseDenuncia(array.getJSONObject(index))
        }
    }

    suspend fun registrarDenuncia(
        token: String,
        denuncia: NovaDenuncia
    ): DenunciaResult<Denuncia> {

        val body = JSONObject().apply {
            put("nome_cidadao", denuncia.nomeCidadao.trim())
            put("rg_cidadao", denuncia.rgCidadao.trim())
            put("policial_denunciado", denuncia.policialDenunciado.trim())
            put("motivo", denuncia.motivo.trim())
            put("descricao", denuncia.descricao.trim())

            put(
                "evidencias",
                denuncia.evidencias
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: JSONObject.NULL
            )
        }

        return request(
            token = token,
            path = "/rest/v1/denuncias",
            method = "POST",
            body = body,
            representation = true
        ) { response ->

            val array = JSONArray(response)

            parseDenuncia(array.getJSONObject(0))
        }
    }

    suspend fun listarDenuncias(
        token: String,
        limite: Int = 50,
        offset: Int = 0
    ): DenunciaResult<List<Denuncia>> {

        return request(
            token = token,
            path = "/rest/v1/denuncias?select=*&order=criado_em.desc,numero.desc&limit=${limite.coerceIn(1,100)}&offset=${offset.coerceAtLeast(0)}"
        ) { response ->
            parseLista(response)
        }
    }

    suspend fun consultarDenuncia(
        token: String,
        denunciaId: String
    ): DenunciaResult<Denuncia?> {

        val id = java.util.UUID
            .fromString(denunciaId)
            .toString()

        return request(
            token = token,
            path = "/rest/v1/denuncias?id=eq.$id&select=*"
        ) { response ->

            val array = JSONArray(response)

            if (array.length() == 0) {
                null
            } else {
                parseDenuncia(array.getJSONObject(0))
            }
        }
    }

    suspend fun assumirDenuncia(
        token: String,
        denunciaId: String
    ): DenunciaResult<Unit> {

        val body = JSONObject().apply {
            put("p_denuncia_id", denunciaId)
        }

        return request(
            token = token,
            path = "/rest/v1/rpc/assumir_denuncia",
            method = "POST",
            body = body
        ) {
            Unit
        }
    }

    suspend fun atualizarSituacao(
        token: String,
        denunciaId: String,
        situacao: String,
        parecer: String? = null
    ): DenunciaResult<Unit> {

        val body = JSONObject().apply {
            put("p_denuncia_id", denunciaId)
            put("p_situacao", situacao)
            put(
                "p_parecer",
                parecer ?: JSONObject.NULL
            )
        }

        return request(
            token = token,
            path = "/rest/v1/rpc/atualizar_situacao_denuncia",
            method = "POST",
            body = body
        ) {
            Unit
        }
    }
}
