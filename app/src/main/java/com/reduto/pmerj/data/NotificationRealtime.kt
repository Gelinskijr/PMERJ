package com.reduto.pmerj.data

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONObject
import org.json.JSONArray
import kotlinx.coroutines.*
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

class NotificationRealtime(
    private val scope: CoroutineScope,
    private val tokenProvider: () -> String?,
    private val destinatarioId: String,
    private val onState: (NotificationConnectionState) -> Unit,
    private val onNotification: () -> Unit
) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .build()

    private var socket: WebSocket? = null
    private var heartbeat: Job? = null
    private var reconnect: Job? = null
    private var timeout: Job? = null

    private val reference = AtomicLong(0)

    private var running = false
    private var attempts = 0
    private var joinRef = ""
    private var heartbeatRef: String? = null

    private val topic =
        "realtime:notificacoes_${UUID.fromString(destinatarioId)}"

    fun connect() {
        if (running) return
        running = true
        attempts = 0
        openConnection()
    }

    private fun nextRef(): String {
        return reference.incrementAndGet().toString()
    }

    private fun send(
        ws: WebSocket,
        topic: String,
        event: String,
        payload: JSONObject,
        ref: String
    ): Boolean {

        val json = JSONObject()
            .put("topic", topic)
            .put("event", event)
            .put("payload", payload)
            .put("ref", ref)

        return ws.send(json.toString())
    }

    private fun openConnection() {

        if (!running) return

        val token = tokenProvider()

        if (token.isNullOrBlank()) {
            running = false
            onState(NotificationConnectionState.ERRO)
            return
        }

        onState(NotificationConnectionState.CONECTANDO)

        val url = SupabaseConfig.URL
            .toHttpUrl()
            .newBuilder()
            .encodedPath("/realtime/v1/websocket")
            .addQueryParameter("apikey", SupabaseConfig.KEY)
            .addQueryParameter("vsn", "1.0.0")
            .build()

        val request = Request.Builder()
            .url(url)
            .build()

        socket = client.newWebSocket(
            request,
            object : WebSocketListener() {

                override fun onOpen(
                    webSocket: WebSocket,
                    response: Response
                ) {
                    scope.launch {

                        if (!running || socket !== webSocket) {
                            webSocket.cancel()
                            return@launch
                        }

                        val changes = JSONObject()
                            .put("event", "*")
                            .put("schema", "public")
                            .put("table", "notificacoes")
                            .put("filter", "destinatario_id=eq.$destinatarioId")

                        val config = JSONObject()
                            .put(
                                "postgres_changes",
                                JSONArray().put(changes)
                            )
                            .put(
                                "broadcast",
                                JSONObject().put("self", false)
                            )
                            .put(
                                "presence",
                                JSONObject().put("key", "")
                            )

                        val payload = JSONObject()
                            .put("config", config)
                            .put("access_token", token)

                        joinRef = nextRef()

                        if (!send(
                            webSocket,
                            topic,
                            "phx_join",
                            payload,
                            joinRef
                        )) {
                            retry(webSocket)
                            return@launch
                        }

                        timeout?.cancel()

                        timeout = scope.launch {
                            delay(15000)
                            retry(webSocket)
                        }

                        startHeartbeat(webSocket)
                    }
                }

                override fun onMessage(
                    webSocket: WebSocket,
                    text: String
                ) {
                    scope.launch {

                        if (!running || socket !== webSocket) {
                            return@launch
                        }

                        val json = runCatching {
                            JSONObject(text)
                        }.getOrNull() ?: return@launch

                        val event = json.optString("event")
                        val ref = json.optString("ref")

                        when (event) {

                            "phx_reply" -> {

                                val payload =
                                    json.optJSONObject("payload")

                                val status =
                                    payload?.optString("status")

                                if (ref == heartbeatRef) {

                                    heartbeatRef = null

                                    if (status != "ok") {
                                        retry(webSocket)
                                    }

                                } else if (ref == joinRef) {

                                    timeout?.cancel()

                                    if (status == "ok") {

                                        attempts = 0

                                        onState(
                                            NotificationConnectionState.CONECTADO
                                        )

                                        onNotification()

                                    } else {

                                        retry(webSocket)
                                    }
                                }
                            }

                            "postgres_changes" -> {

                                if (json.optString("topic") == topic) {
                                    onNotification()
                                }
                            }

                            "phx_error", "phx_close" -> {
                                retry(webSocket)
                            }

                            "system" -> {

                                val payload =
                                    json.optJSONObject("payload")

                                if (payload?.optString("status") == "error") {
                                    retry(webSocket)
                                }
                            }
                        }
                    }
                }

                override fun onFailure(
                    webSocket: WebSocket,
                    t: Throwable,
                    response: Response?
                ) {
                    scope.launch {
                        retry(webSocket)
                    }
                }

                override fun onClosed(
                    webSocket: WebSocket,
                    code: Int,
                    reason: String
                ) {
                    scope.launch {
                        retry(webSocket)
                    }
                }
            }
        )
    }

    private fun startHeartbeat(ws: WebSocket) {

        heartbeat?.cancel()
        heartbeatRef = null

        heartbeat = scope.launch {

            while (isActive && running && socket === ws) {

                delay(25000)

                if (heartbeatRef != null) {
                    retry(ws)
                    break
                }

                val ref = nextRef()
                heartbeatRef = ref

                val sent = send(
                    ws,
                    "phoenix",
                    "heartbeat",
                    JSONObject(),
                    ref
                )

                if (!sent) {
                    retry(ws)
                    break
                }
            }
        }
    }

    private fun retry(ws: WebSocket) {

        if (!running || socket !== ws) return

        socket = null

        heartbeat?.cancel()
        timeout?.cancel()
        reconnect?.cancel()

        heartbeatRef = null

        ws.cancel()

        attempts++

        onState(NotificationConnectionState.RECONECTANDO)

        val waitTime = (
            1000L * (1L shl attempts.coerceAtMost(5))
        ).coerceAtMost(30000L)

        reconnect = scope.launch {

            delay(waitTime)

            if (running) {
                openConnection()
            }
        }
    }

    fun disconnect() {

        running = false

        heartbeat?.cancel()
        reconnect?.cancel()
        timeout?.cancel()

        heartbeatRef = null

        val current = socket
        socket = null

        current?.cancel()

        onState(NotificationConnectionState.DESCONECTADO)
    }
}
