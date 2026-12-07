package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL

object OccurrenceService {

    private suspend fun <T> request(
        token: String,
        function: String,
        body: JSONObject = JSONObject(),
        parser: (String) -> T
    ): OccurrenceResult<T> = withContext(Dispatchers.IO) {

        if (token.isBlank()) {
            return@withContext OccurrenceResult<T>(
                false,
                "Sessão expirada. Entre novamente."
            )
        }

        var connection: HttpURLConnection? = null

        try {
            connection = (
                URL(
                    "${SupabaseConfig.URL}/rest/v1/rpc/$function"
                ).openConnection() as HttpURLConnection
            ).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 15000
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
                it.write(
                    body.toString().toByteArray(Charsets.UTF_8)
                )
            }

            val status = connection.responseCode

            val response = (
                if (status in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }
            )?.bufferedReader()?.use {
                it.readText()
            }.orEmpty()

            if (status !in 200..299) {

                val message = when (status) {
                    401 -> "Sessão expirada. Entre novamente."
                    403 -> "Você não possui permissão."
                    else -> {
                        if (status >= 500) {
                            "Servidor indisponível. Tente novamente."
                        } else {
                            runCatching {
                                JSONObject(response)
                                    .optString("message")
                            }.getOrNull()
                                ?.takeIf { it.isNotBlank() }
                                ?: "Não foi possível realizar a operação."
                        }
                    }
                }

                return@withContext OccurrenceResult<T>(
                    false,
                    message
                )
            }

            OccurrenceResult(
                success = true,
                message = "Operação realizada com sucesso.",
                data = parser(response)
            )

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {
            OccurrenceResult<T>(
                false,
                "Falha na comunicação com o servidor."
            )

        } finally {
            connection?.disconnect()
        }
    }

    private fun nullableString(
        json: JSONObject,
        key: String
    ): String? {
        return if (
            !json.has(key) || json.isNull(key)
        ) {
            null
        } else {
            json.getString(key)
        }
    }

    private fun parseId(response: String): String {
        val value = JSONTokener(response).nextValue()

        require(value is String && value.isNotBlank())

        return value
    }

    private fun parseSummary(
        json: JSONObject
    ): OccurrenceSummary {

        return OccurrenceSummary(
            id = json.getString("id"),
            numero = json.getLong("numero"),
            autorId = json.getString("autor_id"),
            autorNome = json.getString("autor_nome"),
            autorPatente = json.getString("autor_patente"),
            titulo = json.getString("titulo"),
            jogador = json.getString("jogador"),
            localOcorrencia = json.getString("local_ocorrencia"),
            situacao = json.getString("situacao"),
            totalEvidencias = json.getInt("total_evidencias"),
            evidenciasConfirmadas = json.getInt(
                "evidencias_confirmadas"
            ),
            criadoEm = json.getString("criado_em"),
            atualizadoEm = json.getString("atualizado_em"),
            publicadoEm = nullableString(json, "publicado_em"),
            arquivadoEm = nullableString(json, "arquivado_em"),
            podeEditar = json.getBoolean("pode_editar"),
            podeArquivar = json.getBoolean("pode_arquivar"),
            podeExcluir = json.getBoolean("pode_excluir")
        )
    }

    private fun parseEvidence(
        json: JSONObject
    ): OccurrenceEvidence {

        return OccurrenceEvidence(
            id = json.getString("id"),
            caminho = json.getString("caminho"),
            nomeArquivo = json.getString("nome_arquivo"),
            tipoMime = json.getString("tipo_mime"),
            tamanhoBytes = json.getLong("tamanho_bytes"),
            ordem = json.getInt("ordem"),
            confirmado = json.getBoolean("confirmado"),
            removendo = json.getBoolean("removendo"),
            criadoEm = json.getString("criado_em")
        )
    }

    private fun parseDetail(
        json: JSONObject
    ): OccurrenceDetail {

        val array = json.getJSONArray("evidencias")

        val evidencias = List(array.length()) { index ->
            parseEvidence(array.getJSONObject(index))
        }

        return OccurrenceDetail(
            id = json.getString("id"),
            numero = json.getLong("numero"),
            autorId = json.getString("autor_id"),
            autorNome = json.getString("autor_nome"),
            autorPatente = json.getString("autor_patente"),
            titulo = json.getString("titulo"),
            jogador = json.getString("jogador"),
            localOcorrencia = json.getString("local_ocorrencia"),
            materiaisApreendidos = json.getString(
                "materiais_apreendidos"
            ),
            relatorio = json.getString("relatorio"),
            linkVideo = nullableString(json, "link_video"),
            situacao = json.getString("situacao"),
            criadoEm = json.getString("criado_em"),
            atualizadoEm = json.getString("atualizado_em"),
            publicadoEm = nullableString(json, "publicado_em"),
            arquivadoEm = nullableString(json, "arquivado_em"),
            evidencias = evidencias,
            podeEditar = json.getBoolean("pode_editar"),
            podeArquivar = json.getBoolean("pode_arquivar"),
            podeExcluir = json.getBoolean("pode_excluir")
        )
    }

    suspend fun criarRascunho(
        token: String
    ): OccurrenceResult<String> {
        return request(
            token,
            "criar_rascunho_ocorrencia"
        ) { response ->
            parseId(response)
        }
    }

    suspend fun salvarRascunho(
        token: String,
        ocorrenciaId: String,
        draft: OccurrenceDraft
    ): OccurrenceResult<String> {

        val body = JSONObject().apply {
            put("p_ocorrencia_id", ocorrenciaId)
            put("p_titulo", draft.titulo.trim())
            put("p_jogador", draft.jogador.trim())
            put("p_local", draft.localOcorrencia.trim())
            put("p_materiais", draft.materiaisApreendidos.trim())
            put("p_relatorio", draft.relatorio.trim())
            put(
                "p_link_video",
                draft.linkVideo?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: JSONObject.NULL
            )
        }

        return request(
            token,
            "salvar_rascunho_ocorrencia",
            body
        ) { response ->
            parseId(response)
        }
    }

    suspend fun listarOcorrencias(
        token: String,
        situacao: OccurrenceStatus = OccurrenceStatus.PUBLICADA,
        limite: Int = 30,
        offset: Int = 0
    ): OccurrenceResult<List<OccurrenceSummary>> {

        val body = JSONObject().apply {
            put("p_situacao", situacao.value)
            put("p_limite", limite.coerceIn(1, 100))
            put("p_offset", offset.coerceAtLeast(0))
        }

        return request(
            token,
            "listar_ocorrencias",
            body
        ) { response ->

            val array = JSONArray(response)

            List(array.length()) { index ->
                parseSummary(
                    array.getJSONObject(index)
                )
            }
        }
    }

    suspend fun consultarOcorrencia(
        token: String,
        ocorrenciaId: String
    ): OccurrenceResult<OccurrenceDetail> {

        val body = JSONObject().apply {
            put("p_ocorrencia_id", ocorrenciaId)
        }

        return request(
            token,
            "consultar_ocorrencia",
            body
        ) { response ->
            parseDetail(JSONObject(response))
        }
    }

    suspend fun publicarOcorrencia(
        token: String,
        ocorrenciaId: String
    ): OccurrenceResult<String> {

        val body = JSONObject().apply {
            put("p_ocorrencia_id", ocorrenciaId)
        }

        return request(
            token,
            "publicar_ocorrencia",
            body
        ) { response ->
            parseId(response)
        }
    }

    suspend fun arquivarOcorrencia(
        token: String,
        ocorrenciaId: String
    ): OccurrenceResult<String> {

        val body = JSONObject().apply {
            put("p_ocorrencia_id", ocorrenciaId)
        }

        return request(
            token,
            "arquivar_ocorrencia",
            body
        ) { response ->
            parseId(response)
        }
    }

    suspend fun excluirOcorrencia(
        token: String,
        ocorrenciaId: String,
        motivo: String = ""
    ): OccurrenceResult<String> {

        val body = JSONObject().apply {
            put("p_ocorrencia_id", ocorrenciaId)
            put("p_motivo", motivo.trim())
        }

        return request(
            token,
            "excluir_ocorrencia",
            body
        ) { response ->
            parseId(response)
        }
    }

    suspend fun reservarEvidencia(
        token: String,
        ocorrenciaId: String,
        nomeArquivo: String,
        tipoMime: String,
        tamanhoBytes: Long
    ): OccurrenceResult<EvidenceReservation> {

        val body = JSONObject().apply {
            put("p_ocorrencia_id", ocorrenciaId)
            put("p_nome_arquivo", nomeArquivo)
            put("p_tipo_mime", tipoMime)
            put("p_tamanho_bytes", tamanhoBytes)
        }

        return request(
            token,
            "reservar_evidencia_ocorrencia",
            body
        ) { response ->

            val json = JSONObject(response)

            EvidenceReservation(
                id = json.getString("id"),
                caminho = json.getString("caminho"),
                ordem = json.getInt("ordem")
            )
        }
    }

    suspend fun confirmarEvidencia(
        token: String,
        evidenciaId: String
    ): OccurrenceResult<Boolean> {

        val body = JSONObject().apply {
            put("p_evidencia_id", evidenciaId)
        }

        return request(
            token,
            "confirmar_evidencia_ocorrencia",
            body
        ) { response ->
            val value = JSONTokener(response).nextValue()
            require(value == true)
            true
        }
    }

    suspend fun autorizarRemocaoEvidencia(
        token: String,
        evidenciaId: String
    ): OccurrenceResult<String> {

        val body = JSONObject().apply {
            put("p_evidencia_id", evidenciaId)
        }

        return request(
            token,
            "autorizar_remocao_evidencia",
            body
        ) { response ->
            parseId(response)
        }
    }

    suspend fun finalizarRemocaoEvidencia(
        token: String,
        evidenciaId: String
    ): OccurrenceResult<Boolean> {

        val body = JSONObject().apply {
            put("p_evidencia_id", evidenciaId)
        }

        return request(
            token,
            "finalizar_remocao_evidencia",
            body
        ) { response ->
            val value = JSONTokener(response).nextValue()
            require(value == true)
            true
        }
    }
}
