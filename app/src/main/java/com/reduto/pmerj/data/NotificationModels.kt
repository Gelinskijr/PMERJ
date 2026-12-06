package com.reduto.pmerj.data

data class Notificacao(
    val id: String,
    val destinatarioId: String,
    val titulo: String,
    val mensagem: String,
    val categoria: String,
    val prioridade: String,
    val referenciaTipo: String?,
    val referenciaId: String?,
    val lida: Boolean,
    val lidaEm: String?,
    val criadoEm: String
) {
    val categoriaFormatada: String
        get() = when (categoria) {
            "sistema" -> "Sistema"
            "corregedoria" -> "Corregedoria"
            "mensagem" -> "Mensagem"
            "promocao" -> "Promoção"
            "comunicado" -> "Comunicado"
            "servico" -> "Serviço"
            "ocorrencia" -> "Ocorrência"
            "academia" -> "Academia"
            "efetivo" -> "Efetivo"
            else -> "Geral"
        }

    val urgente: Boolean
        get() = prioridade == "urgente"

    val importante: Boolean
        get() = prioridade == "importante"
}

data class NotificationResult<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null
)

enum class NotificationConnectionState {
    DESCONECTADO,
    CONECTANDO,
    CONECTADO,
    RECONECTANDO,
    ERRO
}
