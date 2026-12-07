package com.reduto.pmerj.data

import android.os.SystemClock
import java.util.Locale

class AcademyExamClock(
    segundosServidor: Long,
    latenciaMillis: Long = 0L
) {

    private val inicio = SystemClock.elapsedRealtime()

    private val duracaoMillis = (
        segundosServidor.coerceIn(0L, 10800L) * 1000L -
            latenciaMillis.coerceAtLeast(0L)
    ).coerceAtLeast(0L)

    fun segundosRestantes(): Long {

        val decorrido =
            SystemClock.elapsedRealtime() - inicio

        val restante =
            (duracaoMillis - decorrido).coerceAtLeast(0L)

        return (restante + 999L) / 1000L
    }

    fun expirado(): Boolean {
        return segundosRestantes() == 0L
    }

    fun formatado(): String {

        val total = segundosRestantes()

        val horas = total / 3600L
        val minutos = (total % 3600L) / 60L
        val segundos = total % 60L

        return if (horas > 0L) {
            String.format(
                Locale.ROOT,
                "%02d:%02d:%02d",
                horas,
                minutos,
                segundos
            )
        } else {
            String.format(
                Locale.ROOT,
                "%02d:%02d",
                minutos,
                segundos
            )
        }
    }
}
