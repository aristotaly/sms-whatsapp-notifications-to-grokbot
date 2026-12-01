package io.github.kfirs.notificationstogrokbot

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object Language {
    fun apply(tag: String) {
        val locales = when (tag) {
            "en" -> LocaleListCompat.forLanguageTags("en")
            "he", "iw" -> LocaleListCompat.forLanguageTags("he")
            else -> LocaleListCompat.getEmptyLocaleList()
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
