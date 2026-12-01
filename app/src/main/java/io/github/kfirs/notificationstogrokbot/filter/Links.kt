package io.github.kfirs.notificationstogrokbot.filter

object Links {
    private val tlds = setOf(
        "com", "net", "org", "io", "co", "il", "info", "biz", "me", "app", "dev", "ai",
        "ly", "gg", "tv", "us", "uk", "de", "fr", "ru", "xyz", "online", "shop", "store",
        "link", "page", "site", "cloud", "email", "news", "world", "today", "live", "pro",
        "in", "eu", "ca", "au", "nl", "se", "no", "es", "it", "br", "jp", "kr", "cn",
        "ch", "be", "pl", "cz", "at", "dk", "fi", "ie", "nz", "za", "mx", "ar", "cl",
        "pt", "gr", "tr", "ua", "ro", "hu", "sk", "bg", "hr", "si", "lt", "lv", "ee",
        "is", "gov", "edu", "mil", "int", "mobi", "name", "cc", "ws", "to", "fm", "am",
        "im", "vc", "pw",
    )

    private val explicit = Regex("""(?i)(?<![\w@])(?:https?://|www\.)[^\s<>()]+""")
    private val bare = Regex(
        """(?i)(?<![\w@./])([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+)""",
    )

    fun containsLink(text: String): Boolean {
        if (text.isEmpty()) return false
        if (explicit.containsMatchIn(text)) return true
        return bare.findAll(text).any { match ->
            val host = match.groupValues[1].trim('.')
            val tld = host.substringAfterLast('.').lowercase()
            tld.length >= 2 && tld in tlds
        }
    }
}
