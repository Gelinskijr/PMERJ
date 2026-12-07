package com.reduto.pmerj.data

import org.json.JSONObject

object AcademyAttendanceService {

    private suspend fun mutation(
        token: String,
        function: String,
        body: JSONObject
    ): PermissionResult<String> {
        return AcademyService.rpc(
            token,
            function,
            body,
            AcademyService::parseUuid
        )
    }

    suspend fun listarAulas(
        token: String,
        turmaId: String? = null,
        limite: Int = 50,
        offset: Int = 0
    ): PermissionResult<List<JSONObject>> {

        return AcademyService.rpc(
            token,
            "academia_listar_aulas",
            JSONObject()
                .put("p_turma_id", turmaId ?: JSONObject.NULL)
                .put("p_limite", limite)
                .put("p_offset", offset)
        ) { response ->
            AcademyService.parseList(response) { it }
        }
    }

    suspend fun agendarAula(
        token: String,
        turmaId: String,
        instrutorId: String,
        titulo: String,
        descricao: String,
        inicioPrevisto: String,
        duracaoMinutos: Int
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_agendar_aula",
            JSONObject()
                .put("p_turma_id", turmaId)
                .put("p_instrutor_id", instrutorId)
                .put("p_titulo", titulo)
                .put("p_descricao", descricao)
                .put("p_inicio_previsto", inicioPrevisto)
                .put("p_duracao_minutos", duracaoMinutos)
        )
    }

    suspend fun iniciarAula(
        token: String,
        aulaId: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_iniciar_aula",
            JSONObject().put("p_aula_id", aulaId)
        )
    }

    suspend fun concluirAula(
        token: String,
        aulaId: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_concluir_aula",
            JSONObject().put("p_aula_id", aulaId)
        )
    }

    suspend fun cancelarAula(
        token: String,
        aulaId: String,
        motivo: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_cancelar_aula",
            JSONObject()
                .put("p_aula_id", aulaId)
                .put("p_motivo", motivo)
        )
    }

    suspend fun reagendarAula(
        token: String,
        aulaId: String,
        inicioPrevisto: String,
        duracaoMinutos: Int,
        motivo: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_reagendar_aula",
            JSONObject()
                .put("p_aula_id", aulaId)
                .put("p_inicio_previsto", inicioPrevisto)
                .put("p_duracao_minutos", duracaoMinutos)
                .put("p_motivo", motivo)
        )
    }

    suspend fun listarChamada(
        token: String,
        aulaId: String
    ): PermissionResult<List<JSONObject>> {

        return AcademyService.rpc(
            token,
            "academia_listar_chamada",
            JSONObject().put("p_aula_id", aulaId)
        ) { response ->
            AcademyService.parseList(response) { it }
        }
    }

    suspend fun registrarFrequencia(
        token: String,
        aulaId: String,
        matriculaId: String,
        situacao: String,
        observacao: String = ""
    ): PermissionResult<String> {

        if (situacao !in setOf(
                "presente",
                "ausente",
                "atrasado",
                "justificado"
            )
        ) {
            return PermissionResult(
                false,
                "Situação de frequência inválida."
            )
        }

        return mutation(
            token,
            "academia_registrar_frequencia",
            JSONObject()
                .put("p_aula_id", aulaId)
                .put("p_matricula_id", matriculaId)
                .put("p_situacao", situacao)
                .put("p_observacao", observacao)
        )
    }

    suspend fun minhaFrequencia(
        token: String
    ): PermissionResult<List<JSONObject>> {

        return AcademyService.rpc(
            token,
            "academia_minha_frequencia"
        ) { response ->
            AcademyService.parseList(response) { it }
        }
    }

    suspend fun estatisticasFrequencia(
        token: String,
        matriculaId: String
    ): PermissionResult<JSONObject> {

        return AcademyService.rpc(
            token,
            "academia_estatisticas_frequencia",
            JSONObject().put(
                "p_matricula_id",
                matriculaId
            )
        ) { JSONObject(it) }
    }
}
