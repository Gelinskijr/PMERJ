package com.reduto.pmerj.data

data class FichaPolicial(
    val id: String,
    val nome: String,
    val rg: String,
    val matricula: String,
    val patente: String,
    val divisao: String,
    val situacao: String,
    val avatarUrl: String?,
    val criadoEm: String,
    val podeEditar: Boolean,
    val podeAfastar: Boolean,
    val podeExonerar: Boolean,
    val podeReintegrar: Boolean,
    val podeVerHistorico: Boolean
) {
    val situacaoFormatada: String
        get() = when (situacao) {
            "ativo" -> "Ativo"
            "afastado" -> "Afastado"
            "exonerado" -> "Exonerado"
            else -> situacao
        }
}

data class NovoPolicial(
    val nome: String,
    val rg: String,
    val matricula: String,
    val patente: String,
    val divisao: String,
    val email: String,
    val senha: String
) {
    override fun toString(): String =
        "NovoPolicial(dados protegidos)"
}

data class EdicaoPolicial(
    val nome: String,
    val rg: String,
    val matricula: String,
    val divisao: String
)

data class HistoricoFuncional(
    val id: Long,
    val autorNome: String,
    val acao: String,
    val detalhes: String,
    val criadoEm: String
) {
    val acaoFormatada: String
        get() = when (acao) {
            "CADASTRAR_POLICIAL" -> "Ingresso na corporacao"
            "EDITAR_POLICIAL" -> "Alteracao cadastral"
            "AFASTAR_POLICIAL" -> "Afastamento funcional"
            "EXONERAR_POLICIAL" -> "Exoneracao"
            "REINTEGRAR_POLICIAL" -> "Reintegracao funcional"
            else -> acao
        }
}

data class CadastroPolicialResult(
    val id: String,
    val nome: String,
    val rg: String,
    val matricula: String,
    val patente: String,
    val divisao: String,
    val situacao: String
)

data class EfetivoResult<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null
)
