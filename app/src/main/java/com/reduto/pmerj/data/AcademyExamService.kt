package com.reduto.pmerj.data

import org.json.JSONObject
import org.json.JSONArray

object AcademyExamService {

    private suspend fun mutation(
        token: String,
        function: String,
        body: JSONObject
    ): PermissionResult<Unit> {
        return AcademyService.rpc(
            token,
            function,
            body
        ) { Unit }
    }

    private suspend fun list(
        token: String,
        function: String,
        body: JSONObject = JSONObject()
    ): PermissionResult<List<JSONObject>> {
        return AcademyService.rpc(
            token,
            function,
            body
        ) { response ->
            AcademyService.parseList(response) { it }
        }
    }

    suspend fun listarProvas(
        token: String,
        turmaId: String? = null,
        busca: String = "",
        incluirArquivadas: Boolean = false,
        limite: Int = 50,
        offset: Int = 0
    ): PermissionResult<List<JSONObject>> {

        return list(
            token,
            "academia_listar_provas",
            JSONObject()
                .put("p_turma_id", turmaId ?: JSONObject.NULL)
                .put("p_busca", busca)
                .put("p_incluir_arquivadas", incluirArquivadas)
                .put("p_limite", limite)
                .put("p_offset", offset)
        )
    }

    suspend fun consultarProva(
        token: String,
        provaId: String
    ): PermissionResult<JSONObject> {

        return AcademyService.rpc(
            token,
            "academia_consultar_prova",
            JSONObject().put("p_prova_id", provaId)
        ) { JSONObject(it) }
    }

    suspend fun criarProva(
        token: String,
        turmaId: String?,
        titulo: String,
        quantidadeQuestoes: Int,
        tipo: String = "regular"
    ): PermissionResult<String> {

        return AcademyService.rpc(
            token,
            "academia_criar_prova",
            JSONObject()
                .put("p_turma_id", turmaId ?: JSONObject.NULL)
                .put("p_titulo", titulo)
                .put("p_quantidade_questoes", quantidadeQuestoes)
                .put("p_tipo", tipo),
            AcademyService::parseUuid
        )
    }

    suspend fun configurarProva(
        token: String,
        provaId: String,
        titulo: String,
        descricao: String,
        instrucoes: String,
        quantidade: Int,
        duracao: Int,
        notaMinima: Double,
        tentativas: Int,
        embaralharQuestoes: Boolean,
        embaralharAlternativas: Boolean,
        mostrarGabarito: Boolean,
        disponivelDe: String?,
        disponivelAte: String?
    ): PermissionResult<Unit> {

        return mutation(
            token,
            "academia_configurar_prova",
            JSONObject()
                .put("p_prova_id", provaId)
                .put("p_titulo", titulo)
                .put("p_descricao", descricao)
                .put("p_instrucoes", instrucoes)
                .put("p_quantidade", quantidade)
                .put("p_duracao", duracao)
                .put("p_nota_minima", notaMinima)
                .put("p_tentativas", tentativas)
                .put("p_embaralhar_questoes", embaralharQuestoes)
                .put("p_embaralhar_alternativas", embaralharAlternativas)
                .put("p_mostrar_gabarito", mostrarGabarito)
                .put("p_disponivel_de", disponivelDe ?: JSONObject.NULL)
                .put("p_disponivel_ate", disponivelAte ?: JSONObject.NULL)
        )
    }

    suspend fun definirQuestoes(
        token: String,
        provaId: String,
        questoes: List<String>
    ): PermissionResult<Unit> {

        return mutation(
            token,
            "academia_definir_questoes_prova",
            JSONObject()
                .put("p_prova_id", provaId)
                .put("p_questoes", JSONArray(questoes))
        )
    }

    suspend fun definirTurmas(
        token: String,
        provaId: String,
        turmas: List<String>
    ): PermissionResult<Unit> {

        return mutation(
            token,
            "academia_definir_turmas_prova",
            JSONObject()
                .put("p_prova_id", provaId)
                .put("p_turmas", JSONArray(turmas))
        )
    }

    suspend fun publicarProva(
        token: String,
        provaId: String
    ): PermissionResult<Unit> {

        return mutation(
            token,
            "academia_publicar_prova",
            JSONObject().put("p_prova_id", provaId)
        )
    }

    suspend fun alterarSituacaoProva(
        token: String,
        provaId: String,
        situacao: String,
        motivo: String = ""
    ): PermissionResult<Unit> {

        return mutation(
            token,
            "academia_alterar_situacao_prova",
            JSONObject()
                .put("p_prova_id", provaId)
                .put("p_situacao", situacao)
                .put("p_motivo", motivo)
        )
    }

    suspend fun vincularRecuperacao(
        token: String,
        provaId: String,
        provaOriginalId: String
    ): PermissionResult<Unit> {

        return mutation(
            token,
            "academia_vincular_recuperacao",
            JSONObject()
                .put("p_prova_id", provaId)
                .put("p_prova_original_id", provaOriginalId)
        )
    }

    // PORTAL DO ALUNO

    suspend fun minhasProvas(
        token: String
    ): PermissionResult<List<JSONObject>> {

        return list(
            token,
            "academia_listar_minhas_provas"
        )
    }

    suspend fun podeRealizarProva(
        token: String,
        provaId: String
    ): PermissionResult<Boolean> {

        return AcademyService.rpc(
            token,
            "academia_pode_realizar_prova",
            JSONObject().put("p_prova_id", provaId)
        ) { response ->
            when (response.trim()) {
                "true" -> true
                "false" -> false
                else -> error("Resposta inválida.")
            }
        }
    }

    suspend fun iniciarTentativa(
        token: String,
        provaId: String
    ): PermissionResult<String> {

        return AcademyService.rpc(
            token,
            "academia_iniciar_tentativa",
            JSONObject().put("p_prova_id", provaId),
            AcademyService::parseUuid
        )
    }

    suspend fun consultarTentativa(
        token: String,
        tentativaId: String
    ): PermissionResult<JSONObject> {

        return AcademyService.rpc(
            token,
            "academia_consultar_tentativa",
            JSONObject().put("p_tentativa_id", tentativaId)
        ) { JSONObject(it) }
    }

    fun interpretarTentativa(
        item: JSONObject
    ): AcademyExamAttempt {

        require(item.getString("situacao") == "em_andamento")

        val questoesArray = item.getJSONArray("questoes")

        val questoes = (0 until questoesArray.length()).map { i ->

            val q = questoesArray.getJSONObject(i)
            val alternativasArray = q.getJSONArray("alternativas")

            val alternativas =
                (0 until alternativasArray.length()).map { j ->

                    val a = alternativasArray.getJSONObject(j)

                    AcademyExamAlternative(
                        id = a.getString("id"),
                        ordem = a.getInt("ordem"),
                        texto = a.getString("texto")
                    )
                }

            AcademyExamQuestion(
                id = q.getString("id"),
                ordem = q.getInt("ordem"),
                enunciado = q.getString("enunciado"),
                respostaId = AcademyService.nullableString(
                    q,
                    "resposta_id"
                ),
                alternativas = alternativas.sortedBy { it.ordem }
            )
        }

        return AcademyExamAttempt(
            id = item.getString("id"),
            numero = item.getLong("numero"),
            provaId = item.getString("prova_id"),
            titulo = item.getString("titulo"),
            instrucoes = item.optString("instrucoes", ""),
            tentativa = item.getInt("tentativa"),
            situacao = item.getString("situacao"),
            totalQuestoes = item.getInt("total_questoes"),
            iniciadaEm = item.getString("iniciada_em"),
            prazoFinal = item.getString("prazo_final"),
            horarioServidor = item.getString("horario_servidor"),
            tempoRestanteSegundos =
                item.getLong("tempo_restante_segundos")
                    .coerceAtLeast(0L),
            respondidas = item.getInt("respondidas"),
            questoes = questoes.sortedBy { it.ordem }
        )
    }

    suspend fun salvarResposta(
        token: String,
        tentativaId: String,
        questaoId: String,
        alternativaId: String
    ): PermissionResult<Unit> {

        return mutation(
            token,
            "academia_salvar_resposta",
            JSONObject()
                .put("p_tentativa_id", tentativaId)
                .put("p_questao_id", questaoId)
                .put("p_alternativa_id", alternativaId)
        )
    }

    suspend fun limparResposta(
        token: String,
        tentativaId: String,
        questaoId: String
    ): PermissionResult<Unit> {

        return mutation(
            token,
            "academia_limpar_resposta",
            JSONObject()
                .put("p_tentativa_id", tentativaId)
                .put("p_questao_id", questaoId)
        )
    }

    suspend fun entregarTentativa(
        token: String,
        tentativaId: String
    ): PermissionResult<Unit> {

        return mutation(
            token,
            "academia_entregar_tentativa",
            JSONObject().put("p_tentativa_id", tentativaId)
        )
    }

    suspend fun meuHistorico(
        token: String,
        limite: Int = 50,
        offset: Int = 0
    ): PermissionResult<List<AcademyExamHistory>> {

        return AcademyService.rpc(
            token,
            "academia_meu_historico_tentativas",
            JSONObject()
                .put("p_limite", limite)
                .put("p_offset", offset)
        ) { response ->

            AcademyService.parseList(response) { item ->

                AcademyExamHistory(
                    id = item.getString("id"),
                    numero = item.getLong("numero"),
                    provaId = item.getString("prova_id"),
                    provaTitulo = item.getString("prova_titulo"),
                    tentativa = item.getInt("tentativa"),
                    situacao = item.getString("situacao"),
                    totalQuestoes = item.getInt("total_questoes"),
                    respondidas = item.getInt("respondidas"),
                    totalAcertos = AcademyService.nullableInt(
                        item,
                        "total_acertos"
                    ),
                    nota = AcademyService.nullableDouble(
                        item,
                        "nota"
                    ),
                    aprovado = AcademyService.nullableBoolean(
                        item,
                        "aprovado"
                    ),
                    entregueEm = AcademyService.nullableString(
                        item,
                        "entregue_em"
                    )
                )
            }
        }
    }
}
