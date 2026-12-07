package com.reduto.pmerj.data

import org.json.JSONObject

object AcademyClassService {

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

    suspend fun listarTurmas(
        token: String,
        incluirEncerradas: Boolean = false
    ): PermissionResult<List<JSONObject>> {

        return AcademyService.rpc(
            token,
            "academia_listar_turmas",
            JSONObject().put(
                "p_incluir_encerradas",
                incluirEncerradas
            )
        ) { response ->
            AcademyService.parseList(response) { it }
        }
    }

    suspend fun criarTurma(
        token: String,
        nome: String,
        descricao: String,
        coordenadorId: String,
        limiteAlunos: Int = 30,
        dataInicio: String? = null,
        dataPrevisaoFim: String? = null
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_criar_turma",
            JSONObject()
                .put("p_nome", nome)
                .put("p_descricao", descricao)
                .put("p_coordenador_id", coordenadorId)
                .put("p_limite_alunos", limiteAlunos)
                .put(
                    "p_data_inicio",
                    dataInicio ?: JSONObject.NULL
                )
                .put(
                    "p_data_previsao_fim",
                    dataPrevisaoFim ?: JSONObject.NULL
                )
        )
    }

    suspend fun editarTurma(
        token: String,
        turmaId: String,
        nome: String,
        descricao: String,
        limiteAlunos: Int,
        dataInicio: String?,
        dataPrevisaoFim: String?
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_editar_turma",
            JSONObject()
                .put("p_turma_id", turmaId)
                .put("p_nome", nome)
                .put("p_descricao", descricao)
                .put("p_limite_alunos", limiteAlunos)
                .put(
                    "p_data_inicio",
                    dataInicio ?: JSONObject.NULL
                )
                .put(
                    "p_data_previsao_fim",
                    dataPrevisaoFim ?: JSONObject.NULL
                )
        )
    }

    suspend fun iniciarTurma(
        token: String,
        turmaId: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_iniciar_turma",
            JSONObject().put("p_turma_id", turmaId)
        )
    }

    suspend fun concluirTurma(
        token: String,
        turmaId: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_concluir_turma",
            JSONObject().put("p_turma_id", turmaId)
        )
    }

    suspend fun cancelarTurma(
        token: String,
        turmaId: String,
        motivo: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_cancelar_turma",
            JSONObject()
                .put("p_turma_id", turmaId)
                .put("p_motivo", motivo)
        )
    }

    suspend fun substituirCoordenador(
        token: String,
        turmaId: String,
        novoCoordenadorId: String,
        motivo: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_substituir_coordenador",
            JSONObject()
                .put("p_turma_id", turmaId)
                .put(
                    "p_novo_coordenador_id",
                    novoCoordenadorId
                )
                .put("p_motivo", motivo)
        )
    }

    suspend fun listarInstrutores(
        token: String,
        turmaId: String,
        incluirInativos: Boolean = false
    ): PermissionResult<List<JSONObject>> {

        return AcademyService.rpc(
            token,
            "academia_listar_instrutores",
            JSONObject()
                .put("p_turma_id", turmaId)
                .put(
                    "p_incluir_inativos",
                    incluirInativos
                )
        ) { response ->
            AcademyService.parseList(response) { it }
        }
    }

    suspend fun designarInstrutor(
        token: String,
        turmaId: String,
        policialId: String,
        funcao: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_designar_instrutor",
            JSONObject()
                .put("p_turma_id", turmaId)
                .put("p_policial_id", policialId)
                .put("p_funcao", funcao)
        )
    }

    suspend fun removerInstrutor(
        token: String,
        designacaoId: String,
        motivo: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_remover_instrutor",
            JSONObject()
                .put("p_designacao_id", designacaoId)
                .put("p_motivo", motivo)
        )
    }

    suspend fun alterarFuncaoInstrutor(
        token: String,
        designacaoId: String,
        novaFuncao: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_alterar_funcao_instrutor",
            JSONObject()
                .put("p_designacao_id", designacaoId)
                .put("p_nova_funcao", novaFuncao)
        )
    }

    suspend fun listarAlunos(
        token: String,
        turmaId: String,
        incluirEncerrados: Boolean = false
    ): PermissionResult<List<JSONObject>> {

        return AcademyService.rpc(
            token,
            "academia_listar_alunos",
            JSONObject()
                .put("p_turma_id", turmaId)
                .put(
                    "p_incluir_encerrados",
                    incluirEncerrados
                )
        ) { response ->
            AcademyService.parseList(response) { it }
        }
    }

    suspend fun listarRecrutasDisponiveis(
        token: String,
        turmaId: String,
        busca: String = "",
        limite: Int = 50,
        offset: Int = 0
    ): PermissionResult<List<JSONObject>> {

        return AcademyService.rpc(
            token,
            "academia_listar_recrutas_disponiveis",
            JSONObject()
                .put("p_turma_id", turmaId)
                .put("p_busca", busca)
                .put("p_limite", limite)
                .put("p_offset", offset)
        ) { response ->
            AcademyService.parseList(response) { it }
        }
    }

    suspend fun matricularRecruta(
        token: String,
        turmaId: String,
        policialId: String,
        observacoes: String = ""
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_matricular_recruta",
            JSONObject()
                .put("p_turma_id", turmaId)
                .put("p_policial_id", policialId)
                .put("p_observacoes", observacoes)
        )
    }

    suspend fun desligarAluno(
        token: String,
        matriculaId: String,
        motivo: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_desligar_aluno",
            JSONObject()
                .put("p_matricula_id", matriculaId)
                .put("p_motivo", motivo)
        )
    }

    suspend fun configurarFormacao(
        token: String,
        turmaId: String,
        mediaMinima: Double = 7.0,
        frequenciaMinima: Double = 75.0,
        exigirTodasProvas: Boolean = true,
        exigirAprovacaoIndividual: Boolean = true
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_configurar_formacao",
            JSONObject()
                .put("p_turma_id", turmaId)
                .put("p_media_minima", mediaMinima)
                .put(
                    "p_frequencia_minima",
                    frequenciaMinima
                )
                .put(
                    "p_exigir_todas_provas",
                    exigirTodasProvas
                )
                .put(
                    "p_exigir_aprovacao_individual",
                    exigirAprovacaoIndividual
                )
        )
    }
}
