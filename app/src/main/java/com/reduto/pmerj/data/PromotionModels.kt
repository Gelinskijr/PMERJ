package com.reduto.pmerj.data

data class Promocao(
    val id: String,
    val numero: Long,
    val policialId: String,
    val policialNome: String,
    val autorId: String,
    val autorNome: String,
    val patenteAnterior: String,
    val patenteNova: String,
    val nivelAnterior: Int,
    val nivelNovo: Int,
    val tipo: String,
    val motivo: String,
    val criadoEm: String
) {
    val protocolo: String
        get() = "PRM-${numero.toString().padStart(6, '0')}"

    val isPromocao: Boolean
        get() = tipo == "promocao"

    val tipoFormatado: String
        get() = when (tipo) {
            "promocao" -> "Promoção"
            "rebaixamento" -> "Rebaixamento"
            else -> "Movimentação"
        }
}

data class MovimentacaoPatente(
    val policialId: String,
    val novaPatente: String,
    val patenteEsperada: String,
    val motivo: String
)

data class PromotionResult<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null
)
