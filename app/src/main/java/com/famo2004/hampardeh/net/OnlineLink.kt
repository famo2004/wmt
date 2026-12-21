package com.famo2004.hampardeh.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

class OnlineLink(
    roomCode: String,
    private val clientId: String,
    private val scope: CoroutineScope,
    private val emit: (LinkEvent) -> Unit,
    private val makeHello: () -> JSONObject
) : RoomLink {
    private val cipher = RoomCipher(roomCode)
    @Volatile private var client: MqttWsClient? = null
    @Volatile private var connected = AtomicBoolean(false)
    @Volatile private var stopped = false
    private var retryJob: Job? = null
    private var heartbeatJob: Job? = null
    private var pingJob: Job? = null

    override fun start() {
        stopped = false
        connectNow()
    }

    private fun connectNow() {
        if (stopped) return
        emit(LinkEvent.Phase(LinkPhase.CONNECTING))
        connected.set(false)
        val c = MqttWsClient(
            url = BROKER_URL,
            clientId = clientId,
            topic = cipher.topic,
            onConnected = {
                if (!stopped) {
                    connected.set(true)
                    emit(LinkEvent.Phase(LinkPhase.READY))
                    sendRaw(makeHello())
                    startLoops()
                }
            },
            onMessage = { bytes ->
                val text = String(bytes, Charsets.UTF_8)
                val plain = cipher.decrypt(text)
                if (plain != null) {
                    val json = runCatching { JSONObject(plain) }.getOrNull()
                    if (json != null) emit(LinkEvent.Message(json))
                }
            },
            onClosed = { reason ->
                if (!stopped) {
                    connected.set(false)
                    stopLoops()
                    emit(LinkEvent.Phase(LinkPhase.CONNECTING, reason))
                    scheduleRetry()
                }
            }
        )
        client?.close()
        client = c
        c.connect()
    }

    private fun startLoops() {
        stopLoops()
        heartbeatJob = scope.launch {
            while (isActive && connected.get()) {
                delay(3500)
                if (connected.get()) sendRaw(makeHello())
            }
        }
        pingJob = scope.launch {
            while (isActive && connected.get()) {
                delay(45000)
                if (connected.get()) runCatching { client?.ping() }
            }
        }
    }

    private fun stopLoops() {
        heartbeatJob?.cancel()
        pingJob?.cancel()
        heartbeatJob = null
        pingJob = null
    }

    override fun send(json: JSONObject) {
        sendRaw(json)
    }

    override fun sendRetained(json: JSONObject) {
        sendRaw(json, retain = true)
    }

    override fun sendRetainedMusic(json: JSONObject) {
        if (!connected.get() || stopped) return
        val c = client ?: return
        c.publishTo("${cipher.topic}/m", cipher.encrypt(json.toString()).toByteArray(Charsets.UTF_8), retain = true)
    }

    private fun sendRaw(json: JSONObject, retain: Boolean = false) {
        if (!connected.get() || stopped) return
        val c = client ?: return
        c.publish(cipher.encrypt(json.toString()).toByteArray(Charsets.UTF_8), retain)
    }

    private fun scheduleRetry() {
        retryJob?.cancel()
        retryJob = scope.launch {
            delay(3000)
            if (!stopped && !connected.get()) {
                connectNow()
            }
        }
    }

    override fun stop() {
        stopped = true
        connected.set(false)
        retryJob?.cancel()
        stopLoops()
        client?.close()
        client = null
    }

    companion object {
        const val BROKER_URL = "wss://broker.emqx.io:8084/mqtt"
    }
}
