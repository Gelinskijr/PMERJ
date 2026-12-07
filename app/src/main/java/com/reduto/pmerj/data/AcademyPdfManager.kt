package com.reduto.pmerj.data

object AcademyPdfManager {

    suspend fun enviar(
        token: String,
        materialId: String,
        arquivo: AcademyPdfFile
    ): PermissionResult<Boolean> {

        val reserva = AcademyMaterialService.reservarPdf(
            token,
            materialId,
            arquivo.nome,
            arquivo.bytes.size.toLong()
        )

        val caminho = reserva.data

        if (!reserva.success || caminho.isNullOrBlank()) {
            return PermissionResult(
                false,
                reserva.message
            )
        }

        val upload = AcademyPdfService.enviarPdf(
            token,
            caminho,
            arquivo.bytes
        )

        if (!upload.success) {
            return PermissionResult(
                false,
                "Envio não confirmado. Consulte o material para recuperar ou remover a reserva. ${upload.message}"
            )
        }

        return confirmar(token, materialId)
    }

    suspend fun confirmar(
        token: String,
        materialId: String
    ): PermissionResult<Boolean> {

        val result = AcademyMaterialService.confirmarPdf(
            token,
            materialId
        )

        return if (result.success) {
            PermissionResult(
                true,
                "Documento confirmado.",
                true
            )
        } else {
            PermissionResult(
                false,
                result.message
            )
        }
    }

    suspend fun remover(
        token: String,
        materialId: String
    ): PermissionResult<Boolean> {

        val autorizacao =
            AcademyMaterialService.autorizarRemocaoPdf(
                token,
                materialId
            )

        val caminho = autorizacao.data

        if (
            !autorizacao.success ||
            caminho.isNullOrBlank()
        ) {
            return PermissionResult(
                false,
                autorizacao.message
            )
        }

        val exclusao = AcademyPdfService.excluirPdf(
            token,
            caminho
        )

        val finalizacao =
            AcademyMaterialService.finalizarRemocaoPdf(
                token,
                materialId,
                caminho
            )

        return if (finalizacao.success) {
            PermissionResult(
                true,
                "Documento removido.",
                true
            )
        } else {
            PermissionResult(
                false,
                "Remoção pendente. Tente novamente. ${
                    if (!exclusao.success) {
                        exclusao.message
                    } else {
                        finalizacao.message
                    }
                }"
            )
        }
    }
}
