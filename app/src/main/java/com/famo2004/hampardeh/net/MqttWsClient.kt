package com.famo2004.hampardeh.net

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Minimal MQTT 3.1.1 client over WebSocket (QoS 0 only), enough for small encrypted JSON messages.
 */
class MqttWsClient(
    private val url: String,
    private val clientId: String,
    private val topic: String,
    private val onConnected: () -> Unit,
    private val onMessage: (ByteArray) -> Unit,
    private val onClosed: (String?) -> Unit
) {
    private val http = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    @Volatile private var ws: WebSocket? = null
    @Volatile private var stopped = false
    @Volatile private var subscribed = false
    private val closedNotified = AtomicBoolean(false)

    fun connect() {
        val request = Request.Builder()
            .url(url)
            .header("Sec-WebSocket-Protocol", "mqtt")
            .build()
        ws = http.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(connectPacket().toByteString())
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                handlePacket(bytes.toByteArray(), webSocket)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                notifyClosed(reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                notifyClosed(reason)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                notifyClosed(t.message ?: "network error")
            }
        })
    }

    private fun notifyClosed(reason: String) {
        if (stopped) return
        if (closedNotified.compareAndSet(false, true)) {
            onClosed(reason.ifBlank { "closed" })
        }
    }

    fun publish(payload: ByteArray, retain: Boolean = false): Boolean = publishTo(topic, payload, retain)

    fun publishTo(targetTopic: String, payload: ByteArray, retain: Boolean = false): Boolean {
        val socket = ws ?: return false
        if (!subscribed || stopped) return false
        return socket.send(publishPacket(targetTopic, payload, retain).toByteString())
    }

    fun ping() {
        val socket = ws ?: return
        if (subscribed && !stopped) {
            socket.send(byteArrayOf(0xC0.toByte(), 0).toByteString())
        }
    }

    fun close() {
        stopped = true
        runCatching { ws?.close(1000, "bye") }
        ws = null
        runCatching { http.dispatcher.executorService.shutdown() }
        runCatching { http.connectionPool.evictAll() }
    }

    private fun handlePacket(data: ByteArray, socket: WebSocket) {
        var off = 0
        while (off < data.size) {
            val header = data[off].toInt() and 0xFF
            val type = (header and 0xF0) shr 4
            val rem = decodeRemainingLength(data, off + 1) ?: return
            val bodyStart = rem.second
            val bodyEnd = bodyStart + rem.first
            if (bodyEnd > data.size) return
            when (type) {
                2 -> { // CONNACK
                    val returnCode = if (rem.first >= 2) data[bodyStart + 1].toInt() else 1
                    if (returnCode == 0) {
                        socket.send(subscribePacket().toByteString())
                    } else {
                        notifyClosed("broker refused connection ($returnCode)")
                        return
                    }
                }
                9 -> { // SUBACK
                    if (!stopped && !subscribed) {
                        subscribed = true
                        onConnected()
                    }
                }
                3 -> { // PUBLISH
                    val qos = (header shr 1) and 0x03
                    if (rem.first >= 2) {
                        val topicLen = ((data[bodyStart].toInt() and 0xFF) shl 8) or (data[bodyStart + 1].toInt() and 0xFF)
                        var p = bodyStart + 2 + topicLen
                        if (qos > 0) p += 2
                        if (p <= bodyEnd) onMessage(data.copyOfRange(p, bodyEnd))
                    }
                }
            }
            off = bodyEnd
        }
    }

    private fun decodeRemainingLength(data: ByteArray, start: Int): Pair<Int, Int>? {
        var i = start
        var value = 0
        var mult = 1
        while (i < data.size) {
            val b = data[i].toInt() and 0xFF
            i++
            value += (b and 0x7F) * mult
            if (b and 0x80 == 0) return value to i
            mult *= 128
            if (mult > 128 * 128 * 128 * 128) return null
        }
        return null
    }

    private fun remainingLength(n: Int): ByteArray {
        val out = ByteArrayOutputStream()
        var x = n
        do {
            var b = x % 128
            x /= 128
            if (x > 0) b = b or 0x80
            out.write(b)
        } while (x > 0)
        return out.toByteArray()
    }

    private fun mqttString(s: String): ByteArray {
        val b = s.toByteArray(Charsets.UTF_8)
        return byteArrayOf((b.size shr 8).toByte(), (b.size and 0xFF).toByte()) + b
    }

    private fun packet(firstByte: Int, body: ByteArray): ByteArray =
        byteArrayOf(firstByte.toByte()) + remainingLength(body.size) + body

    private fun connectPacket(): ByteArray {
        val body = mqttString("MQTT") + byteArrayOf(4, 2, 0, 120) + mqttString(clientId)
        return packet(0x10, body)
    }

    private fun subscribePacket(): ByteArray {
        val body = byteArrayOf(0, 1) +
            mqttString(topic) + byteArrayOf(0) +
            mqttString("$topic/m") + byteArrayOf(0)
        return packet(0x82, body)
    }

    private fun publishPacket(targetTopic: String, payload: ByteArray, retain: Boolean = false): ByteArray {
        val body = mqttString(targetTopic) + payload
        return packet(if (retain) 0x31 else 0x30, body)
    }
}
