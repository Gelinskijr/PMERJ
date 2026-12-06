package com.reduto.pmerj.data

data class ChatMensagem(
    val id: String,
    val denunciaId: String,
    val autorId: String,
    val autorNome: String,
    val autorTipo: String,
    val mensagem: String,
    val criadoEm: String
) {
    val investigador: Boolean
        get() = autorTipo == "investigador"
}

data class ChatResult<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null
)

enum class ChatConnectionState {
    DESCONECTADO,
    CONECTANDO,
    CONECTADO,
    RECONECTANDO,
    ERRO
}
