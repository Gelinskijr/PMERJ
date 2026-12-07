package com.reduto.pmerj.data

import org.json.JSONObject
import org.json.JSONTokener

object AcademyMaterialService {

    internal const val BUCKET = "academia-materiais"

    const val MAX_PDF_BYTES = 20 * 1024 * 1024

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

    suspend fun listarMateriais(
        token: String,
        turmaId: String? = null,
        categoria: String? = null,
        busca: String = "",
        incluirArquivados: Boolean = false,
        limite: Int = 50,
        offset: Int = 0
    ): PermissionResult<List<JSONObject>> {

        return AcademyService.rpc(
            token,
            "academia_listar_materiais",
            JSONObject()
                .put("p_turma_id", turmaId ?: JSONObject.NULL)
                .put("p_categoria", categoria ?: JSONObject.NULL)
                .put("p_busca", busca)
                .put("p_incluir_arquivados", incluirArquivados)
                .put("p_limite", limite)
                .put("p_offset", offset)
        ) { response ->
            AcademyService.parseList(response) { it }
        }
    }

    suspend fun criarMaterial(
        token: String,
        turmaId: String?,
        titulo: String,
        descricao: String,
        categoria: String,
        tipo: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_criar_material",
            JSONObject()
                .put("p_turma_id", turmaId ?: JSONObject.NULL)
                .put("p_titulo", titulo)
                .put("p_descricao", descricao)
                .put("p_categoria", categoria)
                .put("p_tipo", tipo)
        )
    }

    suspend fun editarMaterial(
        token: String,
        materialId: String,
        titulo: String,
        descricao: String,
        categoria: String,
        conteudo: String? = null,
        linkExterno: String? = null
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_editar_material",
            JSONObject()
                .put("p_material_id", materialId)
                .put("p_titulo", titulo)
                .put("p_descricao", descricao)
                .put("p_categoria", categoria)
                .put("p_conteudo", conteudo ?: JSONObject.NULL)
                .put("p_link_externo", linkExterno ?: JSONObject.NULL)
        )
    }

    suspend fun consultarMaterial(
        token: String,
        materialId: String
    ): PermissionResult<JSONObject> {

        return AcademyService.rpc(
            token,
            "academia_consultar_material",
            JSONObject().put("p_material_id", materialId)
        ) { JSONObject(it) }
    }

    suspend fun publicarMaterial(
        token: String,
        materialId: String
    ): PermissionResult<Unit> {

        return AcademyService.rpc(
            token,
            "academia_publicar_material",
            JSONObject().put("p_material_id", materialId)
        ) { Unit }
    }

    suspend fun arquivarMaterial(
        token: String,
        materialId: String,
        motivo: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_arquivar_material",
            JSONObject()
                .put("p_material_id", materialId)
                .put("p_motivo", motivo)
        )
    }

    suspend fun reservarPdf(
        token: String,
        materialId: String,
        nomeArquivo: String,
        tamanho: Long
    ): PermissionResult<String> {

        if (tamanho !in 1L..MAX_PDF_BYTES.toLong()) {
            return PermissionResult(
                false,
                "O PDF deve possuir até 20 MB."
            )
        }

        return AcademyService.rpc(
            token,
            "academia_reservar_pdf",
            JSONObject()
                .put("p_material_id", materialId)
                .put("p_nome_arquivo", nomeArquivo)
                .put("p_tamanho", tamanho)
        ) { response ->
            val value = JSONTokener(response).nextValue()
            require(value is String && value.isNotBlank())
            value
        }
    }

    suspend fun confirmarPdf(
        token: String,
        materialId: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_confirmar_pdf",
            JSONObject().put("p_material_id", materialId)
        )
    }

    suspend fun autorizarRemocaoPdf(
        token: String,
        materialId: String
    ): PermissionResult<String> {

        return AcademyService.rpc(
            token,
            "academia_autorizar_remocao_pdf",
            JSONObject().put("p_material_id", materialId)
        ) { response ->
            val value = JSONTokener(response).nextValue()
            require(value is String && value.isNotBlank())
            value
        }
    }

    suspend fun finalizarRemocaoPdf(
        token: String,
        materialId: String,
        caminhoEsperado: String
    ): PermissionResult<String> {

        return mutation(
            token,
            "academia_finalizar_remocao_pdf",
            JSONObject()
                .put("p_material_id", materialId)
                .put("p_caminho_esperado", caminhoEsperado)
        )
    }
}
