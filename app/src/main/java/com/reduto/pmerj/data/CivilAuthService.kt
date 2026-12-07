package com.reduto.pmerj.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class CivilAuthResult(
    val success: Boolean,
    val message: String,
    val id: String? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null
)

object CivilAuthService {

    suspend fun login(): CivilAuthResult =
        withContext(Dispatchers.IO) {

            try {
                val connection = URL(
                    SupabaseConfig.URL + "/auth/v1/signup"
                ).openConnection() as HttpsURLConnection

                try {
                    connection.requestMethod = "POST"
                    connection.instanceFollowRedirects = false
            connection.connectTimeout = 15000
                    connection.readTimeout = 15000

                    connection.setRequestProperty(
                        "apikey",
                        SupabaseConfig.KEY
                    )

                    connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                    )

                    connection.doOutput = true

                    connection.outputStream.use {
                        it.write("{}".toByteArray(Charsets.UTF_8))
                    }

                    if (connection.responseCode !in 200..299) {
                        return@withContext CivilAuthResult(
                            false,
                            "Não foi possível acessar o portal."
                        )
                    }

                    val response = connection.inputStream
                        .bufferedReader()
                        .use { it.readText() }

                    val session = JSONObject(response)
                    val user = session.getJSONObject("user")

                    CivilAuthResult(
                        success = true,
                        message = "Bem-vindo ao Portal do Cidadão.",
                        id = user.getString("id"),
                        accessToken = session.getString("access_token"),
                        refreshToken = session.getString("refresh_token")
                    )

                } finally {
                    connection.disconnect()
                }

            } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
                CivilAuthResult(
                    false,
                    "Falha de comunicação com o sistema."
                )
            }
        }

    suspend fun restoreSession(
        refreshToken: String
    ): CivilAuthResult = withContext(Dispatchers.IO) {
        try {
            val connection = URL(
                SupabaseConfig.URL +
                "/auth/v1/token?grant_type=refresh_token"
            ).openConnection() as HttpsURLConnection

            try {
                connection.requestMethod = "POST"
                connection.instanceFollowRedirects = false
            connection.connectTimeout = 15000
                connection.readTimeout = 15000

                connection.setRequestProperty(
                    "apikey",
                    SupabaseConfig.KEY
                )

                connection.setRequestProperty(
                    "Content-Type",
                    "application/json"
                )

                connection.doOutput = true

                val payload = JSONObject()
                    .put("refresh_token", refreshToken)

                connection.outputStream.use {
                    it.write(
                        payload.toString()
                            .toByteArray(Charsets.UTF_8)
                    )
                }

                if (connection.responseCode !in 200..299) {
                    return@withContext CivilAuthResult(
                        false,
                        "Não foi possível recuperar sua sessão civil."
                    )
                }

                val response = connection.inputStream
                    .bufferedReader()
                    .use { it.readText() }

                val session = JSONObject(response)
                val user = session.getJSONObject("user")

                if (!user.optBoolean("is_anonymous", false)) {
                    return@withContext CivilAuthResult(
                        false,
                        "Sessão civil inválida."
                    )
                }

                CivilAuthResult(
                    success = true,
                    message = "Sessão civil restaurada.",
                    id = user.getString("id"),
                    accessToken = session.getString("access_token"),
                    refreshToken = session.getString("refresh_token")
                )

            } finally {
                connection.disconnect()
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CivilAuthResult(
                false,
                "Falha de comunicação com o sistema."
            )
        }
    }

}
