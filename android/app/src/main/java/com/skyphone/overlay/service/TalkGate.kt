package com.skyphone.overlay.service

/** Main-thread only. Never transfer a held press across reconnects or input devices. */
internal class TalkGate {
    enum class Source { VOLUME, PANEL }
    private var owner: Source? = null
    var spoken = false
        private set
    fun begin(source: Source, ready: Boolean): Boolean {
        if (!ready || owner != null) return false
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
