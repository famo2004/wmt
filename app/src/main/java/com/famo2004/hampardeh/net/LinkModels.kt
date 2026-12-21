package com.famo2004.hampardeh.net

import org.json.JSONObject

enum class LinkPhase { CONNECTING, READY, PEER_ONLINE, PEER_OFFLINE, ERROR }

sealed interface LinkEvent {
    data class Phase(val phase: LinkPhase, val detail: String? = null) : LinkEvent
    data class Message(val json: JSONObject) : LinkEvent
    data class HostReady(val ips: List<String>, val syncPort: Int, val httpPort: Int) : LinkEvent
    data class GuestAddress(val hostIp: String, val httpPort: Int) : LinkEvent
}

interface RoomLink {
    fun start()
    fun send(json: JSONObject)
    /** Publish a retained tombstone (online links only); LAN uses normal send. */
    fun sendRetained(json: JSONObject) { send(json) }
    /** Publish retained music room state on dedicated /m subtopic (online links only). */
    fun sendRetainedMusic(json: JSONObject) {}
    fun stop()
}

data class LocalVideo(val uri: String, val name: String, val size: Long, val mime: String)
