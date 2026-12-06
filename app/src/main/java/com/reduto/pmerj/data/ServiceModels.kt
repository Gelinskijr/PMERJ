package com.reduto.pmerj.data

data class ServiceResult<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null
)

data class ServicoAtivo(
    val emServico: Boolean,
    val id: String? = null,
    val numero: Long? = null,
    val policialId: String? = null,
    val policialNome: String? = null,
    val patente: String? = null,
    val divisao: String? = null,
    val inicioEm: String? = null,
    val horarioServidor: String,
    val duracaoSegundos: Long = 0
) {
    val protocolo: String
        get() = numero?.let {
            "SRV-${it.toString().padStart(6, '0')}"
        } ?: ""
}

data class JornadaServico(
    val id: String,
    val numero: Long,
    val policialNome: String,
    val patente: String,
    val divisao: String,
    val inicioEm: String,
    val fimEm: String?,
    val situacao: String,
    val duracaoSegundos: Long,
    val motivoEncerramento: String?
) {
    val protocolo: String
        get() = "SRV-${numero.toString().padStart(6, '0')}"

    val situacaoFormatada: String
        get() = when (situacao) {
            "em_servico" -> "Em serviço"
            "encerrado" -> "Encerrado"
            "cancelado" -> "Cancelado"
            else -> situacao
        }
}

data class PolicialEmServico(
    val servicoId: String,
    val numero: Long,
    val policialId: String,
    val nome: String,
    val matricula: String,
    val patente: String,
    val divisao: String,
    val inicioEm: String,
    val duracaoSegundos: Long
)

data class EstatisticasServico(
    val segundosHoje: Long,
    val segundosSemana: Long,
    val segundosMes: Long,
    val segundosTotal: Long,
    val totalJornadas: Long,
    val mediaSegundos: Double,
    val maiorJornadaSegundos: Long,
    val horarioServidor: String
)

data class RankingServico(
    val posicao: Long,
    val policialId: String,
    val nome: String,
    val matricula: String,
    val patente: String,
    val divisao: String,
    val totalSegundos: Long,
    val totalJornadas: Long
)

data class ConfiguracoesServico(
    val metaSemanalMinutos: Int,
    val limiteJornadaMinutos: Int,
    val metaAtiva: Boolean,
    val podeConfigurar: Boolean
)

data class MetaSemanalServico(
    val ativa: Boolean,
    val metaSegundos: Long,
    val realizadosSegundos: Long
) {
    val restantesSegundos: Long
        get() = (metaSegundos - realizadosSegundos)
            .coerceAtLeast(0L)

    val progresso: Float
        get() = if (ativa && metaSegundos > 0) {
            (realizadosSegundos.toDouble() /
                metaSegundos.toDouble())
                .coerceIn(0.0, 1.0).toFloat()
        } else {
            0f
        }

    val percentual: Int
        get() = (progresso * 100).toInt()

    val atingida: Boolean
        get() = ativa && metaSegundos > 0 &&
            realizadosSegundos >= metaSegundos
}

data class JornadaAdministrativa(
    val id: String,
    val numero: Long,
    val policialId: String,
    val policialNome: String,
    val matricula: String,
    val patente: String,
    val divisao: String,
    val inicioEm: String,
    val fimEm: String?,
    val situacao: String,
    val duracaoSegundos: Long,
    val encerradoPor: String?,
    val responsavelNome: String?,
    val motivoEncerramento: String?,
    val podeEncerrar: Boolean,
    val podeCancelar: Boolean
) {
    val protocolo: String
        get() = "SRV-${numero.toString().padStart(6, '0')}"

    val situacaoFormatada: String
        get() = when (situacao) {
            "em_servico" -> "Em serviço"
            "encerrado" -> "Encerrado"
            "cancelado" -> "Cancelado"
            else -> situacao
        }
}

enum class PeriodoRanking(
    val codigo: String,
    val titulo: String
) {
    HOJE("hoje", "Hoje"),
    SEMANA("semana", "Esta semana"),
    MES("mes", "Este mês"),
    GERAL("geral", "Geral")
}

object ServiceTimeFormatter {

    fun cronometro(segundos: Long): String {
        val total = segundos.coerceAtLeast(0L)
        val horas = total / 3600
        val minutos = (total % 3600) / 60
        val restantes = total % 60

        return String.format(
            java.util.Locale.ROOT,
            "%02d:%02d:%02d",
            horas,
            minutos,
            restantes
        )
    }

    fun duracao(segundos: Long): String {
        val total = segundos.coerceAtLeast(0L)
        val horas = total / 3600
        val minutos = (total % 3600) / 60
        val restantes = total % 60

        return when {
            horas > 0 -> "${horas}h ${minutos}m"
            minutos > 0 -> "${minutos}m ${restantes}s"
            else -> "${restantes}s"
        }
    }
}
