package com.reduto.pmerj.data

data class ContaArquivada(
    val id: String,
    val nome: String,
    val matricula: String,
    val patente: String,
    val divisao: String,
    val situacao: String,
    val arquivadoEm: String?,
    val arquivadoPor: String?,
    val motivoArquivamento: String?
)

data class ContaIncompleta(
    val id: String,
    val email: String?,
    val criadoEm: String,
    val emailConfirmado: Boolean
)

data class AccountResult<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null
)

enum class AccountAction {
    ARQUIVAR,
    RESTAURAR,
    BLOQUEAR,
    DESBLOQUEAR
}
