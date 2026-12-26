package com.skyphone.overlay.service

/** Main-thread only. Never transfer a held press across reconnects or input devices. */
internal class TalkGate {
    enum class Source { VOLUME, PANEL }
    private var owner: Source? = null
    private val disconnected = mutableSetOf<String>()
    val interrupted get() = disconnected.isNotEmpty()
    var spoken = false
        private set

    // ICE and PeerConnection recover independently. Neither can resume a held press.
    fun transport(channel: String, connected: Boolean) {
        if (connected) disconnected.remove(channel) else disconnected.add(channel)
    }

    fun begin(source: Source, ready: Boolean): Boolean {
        if (!ready || interrupted || owner != null) return false
        owner = source
        spoken = true
        return true
    }
    fun end(source: Source? = null): Boolean {
        if (owner == null || (source != null && owner != source)) return false
        owner = null
        return true
    }
    fun shouldClose(stop: Boolean, hangup: Boolean) = hangup || (stop && spoken && owner == null)
}

/** Only consume a down/up pair if its first down actually opened the mic. */
internal class VolumePress {
    private var downTime: Long? = null

    fun down(time: Long, repeat: Boolean, begin: () -> Boolean, release: () -> Unit): Boolean {
        if (downTime == time) return true
        if (repeat) return false
        if (downTime != null) {
            downTime = null
            release()
        }
        if (!begin()) return false
        downTime = time
        return true
    }

    fun up(time: Long): Boolean {
        if (downTime != time) return false
        downTime = null
        return true
    }
}
