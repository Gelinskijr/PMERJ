package com.reduto.pmerj.data

import android.util.Base64
import org.json.JSONObject

object SessionExpiration {

    fun expiresAt(token: String?): Long {
        if (token.isNullOrBlank()) return 0L

        return try {
            val parts = token.split(".")
            if (parts.size != 3) return 0L

            val payload = Base64.decode(
                parts[1],
                Base64.URL_SAFE or
                    Base64.NO_WRAP or
                    Base64.NO_PADDING
            )

            JSONObject(
                String(payload, Charsets.UTF_8)
            ).optLong("exp", 0L)

        } catch (e: Exception) {
            0L
        }
    }

    fun needsRefresh(
        token: String?,
        marginSeconds: Long = 120L
    ): Boolean {
        val now = System.currentTimeMillis() / 1000L
        return expiresAt(token) <= now + marginSeconds
    }
}
