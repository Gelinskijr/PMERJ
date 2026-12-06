package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import org.json.JSONArray
import java.net.URL
import javax.net.ssl.HttpsURLConnection

object PermissionService {

    private suspend fun <T> request(
        token: String,
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        parser: (String) -> T
    ): PermissionResult<T> = withContext(Dispatchers.IO) {

        try {
            val connection = URL(
                SupabaseConfig.URL + path
            ).openConnection() as HttpsURLConnection

            try {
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

                if (body != null) {
                    connection.doOutput = true

                    connection.outputStream.use {
                        it.write(
                            body.toString()
                                .toByteArray(Charsets.UTF_8)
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
                    PermissionResult(
                        true,
                        "Operação realizada.",
                        parser(response)
                    )
                } else {
                    val message = when (status) {
                        401 -> "Sessão expirada. Entre novamente."
                        403 -> "Acesso não autorizado."
                        else -> "Operação recusada pelo servidor ($status)."
                    }

                    PermissionResult<T>(
                        false,
                        message
                    )
                }

            } finally {
                connection.disconnect()
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PermissionResult<T>(
                false,
                "Falha de comunicação com o sistema."
            )
        }
    }

    private fun parsePermissions(
        response: String
    ): List<Permissao> {

        val array = JSONArray(response)

        return (0 until array.length()).map { i ->

            val item = array.getJSONObject(i)

            Permissao(
                codigo = item.getString("codigo"),
                nome = item.getString("nome"),
                categoria = item.getString("categoria"),
                permitido = if (item.isNull("permitido")) {
                    null
                } else {
                    item.getBoolean("permitido")
                }
            )
        }
    }

    suspend fun minhasPermissoes(
        token: String
    ): PermissionResult<List<Permissao>> {

        return request(
            token = token,
            path = "/rest/v1/rpc/minhas_permissoes",
            method = "POST",
            body = JSONObject(),
            parser = ::parsePermissions
        )
    }

    suspend fun listarPatentes(
        token: String
    ): PermissionResult<List<Patente>> {

        return request(
            token = token,
            path = "/rest/v1/patentes?select=*&ativo=eq.true&order=nivel.desc"
        ) { response ->

            val array = JSONArray(response)

            (0 until array.length()).map { i ->

                val item = array.getJSONObject(i)

                Patente(
                    id = item.getLong("id"),
                    nome = item.getString("nome"),
                    nivel = item.getInt("nivel"),
                    ativo = item.getBoolean("ativo")
                )
            }
        }
    }

    suspend fun consultarPatente(
        token: String,
        patenteId: Long
    ): PermissionResult<List<Permissao>> {

        return request(
            token = token,
            path = "/rest/v1/rpc/consultar_permissoes_patente",
            method = "POST",
            body = JSONObject()
                .put("p_patente_id", patenteId),
            parser = ::parsePermissions
        )
    }

    suspend fun consultarPolicial(
        token: String,
        policialId: String
    ): PermissionResult<List<Permissao>> {

        return request(
            token = token,
            path = "/rest/v1/rpc/consultar_permissoes_policial",
            method = "POST",
            body = JSONObject()
                .put("p_policial_id", policialId),
            parser = ::parsePermissions
        )
    }

    suspend fun definirPatente(
        token: String,
        patenteId: Long,
        codigo: String,
        permitido: Boolean
    ): PermissionResult<Unit> {

        return request(
            token = token,
            path = "/rest/v1/rpc/definir_permissao_patente",
            method = "POST",
            body = JSONObject()
                .put("p_patente_id", patenteId)
                .put("p_codigo", codigo)
                .put("p_permitido", permitido)
        ) { Unit }
    }

    suspend fun definirPolicial(
        token: String,
        policialId: String,
        codigo: String,
        permitido: Boolean?
    ): PermissionResult<Unit> {

        return request(
            token = token,
            path = "/rest/v1/rpc/definir_permissao_policial",
            method = "POST",
            body = JSONObject()
                .put("p_policial_id", policialId)
                .put("p_codigo", codigo)
                .put(
                    "p_permitido",
                    permitido ?: JSONObject.NULL
                )
        ) { Unit }
    }
}
