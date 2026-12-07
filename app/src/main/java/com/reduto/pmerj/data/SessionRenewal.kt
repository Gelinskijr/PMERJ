package com.reduto.pmerj.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object SessionRenewal {

    private val policeMutex = Mutex()
    private val civilMutex = Mutex()

    suspend fun renewPolice(
        context: Context
    ): AuthResult? = withContext(Dispatchers.IO) {
        policeMutex.withLock {
            val access = SessionManager.getAccessToken(context)

            if (!SessionExpiration.needsRefresh(access)) {
                return@withLock null
            }

            val refresh = SessionManager.getRefreshToken(context)
                ?: return@withLock null

            val result = AuthService.restoreSession(refresh)

            if (SessionManager.getRefreshToken(context) != refresh) {
                return@withLock null
            }

            val newAccess = result.accessToken
            val newRefresh = result.refreshToken

            if (newAccess != null && newRefresh != null) {
                SessionManager.save(
                    context,
                    newAccess,
                    newRefresh
                )
            }

            result
        }
    }

    suspend fun renewCivil(
        context: Context
    ): CivilAuthResult? = withContext(Dispatchers.IO) {
        civilMutex.withLock {
            val access = SessionManager.getCivilAccessToken(context)

            if (!SessionExpiration.needsRefresh(access)) {
                return@withLock null
            }

            val refresh = SessionManager.getCivilRefreshToken(context)
                ?: return@withLock null

            val result = CivilAuthService.restoreSession(refresh)

            if (SessionManager.getCivilRefreshToken(context) != refresh) {
                return@withLock null
            }

            val newAccess = result.accessToken
            val newRefresh = result.refreshToken

            if (result.success &&
                newAccess != null &&
                newRefresh != null
            ) {
                SessionManager.saveCivil(
                    context,
                    newAccess,
                    newRefresh
                )
            }

            result
        }
    }
}
