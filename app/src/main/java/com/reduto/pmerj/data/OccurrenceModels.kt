package com.reduto.pmerj.data

data class OccurrenceResult<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null
)

enum class OccurrenceStatus(
    val value: String,
    val label: String
) {
    RASCUNHO("rascunho", "Rascunho"),
    PUBLICADA("publicada", "Publicada"),
    ARQUIVADA("arquivada", "Arquivada"),
    EXCLUIDA("excluida", "Excluída")
}

data class OccurrenceSummary(
    val id: String,
    val numero: Long,
    val autorId: String,
    val autorNome: String,
    val autorPatente: String,
    val titulo: String,
    val jogador: String,
    val localOcorrencia: String,
    val situacao: String,
    val totalEvidencias: Int,
    val evidenciasConfirmadas: Int,
    val criadoEm: String,
    val atualizadoEm: String,
    val publicadoEm: String?,
    val arquivadoEm: String?,
    val podeEditar: Boolean,
    val podeArquivar: Boolean,
    val podeExcluir: Boolean
) {
    val protocolo: String
        get() = "OCR-${numero.toString().padStart(6, '0')}"

    val situacaoFormatada: String
        get() = OccurrenceStatus.values()
            .firstOrNull { it.value == situacao }
            ?.label ?: situacao
}

data class OccurrenceEvidence(
    val id: String,
    val caminho: String,
    val nomeArquivo: String,
    val tipoMime: String,
    val tamanhoBytes: Long,
    val ordem: Int,
    val confirmado: Boolean,
    val removendo: Boolean,
    val criadoEm: String
)

data class OccurrenceDetail(
    val id: String,
    val numero: Long,
    val autorId: String,
    val autorNome: String,
    val autorPatente: String,
    val titulo: String,
    val jogador: String,
    val localOcorrencia: String,
    val materiaisApreendidos: String,
    val relatorio: String,
    val linkVideo: String?,
    val situacao: String,
    val criadoEm: String,
    val atualizadoEm: String,
    val publicadoEm: String?,
    val arquivadoEm: String?,
    val evidencias: List<OccurrenceEvidence>,
    val podeEditar: Boolean,
    val podeArquivar: Boolean,
    val podeExcluir: Boolean
) {
    val protocolo: String
        get() = "OCR-${numero.toString().padStart(6, '0')}"

    val situacaoFormatada: String
        get() = OccurrenceStatus.values()
            .firstOrNull { it.value == situacao }
            ?.label ?: situacao

    val evidenciasConfirmadas: Int
        get() = evidencias.count {
            it.confirmado && !it.removendo
        }

    val podePublicar: Boolean
        get() = podeEditar &&
            titulo.trim().length >= 5 &&
            jogador.isNotBlank() &&
            localOcorrencia.trim().length >= 3 &&
            materiaisApreendidos.trim().length >= 3 &&
            relatorio.trim().length >= 20 &&
            evidencias.size in 1..5 &&
            evidencias.all {
                it.confirmado && !it.removendo
            }
}

data class OccurrenceDraft(
    val titulo: String = "",
    val jogador: String = "",
    val localOcorrencia: String = "",
    val materiaisApreendidos: String = "",
    val relatorio: String = "",
    val linkVideo: String? = null
)

data class EvidenceReservation(
    val id: String,
    val caminho: String,
    val ordem: Int
)

object OccurrenceLimits {
    const val MAX_EVIDENCIAS = 5
    const val MAX_IMAGEM_BYTES = 5242880L
    const val MAX_TITULO = 150
    const val MAX_JOGADOR = 150
    const val MAX_LOCAL = 200
    const val MAX_MATERIAIS = 3000
    const val MAX_RELATORIO = 5000
    const val MAX_LINK_VIDEO = 1000
    const val MAX_MOTIVO_EXCLUSAO = 1000

    val formatosPermitidos = setOf(
        "image/jpeg",
        "image/png",
        "image/webp"
    )
}
