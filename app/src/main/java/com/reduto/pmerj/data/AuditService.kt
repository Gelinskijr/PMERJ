package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import java.net.URL
import javax.net.ssl.HttpsURLConnection

object AuditService {

    suspend fun listarRegistros(
        token: String,
        limite: Int = 100,
        offset: Int = 0
    ): PermissionResult<List<RegistroAuditoria>> =
        withContext(Dispatchers.IO) {

            try {
                val quantidade = limite.coerceIn(1, 200)
                val inicio = offset.coerceAtLeast(0)

                val path = "/rest/v1/auditoria" +
                    "?select=*" +
                    "&order=criado_em.desc,id.desc" +
                    "&limit=$quantidade" +
                    "&offset=$inicio"

                val connection = URL(
                    SupabaseConfig.URL + path
                ).openConnection() as HttpsURLConnection

                try {
                    connection.requestMethod = "GET"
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
                        "Accept",
                        "application/json"
                    )

                    val status = connection.responseCode

                    if (status !in 200..299) {

                        val message = when (status) {
                            401 -> "Sessão expirada. Entre novamente."
                            403 -> "Acesso à auditoria negado."
                            else -> "Falha ao consultar auditoria ($status)."
                        }

                        return@withContext PermissionResult<List<RegistroAuditoria>>(
                            false,
                            message
                        )
                    }

                    val response = connection.inputStream
                        .bufferedReader()
                        .use { it.readText() }

                    val array = JSONArray(response)

                    val registros = (0 until array.length()).map { i ->

                        val item = array.getJSONObject(i)

                        RegistroAuditoria(
                            id = item.getLong("id"),
                            autorNome = item.getString("autor_nome"),
                            acao = item.getString("acao"),
                            categoria = item.getString("categoria"),
                            alvoId = if (item.isNull("alvo_id")) {
                                null
                            } else {
                                item.getString("alvo_id")
                            },
                            detalhes = item.optString("detalhes", "{}"),
                            criadoEm = item.getString("criado_em")
                        )
                    }

                    PermissionResult(
                        true,
                        "Auditoria carregada.",
                        registros
                    )

                } finally {
                    connection.disconnect()
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PermissionResult<List<RegistroAuditoria>>(
                    false,
                    "Falha de comunicação com a auditoria."
                )
            }
        }
}
