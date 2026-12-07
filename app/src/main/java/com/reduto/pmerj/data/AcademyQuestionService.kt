package com.reduto.pmerj.data

import org.json.JSONObject
import org.json.JSONArray

object AcademyQuestionService {

    suspend fun listarQuestoes(
        token: String,
        turmaId: String? = null,
        categoria: String? = null,
        dificuldade: String? = null,
        busca: String = "",
        incluirArquivadas: Boolean = false,
        limite: Int = 50,
        offset: Int = 0
    ): PermissionResult<List<JSONObject>> {

        return AcademyService.rpc(
            token,
            "academia_listar_questoes",
            JSONObject()
                .put("p_turma_id", turmaId ?: JSONObject.NULL)
                .put("p_categoria", categoria ?: JSONObject.NULL)
                .put("p_dificuldade", dificuldade ?: JSONObject.NULL)
                .put("p_busca", busca)
                .put("p_incluir_arquivadas", incluirArquivadas)
                .put("p_limite", limite)
                .put("p_offset", offset)
        ) { response ->
            AcademyService.parseList(response) { it }
        }
    }

    suspend fun consultarQuestao(
        token: String,
        questaoId: String
    ): PermissionResult<JSONObject> {

        return AcademyService.rpc(
            token,
            "academia_consultar_questao",
            JSONObject().put("p_questao_id", questaoId)
        ) { JSONObject(it) }
    }

    suspend fun criarQuestao(
        token: String,
        turmaId: String?,
        enunciado: String,
        categoria: String,
        dificuldade: String
    ): PermissionResult<String> {

        return AcademyService.rpc(
            token,
            "academia_criar_questao",
            JSONObject()
                .put("p_turma_id", turmaId ?: JSONObject.NULL)
                .put("p_enunciado", enunciado)
                .put("p_categoria", categoria)
                .put("p_dificuldade", dificuldade),
            AcademyService::parseUuid
        )
    }

    suspend fun editarQuestao(
        token: String,
        questaoId: String,
        enunciado: String,
        categoria: String,
        dificuldade: String,
        alternativas: List<String>,
        correta: Int,
        explicacao: String = ""
    ): PermissionResult<Unit> {

        if (alternativas.size !in 2..6) {
            return PermissionResult(
                false,
                "Informe entre 2 e 6 alternativas."
            )
        }

        if (alternativas.any { it.isBlank() }) {
            return PermissionResult(
                false,
                "Preencha todas as alternativas."
            )
        }

        if (correta !in 1..alternativas.size) {
            return PermissionResult(
                false,
                "Selecione a alternativa correta."
            )
        }

        return AcademyService.rpc(
            token,
            "academia_editar_questao",
            JSONObject()
                .put("p_questao_id", questaoId)
                .put("p_enunciado", enunciado)
                .put("p_categoria", categoria)
                .put("p_dificuldade", dificuldade)
                .put("p_alternativas", JSONArray(alternativas))
                .put("p_correta", correta)
                .put("p_explicacao", explicacao)
        ) { Unit }
    }

    suspend fun disponibilizarQuestao(
        token: String,
        questaoId: String
    ): PermissionResult<Unit> {

        return AcademyService.rpc(
            token,
            "academia_disponibilizar_questao",
            JSONObject().put("p_questao_id", questaoId)
        ) { Unit }
    }

    suspend fun arquivarQuestao(
        token: String,
        questaoId: String,
        motivo: String
    ): PermissionResult<Unit> {

        return AcademyService.rpc(
            token,
            "academia_arquivar_questao",
            JSONObject()
                .put("p_questao_id", questaoId)
                .put("p_motivo", motivo)
        ) { Unit }
    }
}
