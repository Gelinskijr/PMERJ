package com.reduto.pmerj.data

import android.os.SystemClock

class ServiceClock {

    private var ativo = false
    private var segundosBase = 0L
    private var referencia = 0L
    private var limiteSegundos: Long? = null

    fun sincronizar(
        servico: ServicoAtivo,
        limiteMinutos: Int? = null
    ) {
        ativo = servico.emServico

        segundosBase = servico.duracaoSegundos
            .coerceAtLeast(0L)

        referencia = SystemClock.elapsedRealtime()

        limiteSegundos = limiteMinutos
            ?.takeIf { it > 0 }
            ?.toLong()
            ?.times(60L)

        if (!ativo) {
            segundosBase = 0L
        }
    }

    fun atualizarLimite(limiteMinutos: Int?) {
        limiteSegundos = limiteMinutos
            ?.takeIf { it > 0 }
            ?.toLong()
            ?.times(60L)
    }

    fun estaAtivo(): Boolean = ativo

    fun segundosAtuais(): Long {
        if (!ativo) return 0L

        val decorrido = (
            SystemClock.elapsedRealtime() - referencia
        ).coerceAtLeast(0L) / 1000L

        val total = segundosBase + decorrido

        return limiteSegundos?.let {
            total.coerceAtMost(it)
        } ?: total
    }

    fun tempoFormatado(): String {
        return ServiceTimeFormatter.cronometro(
            segundosAtuais()
        )
    }

    fun atingiuLimite(): Boolean {
        val limite = limiteSegundos ?: return false

        return ativo && segundosAtuais() >= limite
    }

    fun segundosRestantes(): Long? {
        if (!ativo) return null

        val limite = limiteSegundos ?: return null

        return (limite - segundosAtuais())
            .coerceAtLeast(0L)
    }

    fun limpar() {
        ativo = false
        segundosBase = 0L
        referencia = 0L
        limiteSegundos = null
    }
}
