package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import org.json.JSONArray
import java.net.URL
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

object EfetivoAdminService {

    private suspend fun <T> request(
        token: String,
        path: String,
        body: JSONObject,
        parse: (String) -> T
    ): EfetivoResult<T> = withContext(Dispatchers.IO) {

        try {
            val connection = URL(
                SupabaseConfig.URL + path
            ).openConnection() as HttpsURLConnection

            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 15000
                connection.readTimeout = 30000
                connection.instanceFollowRedirects = false

                connection.setRequestProperty(
                    "apikey", SupabaseConfig.KEY
                )

                connection.setRequestProperty(
                    "Authorization", "Bearer $token"
                )

                connection.setRequestProperty(
                    "Content-Type", "application/json"
                )

                connection.doOutput = true

                connection.outputStream.use {
                    it.write(
                        body.toString().toByteArray(Charsets.UTF_8)
                    )
                }

                val status = connection.responseCode

                if (status !in 200..299) {

                    val raw = connection.errorStream
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        .orEmpty()

                    val erro = runCatching {
                        JSONObject(raw)
                    }.getOrNull()

                    val codigo = erro?.optString("code")

                    val mensagem = when {
                        status == 401 ->
                            "Sessão inválida ou expirada."

                        status == 403 ->
                            "Operação não autorizada."

                        codigo == "23505" ->
                            "RG ou matrícula já cadastrados."

                        codigo == "P0001" ->
                            "Operação recusada pelas regras administrativas."

                        status == 409 ->
                            "Não foi possível criar a conta. Verifique os dados."

                        status == 429 ->
                            "Muitas solicitações. Aguarde."

                        status >= 500 ->
                            "Falha no servidor. Verifique o resultado antes de tentar novamente."

                        else ->
                            "Solicitação recusada ($status)."
                    }

                    return@withContext EfetivoResult<T>(
                        false,
                        mensagem
                    )
                }

                val response = connection.inputStream
                    .bufferedReader()
                    .use { it.readText() }

                EfetivoResult(
                    true,
                    "Operação realizada com sucesso.",
                    parse(response)
                )

            } finally {
                connection.disconnect()
            }

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {
            EfetivoResult<T>(
                false,
                "Não foi possível confirmar a operação. Verifique a conexão e atualize os dados."
            )
        }
    }

    private fun idValido(id: String): Boolean =
        runCatching {
            UUID.fromString(id).toString()
                .equals(id, ignoreCase = true)
        }.getOrDefault(false)

    suspend fun consultarFicha(
        token: String,
        policialId: String
    ): EfetivoResult<FichaPolicial> {

        if (!idValido(policialId)) {
            return EfetivoResult(false, "Identidade inválida.")
        }

        return request(
            token,
            "/rest/v1/rpc/consultar_ficha_policial",
            JSONObject().put("p_policial_id", policialId)
        ) { response ->

            val item = JSONObject(response)

            FichaPolicial(
                id = item.getString("id"),
                nome = item.getString("nome"),
                rg = item.getString("rg"),
                matricula = item.getString("matricula"),
                patente = item.getString("patente"),
                divisao = item.getString("divisao"),
                situacao = item.getString("situacao"),
                avatarUrl = if (item.isNull("avatar_url"))
                    null else item.getString("avatar_url"),
                criadoEm = item.getString("criado_em"),
                podeEditar = item.optBoolean("pode_editar"),
                podeAfastar = item.optBoolean("pode_afastar"),
                podeExonerar = item.optBoolean("pode_exonerar"),
                podeReintegrar = item.optBoolean("pode_reintegrar"),
                podeVerHistorico = item.optBoolean("pode_ver_historico")
            )
        }
    }

    suspend fun cadastrarPolicial(
        token: String,
        policial: NovoPolicial
    ): EfetivoResult<CadastroPolicialResult> {

        val body = JSONObject()
            .put("nome", policial.nome.trim())
            .put("rg", policial.rg.trim())
            .put("matricula", policial.matricula.trim())
            .put("patente", policial.patente.trim())
            .put("divisao", policial.divisao.trim())
            .put("email", policial.email.trim())
            .put("senha", policial.senha)

        return request(
            token,
            "/functions/v1/cadastrar-policial",
            body
        ) { response ->

            val resultado = JSONObject(response)

            check(resultado.optBoolean("success"))

            val item = resultado.getJSONObject("policial")

            CadastroPolicialResult(
                id = item.getString("id"),
                nome = item.getString("nome"),
                rg = item.getString("rg"),
                matricula = item.getString("matricula"),
                patente = item.getString("patente"),
                divisao = item.getString("divisao"),
                situacao = item.getString("situacao")
            )
        }
    }

    suspend fun editarPolicial(
        token: String,
        policialId: String,
        edicao: EdicaoPolicial
    ): EfetivoResult<Unit> {

        if (!idValido(policialId)) {
            return EfetivoResult(false, "Identidade inválida.")
        }

        val body = JSONObject()
            .put("p_policial_id", policialId)
            .put("p_nome", edicao.nome.trim())
            .put("p_rg", edicao.rg.trim())
            .put("p_matricula", edicao.matricula.trim())
            .put("p_divisao", edicao.divisao.trim())

        return request(
            token,
            "/rest/v1/rpc/editar_policial",
            body
        ) { Unit }
    }

    private suspend fun alterarSituacao(
        token: String,
        policialId: String,
        motivo: String,
        funcao: String
    ): EfetivoResult<Unit> {

        if (!idValido(policialId)) {
            return EfetivoResult(false, "Identidade inválida.")
        }

        if (motivo.trim().length !in 10..2000) {
            return EfetivoResult(
                false,
                "Informe uma justificativa de 10 a 2000 caracteres."
            )
        }

        val body = JSONObject()
            .put("p_policial_id", policialId)
            .put("p_motivo", motivo.trim())

        return request(
            token,
            "/rest/v1/rpc/$funcao",
            body
        ) { Unit }
    }

    suspend fun afastarPolicial(
        token: String,
        policialId: String,
        motivo: String
    ): EfetivoResult<Unit> =
        alterarSituacao(
            token, policialId, motivo, "afastar_policial"
        )

    suspend fun exonerarPolicial(
        token: String,
        policialId: String,
        motivo: String
    ): EfetivoResult<Unit> =
        alterarSituacao(
            token, policialId, motivo, "exonerar_policial"
        )

    suspend fun reintegrarPolicial(
        token: String,
        policialId: String,
        motivo: String
    ): EfetivoResult<Unit> =
        alterarSituacao(
            token, policialId, motivo, "reintegrar_policial"
        )

    suspend fun consultarHistorico(
        token: String,
        policialId: String,
        limite: Int = 50,
        offset: Int = 0
    ): EfetivoResult<List<HistoricoFuncional>> {

        if (!idValido(policialId)) {
            return EfetivoResult(false, "Identidade inválida.")
        }

        val body = JSONObject()
            .put("p_policial_id", policialId)
            .put("p_limite", limite.coerceIn(1, 100))
            .put("p_offset", offset.coerceAtLeast(0))

        return request(
            token,
            "/rest/v1/rpc/consultar_historico_policial",
            body
        ) { response ->

            val array = JSONArray(response)

            (0 until array.length()).map { i ->

                val item = array.getJSONObject(i)

                HistoricoFuncional(
                    id = item.getLong("id"),
                    autorNome = item.getString("autor_nome"),
                    acao = item.getString("acao"),
                    detalhes = item.optString("detalhes", "{}"),
                    criadoEm = item.getString("criado_em")
                )
            }
        }
    }
}
