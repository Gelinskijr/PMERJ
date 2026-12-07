package com.reduto.pmerj.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import org.json.JSONArray
import org.json.JSONTokener
import java.net.URL
import javax.net.ssl.HttpsURLConnection

object AcademyService {

    internal suspend fun <T> rpc(
        token: String,
        function: String,
        body: JSONObject = JSONObject(),
        parser: (String) -> T
    ): PermissionResult<T> = withContext(Dispatchers.IO) {

        if (token.isBlank()) {
            return@withContext PermissionResult<T>(
                false,
                "Sessão indisponível. Entre novamente."
            )
        }

        try {
            val connection = URL(
                SupabaseConfig.URL +
                    "/rest/v1/rpc/$function"
            ).openConnection() as HttpsURLConnection

            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 15000
                connection.readTimeout = 20000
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

                connection.doOutput = true

                connection.outputStream.use {
                    it.write(
                        body.toString()
                            .toByteArray(Charsets.UTF_8)
                    )
                }

                val status = connection.responseCode

                val response = (
                    if (status in 200..299)
                        connection.inputStream
                    else
                        connection.errorStream
                )?.bufferedReader()?.use {
                    it.readText()
                } ?: ""

                if (status in 200..299) {
                    PermissionResult(
                        true,
                        "Operação realizada.",
                        parser(response)
                    )
                } else {
                    val error = runCatching {
                        JSONObject(response)
                    }.getOrNull()

                    val message = when {
                        status == 401 ->
                            "Sessão expirada. Entre novamente."

                        status == 403 ->
                            "Acesso não autorizado."

                        status == 429 ->
                            "Muitas solicitações. Aguarde."

                        error?.optString("code") == "P0001" ->
                            error.optString(
                                "message",
                                "Operação recusada."
                            ).take(500)

                        else ->
                            "Operação recusada pelo servidor ($status)."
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
                "Falha de comunicação ou leitura dos dados."
            )
        }
    }

    internal fun nullableString(
        item: JSONObject,
        key: String
    ): String? {
        return if (!item.has(key) || item.isNull(key))
            null
        else
            item.getString(key)
    }

    internal fun nullableDouble(
        item: JSONObject,
        key: String
    ): Double? {
        return if (!item.has(key) || item.isNull(key))
            null
        else
            item.getDouble(key)
    }

    internal fun nullableInt(
        item: JSONObject,
        key: String
    ): Int? {
        return if (!item.has(key) || item.isNull(key))
            null
        else
            item.getInt(key)
    }

    internal fun nullableBoolean(
        item: JSONObject,
        key: String
    ): Boolean? {
        return if (!item.has(key) || item.isNull(key))
            null
        else
            item.getBoolean(key)
    }

    internal fun <T> parseList(
        response: String,
        parser: (JSONObject) -> T
    ): List<T> {
        val array = JSONArray(response)

        return (0 until array.length()).map {
            parser(array.getJSONObject(it))
        }
    }

    internal fun parseUuid(
        response: String
    ): String {
        val value = JSONTokener(response).nextValue()

        require(value is String)

        return java.util.UUID.fromString(value).toString()
    }

    suspend fun minhaMatricula(
        token: String
    ): PermissionResult<List<AcademyEnrollment>> {

        return rpc(
            token,
            "academia_minha_matricula"
        ) { response ->

            parseList(response) { item ->

                AcademyEnrollment(
                    id = item.getString("matricula_id"),
                    numero = item.getLong("numero"),
                    turmaId = item.getString("turma_id"),
                    turmaNome = item.getString("turma_nome"),
                    turmaSituacao = item.getString("turma_situacao"),
                    coordenadorNome = item.getString("coordenador_nome"),
                    coordenadorPatente = item.getString("coordenador_patente"),
                    situacao = item.getString("situacao"),
                    matriculadoEm = item.getString("matriculado_em"),
                    dataInicio = nullableString(item, "data_inicio"),
                    dataPrevisaoFim = nullableString(item, "data_previsao_fim")
                )
            }
        }
    }

    private fun parseReport(
        response: String
    ): AcademyReport {

        val item = JSONObject(response)

        val array = item.getJSONArray("avaliacoes")

        val avaliacoes = (0 until array.length()).map {

            val p = array.getJSONObject(it)

            AcademyReportItem(
                id = p.getString("id"),
                numero = p.getLong("numero"),
                titulo = p.getString("titulo"),
                notaMinima = p.getDouble("nota_minima"),
                notaOriginal = nullableDouble(p, "nota_original"),
                notaRecuperacao = nullableDouble(p, "nota_recuperacao"),
                melhorNota = nullableDouble(p, "melhor_nota"),
                tentativas = p.getInt("tentativas"),
                situacao = p.getString("situacao")
            )
        }

        return AcademyReport(
            matriculaId = item.getString("matricula_id"),
            policialNome = item.getString("policial_nome"),
            turmaNome = item.getString("turma_nome"),
            situacao = item.getString("situacao_academica"),
            mediaGeral = nullableDouble(item, "media_geral"),
            frequencia = nullableDouble(item, "frequencia"),
            totalProvas = item.getInt("total_provas"),
            provasRealizadas = nullableInt(item, "provas_realizadas"),
            provasAprovadas = nullableInt(item, "provas_aprovadas"),
            provasReprovadas = nullableInt(item, "provas_reprovadas"),
            provasPendentes = nullableInt(item, "provas_pendentes"),
            presencas = item.getInt("presencas"),
            atrasos = item.getInt("atrasos"),
            ausencias = item.getInt("ausencias"),
            justificadas = item.getInt("justificadas"),
            frequenciasPendentes = item.getInt("frequencias_pendentes"),
            resultadosBloqueados = item.optBoolean(
                "resultados_bloqueados",
                false
            ),
            avaliacoes = avaliacoes
        )
    }

    suspend fun meuBoletim(
        token: String,
        matriculaId: String? = null
    ): PermissionResult<AcademyReport> {

        return rpc(
            token,
            "academia_meu_boletim",
            JSONObject().put(
                "p_matricula_id",
                matriculaId ?: JSONObject.NULL
            ),
            ::parseReport
        )
    }

    suspend fun consultarBoletim(
        token: String,
        matriculaId: String
    ): PermissionResult<AcademyReport> {

        return rpc(
            token,
            "academia_consultar_boletim",
            JSONObject().put(
                "p_matricula_id",
                matriculaId
            ),
            ::parseReport
        )
    }

    private fun parseCertificates(
        response: String
    ): List<AcademyCertificate> {

        return parseList(response) { item ->

            AcademyCertificate(
                id = item.getString("id"),
                numero = item.getLong("numero"),
                policialNome = item.getString("policial_nome"),
                turmaNome = item.getString("turma_nome"),
                mediaFinal = item.getDouble("media_final"),
                frequencia = item.getDouble("frequencia"),
                emitenteNome = item.getString("emitente_nome"),
                emitentePatente = item.getString("emitente_patente"),
                codigoVerificacao = item.getString("codigo_verificacao"),
                situacao = item.getString("situacao"),
                emitidoEm = item.getString("emitido_em"),
                motivoRevogacao = nullableString(
                    item,
                    "motivo_revogacao"
                )
            )
        }
    }

    suspend fun meusCertificados(
        token: String
    ): PermissionResult<List<AcademyCertificate>> {

        return rpc(
            token,
            "academia_meus_certificados",
            parser = ::parseCertificates
        )
    }

    suspend fun listarCertificados(
        token: String,
        turmaId: String? = null
    ): PermissionResult<List<AcademyCertificate>> {

        return rpc(
            token,
            "academia_listar_certificados",
            JSONObject().put(
                "p_turma_id",
                turmaId ?: JSONObject.NULL
            ),
            ::parseCertificates
        )
    }

    suspend fun formarAluno(
        token: String,
        matriculaId: String
    ): PermissionResult<String> {

        return rpc(
            token,
            "academia_formar_aluno",
            JSONObject().put(
                "p_matricula_id",
                matriculaId
            ),
            ::parseUuid
        )
    }

    suspend fun revogarCertificado(
        token: String,
        certificadoId: String,
        motivo: String
    ): PermissionResult<String> {

        return rpc(
            token,
            "academia_revogar_certificado",
            JSONObject()
                .put("p_certificado_id", certificadoId)
                .put("p_motivo", motivo),
            ::parseUuid
        )
    }

    suspend fun definirSituacaoAluno(
        token: String,
        matriculaId: String,
        situacao: String,
        motivo: String
    ): PermissionResult<String> {

        return rpc(
            token,
            "academia_definir_situacao_aluno",
            JSONObject()
                .put("p_matricula_id", matriculaId)
                .put("p_situacao", situacao)
                .put("p_motivo", motivo),
            ::parseUuid
        )
    }

    suspend fun consultarAprovacao(
        token: String,
        matriculaId: String
    ): PermissionResult<JSONObject> {

        return rpc(
            token,
            "academia_consultar_aprovacao",
            JSONObject().put(
                "p_matricula_id",
                matriculaId
            )
        ) { JSONObject(it) }
    }
}
