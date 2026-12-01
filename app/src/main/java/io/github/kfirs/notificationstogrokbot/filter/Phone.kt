package io.github.kfirs.notificationstogrokbot.filter

object Phone {
    fun digits(raw: String): String = raw.filter { it.isDigit() }

    /** National digits with a trunk prefix of 0 removed, for comparison. */
    fun significant(raw: String): String = digits(raw).trimStart('0')

    fun keys(raw: String): Set<String> {
        val significant = significant(raw)
        if (significant.isEmpty()) return emptySet()
        if (significant.length < 7) return setOf(significant)
        return setOf(significant, significant.takeLast(9))
    }

    fun same(a: String, b: String): Boolean {
        val left = significant(a)
        val right = significant(b)
        if (left.isEmpty() || right.isEmpty()) return false
        if (left == right) return true
        val (shorter, longer) = if (left.length <= right.length) left to right else right to left
        if (shorter.length < 8) return false
        return longer.endsWith(shorter)
    }

    fun inBook(raw: String, keys: Set<String>): Boolean = keys(raw).any { it in keys }

    fun isAlphanumericSender(raw: String): Boolean = raw.any { it.isLetter() }

    /** Carrier short codes are numeric and short. Personal numbers are longer. */
    fun isShortCode(raw: String): Boolean {
        if (raw.any { it.isLetter() }) return false
        val compact = raw.filter { !it.isWhitespace() && it != '-' && it != '(' && it != ')' }
        if (compact.isEmpty() || !compact.all { it.isDigit() || it == '+' }) return false
        val count = compact.count { it.isDigit() }
        return count in 3..6
    }
}
