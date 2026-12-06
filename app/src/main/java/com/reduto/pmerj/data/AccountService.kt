package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

object AccountService {

    private suspend fun <T> request(
        token: String,
        path: String,
        body: JSONObject,
        parse: (String) -> T
    ): AccountResult<T> = withContext(Dispatchers.IO) {

        var connection: HttpsURLConnection? = null

        try {
            if (token.isBlank()) {
                return@withContext AccountResult(
                    false,
                    "Sessão expirada. Entre novamente."
                )
            }

            connection = URL(
                SupabaseConfig.URL + path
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

                outputStream.use {
                    it.write(
                        body.toString().toByteArray(Charsets.UTF_8)
                    )
                }
            }

            val status = connection.responseCode

            val response = if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }?.bufferedReader()?.use {
                it.readText()
            }.orEmpty()

            if (status in 200..299) {
                AccountResult(
                    true,
                    "Operação concluída.",
                    parse(response)
                )
            } else {

                val json = runCatching {
                    JSONObject(response)
                }.getOrNull()

                val message = when (status) {
                    401 -> "Sessão expirada ou inválida."
                    403 -> "Acesso administrativo negado."
                    429 -> "Muitas solicitações. Aguarde."
                    else -> json?.optString("message")
                        ?.takeIf { it.isNotBlank() }
                        ?: "Falha na operação."
                }

                AccountResult(false, message)
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AccountResult(
                false,
                "Não foi possível confirmar a operação."
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun nullable(
        json: JSONObject,
        key: String
    ): String? {
        return if (json.isNull(key)) {
            null
        } else {
            json.optString(key)
        }
    }

    private fun uuidValido(id: String): Boolean {
        return Regex(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
        ).matches(id)
    }

    suspend fun podeGerenciar(
        token: String
    ): AccountResult<Boolean> {
        return request(
            token,
            "/rest/v1/rpc/pode_gerenciar_contas",
            JSONObject()
        ) {
            it.trim().toBooleanStrict()
        }
    }

    suspend fun listarArquivadas(
        token: String
    ): AccountResult<List<ContaArquivada>> {
        return request(
            token,
            "/rest/v1/rpc/listar_contas_arquivadas",
            JSONObject()
        ) { response ->

            val array = JSONArray(response)

            List(array.length()) { index ->
                val item = array.getJSONObject(index)

                ContaArquivada(
                    id = item.getString("id"),
                    nome = item.getString("nome"),
                    matricula = item.getString("matricula"),
                    patente = item.getString("patente"),
                    divisao = item.getString("divisao"),
                    situacao = item.getString("situacao"),
                    arquivadoEm = nullable(item, "arquivado_em"),
                    arquivadoPor = nullable(item, "arquivado_por"),
                    motivoArquivamento = nullable(
                        item,
                        "motivo_arquivamento"
                    )
                )
            }
        }
    }

    suspend fun listarIncompletas(
        token: String
    ): AccountResult<List<ContaIncompleta>> {
        return request(
            token,
            "/rest/v1/rpc/listar_contas_incompletas",
            JSONObject()
        ) { response ->

            val array = JSONArray(response)

            List(array.length()) { index ->
                val item = array.getJSONObject(index)

                ContaIncompleta(
                    id = item.getString("id"),
                    email = nullable(item, "email"),
                    criadoEm = item.getString("criado_em"),
                    emailConfirmado = item.optBoolean(
                        "email_confirmado"
                    )
                )
            }
        }
    }

    private suspend fun alterarArquivo(
        token: String,
        policialId: String,
        motivo: String,
        restaurar: Boolean
    ): AccountResult<Unit> {

        if (!uuidValido(policialId)) {
            return AccountResult(false, "Conta inválida.")
        }

        if (motivo.trim().length !in 10..2000) {
            return AccountResult(
                false,
                "Informe um motivo entre 10 e 2000 caracteres."
            )
        }

        val funcao = if (restaurar) {
            "restaurar_policial"
        } else {
            "arquivar_policial"
        }

        return request(
            token,
            "/rest/v1/rpc/$funcao",
            JSONObject()
                .put("p_policial_id", policialId)
                .put("p_motivo", motivo.trim())
        ) {
            Unit
        }
    }

    suspend fun arquivar(
        token: String,
        policialId: String,
        motivo: String
    ): AccountResult<Unit> {
        return alterarArquivo(
            token,
            policialId,
            motivo,
            false
        )
    }

    suspend fun restaurar(
        token: String,
        policialId: String,
        motivo: String
    ): AccountResult<Unit> {
        return alterarArquivo(
            token,
            policialId,
            motivo,
            true
        )
    }

    suspend fun alterarAcesso(
        token: String,
        policialId: String,
        bloquear: Boolean
    ): AccountResult<Unit> {

        if (!uuidValido(policialId)) {
            return AccountResult(false, "Conta inválida.")
        }

        return request(
            token,
            "/functions/v1/gerenciar-conta-policial",
            JSONObject()
                .put("policial_id", policialId)
                .put(
                    "acao",
                    if (bloquear) "bloquear" else "desbloquear"
                )
        ) { response ->

            val json = JSONObject(response)

            check(json.optBoolean("success"))

            Unit
        }
    }
}
