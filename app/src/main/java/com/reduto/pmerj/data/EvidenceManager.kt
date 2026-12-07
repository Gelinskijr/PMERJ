package com.reduto.pmerj.data

import android.content.Context
import android.net.Uri

object EvidenceManager {

    suspend fun adicionarEvidencia(
        context: Context,
        token: String,
        ocorrenciaId: String,
        uri: Uri
    ): OccurrenceResult<String> {

        val leitura = EvidenceImageReader.read(
            context,
            uri
        )

        val imagem = leitura.data

        if (!leitura.success || imagem == null) {
            return OccurrenceResult(
                false,
                leitura.message
            )
        }

        val reserva = OccurrenceService.reservarEvidencia(
            token = token,
            ocorrenciaId = ocorrenciaId,
            nomeArquivo = imagem.nomeArquivo,
            tipoMime = imagem.tipoMime,
            tamanhoBytes = imagem.tamanhoBytes
        )

        val evidencia = reserva.data

        if (!reserva.success || evidencia == null) {
            return OccurrenceResult(
                false,
                reserva.message
            )
        }

        val envio = EvidenceService.enviarImagem(
            token = token,
            caminho = evidencia.caminho,
            tipoMime = imagem.tipoMime,
            imagem = imagem.bytes
        )

        if (!envio.success) {
            return OccurrenceResult(
                success = false,
                message = "Envio não confirmado. Atualize a ocorrência para verificar a evidência pendente.",
                data = evidencia.id
            )
        }

        val confirmacao = OccurrenceService.confirmarEvidencia(
            token = token,
            evidenciaId = evidencia.id
        )

        if (!confirmacao.success) {
            return OccurrenceResult(
                success = false,
                message = "Imagem enviada, mas a confirmação está pendente.",
                data = evidencia.id
            )
        }

        return OccurrenceResult(
            success = true,
            message = "Evidência adicionada com sucesso.",
            data = evidencia.id
        )
    }

    suspend fun confirmarPendente(
        token: String,
        evidenciaId: String
    ): OccurrenceResult<Boolean> {

        return OccurrenceService.confirmarEvidencia(
            token = token,
            evidenciaId = evidenciaId
        )
    }

    suspend fun removerEvidencia(
        token: String,
        evidenciaId: String
    ): OccurrenceResult<Boolean> {

        val autorizacao =
            OccurrenceService.autorizarRemocaoEvidencia(
                token = token,
                evidenciaId = evidenciaId
            )

        val caminho = autorizacao.data

        if (!autorizacao.success || caminho == null) {
            return OccurrenceResult(
                false,
                autorizacao.message
            )
        }

        val exclusao = EvidenceService.excluirImagem(
            token = token,
            caminho = caminho
        )

        if (!exclusao.success) {
            return OccurrenceResult(
                false,
                "Remoção pendente. Tente novamente."
            )
        }

        val finalizacao =
            OccurrenceService.finalizarRemocaoEvidencia(
                token = token,
                evidenciaId = evidenciaId
            )

        if (!finalizacao.success) {
            return OccurrenceResult(
                false,
                "Remoção não finalizada. Atualize a ocorrência e tente novamente."
            )
        }

        return OccurrenceResult(
            success = true,
            message = "Evidência removida com sucesso.",
            data = true
        )
    }

    suspend fun carregarEvidencia(
        token: String,
        evidencia: OccurrenceEvidence
    ): OccurrenceResult<ByteArray> {

        if (!evidencia.confirmado || evidencia.removendo) {
            return OccurrenceResult(
                false,
                "Evidência indisponível."
            )
        }

        return EvidenceService.baixarImagem(
            token = token,
            caminho = evidencia.caminho
        )
    }
}
