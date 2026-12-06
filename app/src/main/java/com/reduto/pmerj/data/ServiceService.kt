package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL

object ServiceService {

    private suspend fun <T> request(
        token: String,
        function: String,
        body: JSONObject = JSONObject(),
        parse: (String) -> T
    ): ServiceResult<T> = withContext(Dispatchers.IO) {

        if (token.isBlank()) {
            return@withContext ServiceResult<T>(
                false,
                "Sessão inválida. Entre novamente."
            )
        }

        var connection: HttpURLConnection? = null

        try {
            connection = URL(
                "${SupabaseConfig.URL}/rest/v1/rpc/$function"
            ).openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.connectTimeout = 15000
            connection.readTimeout = 30000
            connection.instanceFollowRedirects = false
            connection.doOutput = true

            connection.setRequestProperty(
                "apikey", SupabaseConfig.KEY
            )

            connection.setRequestProperty(
                "Authorization", "Bearer $token"
            )

            connection.setRequestProperty(
                "Content-Type", "application/json"
            )

            connection.setRequestProperty(
                "Accept", "application/json"
            )

            connection.outputStream.use {
                it.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val status = connection.responseCode

            val response = if (status in 200..299) {
                connection.inputStream
                    .bufferedReader()
                    .use { it.readText() }
            } else {
                connection.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
            }

            if (status in 200..299) {
                ServiceResult(
                    true,
                    "Operação realizada com sucesso.",
                    parse(response)
                )
            } else {
                val error = runCatching {
                    JSONObject(response)
                }.getOrNull()

                val code = error?.optString("code")
                val message = when {
                    status == 401 ->
                        "Sessão expirada. Entre novamente."

                    status == 403 ->
                        "Você não possui autorização."

                    status == 429 ->
                        "Muitas solicitações. Aguarde."

                    code == "23505" ->
                        "Já existe uma jornada em andamento."

                    code == "P0001" ->
                        error?.optString("message")
                            ?: "Operação não autorizada."

                    status >= 500 ->
                        "Servidor temporariamente indisponível."

                    else ->
                        "Não foi possível concluir a operação."
                }

                ServiceResult<T>(false, message)
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: java.net.SocketTimeoutException) {
            ServiceResult<T>(
                false,
                "Tempo de conexão excedido. Atualize os dados."
            )
        } catch (e: Exception) {
            ServiceResult<T>(
                false,
                "Falha na comunicação ou leitura dos dados."
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun JSONObject.nullableString(
        key: String
    ): String? {
        return if (has(key) && !isNull(key)) {
            getString(key)
        } else {
            null
        }
    }

    private fun JSONObject.nullableLong(
        key: String
    ): Long? {
        return if (has(key) && !isNull(key)) {
            getLong(key)
        } else {
            null
        }
    }

    private fun <T> parseList(
        response: String,
        parser: (JSONObject) -> T
    ): List<T> {
        val array = JSONArray(response)

        return List(array.length()) { index ->
            parser(array.getJSONObject(index))
        }
    }

    private fun parseUuid(response: String): String {
        val value = JSONTokener(response).nextValue()
        require(value is String)
        return java.util.UUID.fromString(value).toString()
    }

    suspend fun iniciarServico(
        token: String
    ): ServiceResult<String> {
        return request(
            token,
            "iniciar_servico"
        ) { parseUuid(it) }
    }

    suspend fun encerrarServico(
        token: String,
        servicoId: String
    ): ServiceResult<String> {
        return request(
            token,
            "encerrar_servico",
            JSONObject().put("p_servico_id", servicoId)
        ) { parseUuid(it) }
    }

    suspend fun consultarServicoAtivo(
        token: String
    ): ServiceResult<ServicoAtivo> {
        return request(
            token,
            "consultar_servico_ativo"
        ) { response ->

            val json = JSONObject(response)

            ServicoAtivo(
                emServico = json.getBoolean("em_servico"),
                id = json.nullableString("id"),
                numero = json.nullableLong("numero"),
                policialId = json.nullableString("policial_id"),
                policialNome = json.nullableString("policial_nome"),
                patente = json.nullableString("patente"),
                divisao = json.nullableString("divisao"),
                inicioEm = json.nullableString("inicio_em"),
                horarioServidor = json.getString("horario_servidor"),
                duracaoSegundos = json.getLong("duracao_segundos")
            )
        }
    }

    suspend fun listarMeusServicos(
        token: String,
        limite: Int = 30,
        offset: Int = 0
    ): ServiceResult<List<JornadaServico>> {

        val body = JSONObject()
            .put("p_limite", limite)
            .put("p_offset", offset)

        return request(
            token,
            "listar_meus_servicos",
            body
        ) { response ->

            parseList(response) { json ->

                JornadaServico(
                    id = json.getString("id"),
                    numero = json.getLong("numero"),
                    policialNome = json.getString("policial_nome"),
                    patente = json.getString("patente"),
                    divisao = json.getString("divisao"),
                    inicioEm = json.getString("inicio_em"),
                    fimEm = json.nullableString("fim_em"),
                    situacao = json.getString("situacao"),
                    duracaoSegundos = json.getLong("duracao_segundos"),
                    motivoEncerramento =
                        json.nullableString("motivo_encerramento")
                )
            }
        }
    }

    suspend fun listarEfetivoEmServico(
        token: String
    ): ServiceResult<List<PolicialEmServico>> {

        return request(
            token,
            "listar_efetivo_em_servico"
        ) { response ->

            parseList(response) { json ->

                PolicialEmServico(
                    servicoId = json.getString("servico_id"),
                    numero = json.getLong("numero"),
                    policialId = json.getString("policial_id"),
                    nome = json.getString("nome"),
                    matricula = json.getString("matricula"),
                    patente = json.getString("patente"),
                    divisao = json.getString("divisao"),
                    inicioEm = json.getString("inicio_em"),
                    duracaoSegundos = json.getLong("duracao_segundos")
                )
            }
        }
    }

    suspend fun consultarEstatisticas(
        token: String
    ): ServiceResult<EstatisticasServico> {

        return request(
            token,
            "consultar_estatisticas_servico"
        ) { response ->

            val json = JSONObject(response)

            EstatisticasServico(
                segundosHoje = json.getLong("segundos_hoje"),
                segundosSemana = json.getLong("segundos_semana"),
                segundosMes = json.getLong("segundos_mes"),
                segundosTotal = json.getLong("segundos_total"),
                totalJornadas = json.getLong("total_jornadas"),
                mediaSegundos = json.getDouble("media_segundos"),
                maiorJornadaSegundos =
                    json.getLong("maior_jornada_segundos"),
                horarioServidor =
                    json.getString("horario_servidor")
            )
        }
    }

    suspend fun listarRanking(
        token: String,
        periodo: PeriodoRanking = PeriodoRanking.SEMANA,
        limite: Int = 50
    ): ServiceResult<List<RankingServico>> {

        val body = JSONObject()
            .put("p_periodo", periodo.codigo)
            .put("p_limite", limite)

        return request(
            token,
            "listar_ranking_servico",
            body
        ) { response ->

            parseList(response) { json ->

                RankingServico(
                    posicao = json.getLong("posicao"),
                    policialId = json.getString("policial_id"),
                    nome = json.getString("nome"),
                    matricula = json.getString("matricula"),
                    patente = json.getString("patente"),
                    divisao = json.getString("divisao"),
                    totalSegundos = json.getLong("total_segundos"),
                    totalJornadas = json.getLong("total_jornadas")
                )
            }
        }
    }

    suspend fun consultarConfiguracoes(
        token: String
    ): ServiceResult<ConfiguracoesServico> {

        return request(
            token,
            "consultar_configuracoes_servico"
        ) { response ->

            val json = JSONObject(response)

            ConfiguracoesServico(
                metaSemanalMinutos =
                    json.getInt("meta_semanal_minutos"),
                limiteJornadaMinutos =
                    json.getInt("limite_jornada_minutos"),
                metaAtiva =
                    json.getBoolean("meta_ativa"),
                podeConfigurar =
                    json.getBoolean("pode_configurar")
            )
        }
    }

    suspend fun atualizarConfiguracoes(
        token: String,
        metaSemanalMinutos: Int,
        limiteJornadaMinutos: Int,
        metaAtiva: Boolean
    ): ServiceResult<Unit> {

        val body = JSONObject()
            .put("p_meta_semanal_minutos", metaSemanalMinutos)
            .put("p_limite_jornada_minutos", limiteJornadaMinutos)
            .put("p_meta_ativa", metaAtiva)

        return request(
            token,
            "atualizar_configuracoes_servico",
            body
        ) { Unit }
    }

    suspend fun listarJornadasAdministrativas(
        token: String,
        policialId: String? = null,
        situacao: String? = null,
        limite: Int = 30,
        offset: Int = 0
    ): ServiceResult<List<JornadaAdministrativa>> {

        val body = JSONObject()
            .put("p_policial_id", policialId ?: JSONObject.NULL)
            .put("p_situacao", situacao ?: JSONObject.NULL)
            .put("p_limite", limite)
            .put("p_offset", offset)

        return request(
            token,
            "listar_jornadas_administrativas",
            body
        ) { response ->

            parseList(response) { json ->

                JornadaAdministrativa(
                    id = json.getString("id"),
                    numero = json.getLong("numero"),
                    policialId = json.getString("policial_id"),
                    policialNome = json.getString("policial_nome"),
                    matricula = json.getString("matricula"),
                    patente = json.getString("patente"),
                    divisao = json.getString("divisao"),
                    inicioEm = json.getString("inicio_em"),
                    fimEm = json.nullableString("fim_em"),
                    situacao = json.getString("situacao"),
                    duracaoSegundos = json.getLong("duracao_segundos"),
                    encerradoPor =
                        json.nullableString("encerrado_por"),
                    responsavelNome =
                        json.nullableString("responsavel_nome"),
                    motivoEncerramento =
                        json.nullableString("motivo_encerramento"),
                    podeEncerrar = json.getBoolean("pode_encerrar"),
                    podeCancelar = json.getBoolean("pode_cancelar")
                )
            }
        }
    }

    suspend fun gerenciarJornada(
        token: String,
        servicoId: String,
        acao: String,
        motivo: String
    ): ServiceResult<String> {

        val body = JSONObject()
            .put("p_servico_id", servicoId)
            .put("p_acao", acao)
            .put("p_motivo", motivo.trim())

        return request(
            token,
            "gerenciar_jornada",
            body
        ) { parseUuid(it) }
    }
}
