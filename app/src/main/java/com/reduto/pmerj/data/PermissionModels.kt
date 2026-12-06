package com.reduto.pmerj.data

data class Permissao(
    val codigo: String,
    val nome: String,
    val categoria: String,
    val permitido: Boolean?
)

data class Patente(
    val id: Long,
    val nome: String,
    val nivel: Int,
    val ativo: Boolean
)

data class PolicialResumo(
    val id: String,
    val nome: String,
    val matricula: String,
    val patente: String,
    val divisao: String,
    val situacao: String
)

data class RegistroAuditoria(
    val id: Long,
    val autorNome: String,
    val acao: String,
    val categoria: String,
    val alvoId: String?,
    val detalhes: String,
    val criadoEm: String
)

data class PermissionResult<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null
)
