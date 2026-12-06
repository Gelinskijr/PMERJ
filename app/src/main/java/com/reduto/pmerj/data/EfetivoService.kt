package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import java.net.URL
import javax.net.ssl.HttpsURLConnection

object EfetivoService {

    suspend fun listarEfetivo(
        token: String
    ): PermissionResult<List<PolicialResumo>> =
        withContext(Dispatchers.IO) {

            try {

                val connection = URL(
                    SupabaseConfig.URL +
                    "/rest/v1/rpc/listar_efetivo_administrativo"
                ).openConnection() as HttpsURLConnection

                try {

                    connection.requestMethod = "POST"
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

                    connection.doOutput = true

                    connection.outputStream.use {
                        it.write("{}".toByteArray(Charsets.UTF_8))
                    }

                    val status = connection.responseCode

                    if (status !in 200..299) {

                        val mensagem = when (status) {
                            401 -> "Sessão expirada. Entre novamente."
                            403 -> "Acesso ao efetivo negado."
                            else -> "Consulta recusada pelo servidor ($status)."
                        }

                        return@withContext PermissionResult<List<PolicialResumo>>(
                            false,
                            mensagem
                        )
                    }

                    val response = connection.inputStream
                        .bufferedReader()
                        .use { it.readText() }

                    val array = JSONArray(response)

                    val policiais = (0 until array.length()).map { i ->

                        val item = array.getJSONObject(i)

                        PolicialResumo(
                            id = item.getString("id"),
                            nome = item.getString("nome"),
                            matricula = item.getString("matricula"),
                            patente = item.getString("patente"),
                            divisao = item.getString("divisao"),
                            situacao = item.getString("situacao")
                        )
                    }

                    PermissionResult(
                        true,
                        "Efetivo carregado.",
                        policiais
                    )

                } finally {
                    connection.disconnect()
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

                PermissionResult<List<PolicialResumo>>(
                    false,
                    "Falha ao consultar o efetivo."
                )
            }
        }
}
