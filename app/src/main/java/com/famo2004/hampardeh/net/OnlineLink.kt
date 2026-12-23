package com.famo2004.hampardeh.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

/**
 * Online room transport. Connects to two public MQTT brokers at once so users on
 * different networks/countries can still meet in the same room. Duplicate messages
 * are filtered by their `_mid` id.
 */
class OnlineLink(
    roomCode: String,
    private val clientId: String,
    private val scope: CoroutineScope,
    private val emit: (LinkEvent) -> Unit,
    private val makeHello: () -> JSONObject
) : RoomLink {
    private val cipher = RoomCipher(roomCode)
    private val midSeq = AtomicLong(0)
    private val seenMids = LinkedHashMap<String, Long>()

    private class BrokerSlot(val url: String) {
        @Volatile var client: MqttWsClient? = null
        @Volatile var connected: Boolean = false
        var retryJob: Job? = null
    }

    private val brokers = BROKER_URLS.map { BrokerSlot(it) }
    @Volatile private var stopped = false
    @Volatile private var anyConnected = false
    private var heartbeatJob: Job? = null
    private var pingJob: Job? = null

    override fun start() {
        stopped = false
        for (slot in brokers) connectSlot(slot)
    }

    private fun connectSlot(slot: BrokerSlot) {
        if (stopped) return
        val c = MqttWsClient(
            url = slot.url,
            clientId = clientId,
            topic = cipher.topic,
            onConnected = {
                if (!stopped) {
                    slot.connected = true
                    val first = !anyConnected
                    anyConnected = true
                    if (first) {
                        emit(LinkEvent.Phase(LinkPhase.READY))
                        sendRaw(makeHello())
                        startLoops()
                    }
                }
            },
            onMessage = { bytes ->
                val text = String(bytes, Charsets.UTF_8)
                val plain = cipher.decrypt(text)
                if (plain != null) {
                    val json = runCatching { JSONObject(plain) }.getOrNull()
                    if (json != null) deliver(json)
                }
            },
            onClosed = { reason ->
                if (!stopped) {
                    slot.connected = false
                    slot.client = null
                    if (brokers.none { it.connected }) {
                        anyConnected = false
                        stopLoops()
                        emit(LinkEvent.Phase(LinkPhase.CONNECTING, reason))
                    }
                    scheduleRetry(slot)
                }
            }
        )
        slot.client?.close()
        slot.client = c
        c.connect()
    }

    private fun deliver(json: JSONObject) {
        val mid = json.optString("_mid", "")
        synchronized(seenMids) {
            if (mid.isNotEmpty()) {
                if (seenMids.containsKey(mid)) return
                seenMids[mid] = System.currentTimeMillis()
                if (seenMids.size > 800) {
                    val cutoff = System.currentTimeMillis() - 90_000L
                    val it = seenMids.entries.iterator()
                    while (it.hasNext() && seenMids.size > 400) {
                        val e = it.next()
                        if (e.value < cutoff || seenMids.size > 800) it.remove()
                    }
                }
            }
        }
        emit(LinkEvent.Message(json))
    }

    private fun startLoops() {
        stopLoops()
        heartbeatJob = scope.launch {
            while (isActive && !stopped && anyConnected) {
                delay(3500)
                if (!stopped && brokers.any { it.connected }) sendRaw(makeHello())
            }
        }
        pingJob = scope.launch {
            while (isActive && !stopped && anyConnected) {
                delay(45000)
                if (!stopped) {
                    for (slot in brokers) if (slot.connected) runCatching { slot.client?.ping() }
                }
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
        if (stopped || brokers.none { it.connected }) return
        ensureMid(json)
        val payload = cipher.encrypt(json.toString()).toByteArray(Charsets.UTF_8)
        for (slot in brokers) {
            if (slot.connected) runCatching { slot.client?.publishTo("${cipher.topic}/m", payload, retain = true) }
        }
    }

    private fun ensureMid(json: JSONObject) {
        if (!json.has("_mid")) {
            json.put("_mid", "$clientId-${midSeq.incrementAndGet()}")
        }
    }

    private fun sendRaw(json: JSONObject, retain: Boolean = false) {
        if (stopped || brokers.none { it.connected }) return
        ensureMid(json)
        val payload = cipher.encrypt(json.toString()).toByteArray(Charsets.UTF_8)
        for (slot in brokers) {
            if (slot.connected) runCatching { slot.client?.publish(payload, retain) }
        }
    }

    private fun scheduleRetry(slot: BrokerSlot) {
        slot.retryJob?.cancel()
        slot.retryJob = scope.launch {
            delay(3000)
            if (!stopped && !slot.connected) connectSlot(slot)
        }
    }

    override fun stop() {
        stopped = true
        anyConnected = false
        stopLoops()
        for (slot in brokers) {
            slot.retryJob?.cancel()
            slot.retryJob = null
            slot.connected = false
            slot.client?.close()
            slot.client = null
        }
    }

    companion object {
        val BROKER_URLS = listOf(
            "wss://broker.emqx.io:8084/mqtt",
            "wss://broker.hivemq.com:8884/mqtt"
        )
        const val BROKER_URL = "wss://broker.emqx.io:8084/mqtt"
    }
}
