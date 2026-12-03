package io.github.kfirs.notificationstogrokbot.notify

/**
 * Recently forwarded SMS bodies (HTTP 2xx only). The default SMS app's notification is removed
 * only when every line in it matches one of these, so unforwarded messages are never removed.
 */
object ForwardedSms {
    private const val TTL_MS = 30 * 60_000L
    private const val MAX = 100
    private val bodies = ArrayList<Pair<Long, String>>()

    @Synchronized
    fun add(body: String) {
        val now = System.currentTimeMillis()
        bodies.removeAll { now - it.first > TTL_MS }
        bodies += now to normalize(body)
        while (bodies.size > MAX) bodies.removeAt(0)
    }

    @Synchronized
    fun covers(line: String): Boolean {
        val now = System.currentTimeMillis()
        val wanted = normalize(line)
        if (wanted.isEmpty()) return false
        val truncated = line.trimEnd().endsWith("…") || line.trimEnd().endsWith("...")
        val prefix = wanted.trimEnd('…', '.', ' ')
        return bodies.any { (at, body) ->
            now - at <= TTL_MS && (body == wanted || (truncated && prefix.length >= 8 && body.startsWith(prefix)))
        }
    }

    fun normalize(text: String): String = text.trim().replace(Regex("\\s+"), " ")
}
