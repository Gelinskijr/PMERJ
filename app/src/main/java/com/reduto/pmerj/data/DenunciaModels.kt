package com.reduto.pmerj.data

data class Denuncia(
    val id: String,
    val numero: Long,
    val cidadaoId: String,
    val nomeCidadao: String,
    val rgCidadao: String,
    val policialDenunciado: String,
    val motivo: String,
    val descricao: String,
    val evidencias: String?,
    val situacao: String,
    val responsavelId: String?,
    val parecerFinal: String?,
    val criadoEm: String,
    val atualizadoEm: String,
    val concluidoEm: String?
) {

    val protocolo: String
        get() = "COR-" + numero.toString().padStart(6, '0')

    val situacaoFormatada: String
        get() = when (situacao) {
            "pendente" -> "Pendente"
            "em_analise" -> "Em análise"
            "em_atendimento" -> "Em atendimento"
            "concluida" -> "Concluída"
            "arquivada" -> "Arquivada"
            else -> "Desconhecida"
        }
}

data class NovaDenuncia(
    val nomeCidadao: String,
    val rgCidadao: String,
    val policialDenunciado: String,
    val motivo: String,
    val descricao: String,
    val evidencias: String? = null
)

data class DenunciaResult<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null
)
