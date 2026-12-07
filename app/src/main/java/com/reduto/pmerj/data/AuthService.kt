package com.reduto.pmerj.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class Policial(
    val id: String,
    val nome: String,
    val rg: String,
    val matricula: String,
    val patente: String,
    val divisao: String,
    val permissao: String,
    val situacao: String
)

data class AuthResult(
    val success: Boolean,
    val message: String,
    val policial: Policial? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null
)

object AuthService {

    suspend fun login(
        email: String,
        password: String
    ): AuthResult = withContext(Dispatchers.IO) {

        try {
            val payload = JSONObject()
                .put("email", email.trim())
                .put("password", password)

            val auth = request(
                path = "/auth/v1/token?grant_type=password",
                method = "POST",
                body = payload.toString()
            )

            if (auth.first !in 200..299) {
                return@withContext AuthResult(
                    false,
                    "Não foi possível autenticar. Verifique suas credenciais."
                )
            }

            val session = JSONObject(auth.second)
            val token = session.getString("access_token")
            val refresh = session.getString("refresh_token")
            val userId = session.getJSONObject("user")
                .getString("id")

            val profile = request(
                path = "/rest/v1/efetivo?id=eq.$userId&select=*",
                method = "GET",
                token = token
            )

            if (profile.first !in 200..299) {
                return@withContext AuthResult(
                    false,
                    "Não foi possível consultar sua identidade funcional."
                )
            }

            val records = JSONArray(profile.second)

            if (records.length() == 0) {
                return@withContext AuthResult(
                    false,
                    "Acesso não autorizado pelo Comando-Geral."
                )
            }

            val data = records.getJSONObject(0)

            if (data.getString("situacao") != "ativo") {
                return@withContext AuthResult(
                    false,
                    "Seu acesso institucional está suspenso."
                )
            }

            val policial = Policial(
                id = data.getString("id"),
                nome = data.getString("nome"),
                rg = data.getString("rg"),
                matricula = data.getString("matricula"),
                patente = data.getString("patente"),
                divisao = data.getString("divisao"),
                permissao = data.getString("permissao"),
                situacao = data.getString("situacao")
            )

            AuthResult(
                success = true,
                message = "Acesso autorizado.",
                policial = policial,
                accessToken = token,
                refreshToken = refresh
            )

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AuthResult(
                false,
                "Falha de comunicação com o sistema."
            )
        }
    }


    suspend fun restoreSession(
        refreshToken: String
    ): AuthResult = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject()
                .put("refresh_token", refreshToken)

            val auth = request(
                path = "/auth/v1/token?grant_type=refresh_token",
                method = "POST",
                body = payload.toString()
            )

            if (auth.first !in 200..299) {
                return@withContext AuthResult(
                    false,
                    "Não foi possível renovar a sessão."
                )
            }

            val session = JSONObject(auth.second)
            val token = session.getString("access_token")
            val refresh = session.getString("refresh_token")
            val userId = session.getJSONObject("user")
                .getString("id")

            val profile = request(
                path = "/rest/v1/efetivo?id=eq.$userId&select=*",
                method = "GET",
                token = token
            )

            if (profile.first !in 200..299) {
                return@withContext AuthResult(
                    false,
                    "Falha ao consultar identidade funcional.",
                    accessToken = token,
                    refreshToken = refresh
                )
            }

            val records = JSONArray(profile.second)

            if (records.length() == 0) {
                return@withContext AuthResult(
                    false,
                    "Acesso institucional não autorizado.",
                    accessToken = token,
                    refreshToken = refresh
                )
            }

            val data = records.getJSONObject(0)

            if (data.getString("situacao") != "ativo") {
                return@withContext AuthResult(
                    false,
                    "Seu acesso institucional está suspenso.",
                    accessToken = token,
                    refreshToken = refresh
                )
            }

            val policial = Policial(
                id = data.getString("id"),
                nome = data.getString("nome"),
                rg = data.getString("rg"),
                matricula = data.getString("matricula"),
                patente = data.getString("patente"),
                divisao = data.getString("divisao"),
                permissao = data.getString("permissao"),
                situacao = data.getString("situacao")
            )

            AuthResult(
                success = true,
                message = "Sessão restaurada.",
                policial = policial,
                accessToken = token,
                refreshToken = refresh
            )

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AuthResult(
                false,
                "Falha ao restaurar a sessão."
            )
        }
    }

    suspend fun logout(
        accessToken: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val response = request(
                path = "/auth/v1/logout?scope=local",
                method = "POST",
                token = accessToken
            )
            response.first in 200..299
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    private fun request(
        path: String,
        method: String,
        body: String? = null,
        token: String? = null
    ): Pair<Int, String> {

        val connection = URL(
            SupabaseConfig.URL + path
        ).openConnection() as HttpsURLConnection

        try {
            connection.requestMethod = method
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

            if (token != null) {
                connection.setRequestProperty(
                    "Authorization",
                    "Bearer $token"
                )
            }

            if (body != null) {
                connection.doOutput = true
                connection.outputStream.use {
                    it.write(body.toByteArray(Charsets.UTF_8))
                }
            }

            val status = connection.responseCode

            val stream = if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val response = stream
                ?.bufferedReader()
                ?.use { it.readText() }
                ?: ""

            return Pair(status, response)

        } finally {
            connection.disconnect()
        }
    }
}
