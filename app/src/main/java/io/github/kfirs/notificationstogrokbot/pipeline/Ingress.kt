package io.github.kfirs.notificationstogrokbot.pipeline

import android.content.Context
import io.github.kfirs.notificationstogrokbot.contacts.ContactsRepo
import io.github.kfirs.notificationstogrokbot.data.LogEntry
import io.github.kfirs.notificationstogrokbot.data.Repository
import io.github.kfirs.notificationstogrokbot.filter.ContactBook
import io.github.kfirs.notificationstogrokbot.filter.Deduper
import io.github.kfirs.notificationstogrokbot.filter.FilterEngine
import io.github.kfirs.notificationstogrokbot.filter.HoldReason
import io.github.kfirs.notificationstogrokbot.filter.Incoming
import io.github.kfirs.notificationstogrokbot.filter.Source
import io.github.kfirs.notificationstogrokbot.service.MonitorService
import io.github.kfirs.notificationstogrokbot.webhook.Payloads
import io.github.kfirs.notificationstogrokbot.webhook.WebhookClient
import java.time.Instant
import java.time.ZoneId

class Ingress(
    private val context: Context,
    private val repo: Repository,
    private val contacts: ContactsRepo,
    private val webhook: WebhookClient,
    private val engine: FilterEngine = FilterEngine(),
    private val deduper: Deduper = Deduper(),
) {
    private var bookCache = ContactBook()
    private var bookAt = 0L

    fun onSms(from: String, body: String, atEpochMs: Long) {
        val message = Incoming(
            source = Source.SMS,
            fromRaw = from,
            title = from,
            text = body,
            atEpochMs = atEpochMs,
            senderNumbers = listOf(from),
        )
        handle(message, dedupKey = "sms|$from|$body")
    }

    fun onWhatsApp(
        packageName: String,
        title: String,
        text: String,
        kind: io.github.kfirs.notificationstogrokbot.filter.WaKind,
        senderNames: List<String>,
        postedAt: Long,
    ) {
        val message = Incoming(
            source = Source.WHATSAPP,
            fromRaw = title,
            title = title,
            text = text,
            packageName = packageName,
            waKind = kind,
            senderNames = senderNames,
            atEpochMs = postedAt,
        )
        handle(message, dedupKey = "wa|$packageName|$title|$text")
    }

    private fun handle(message: Incoming, dedupKey: String) {
        val settings = repo.settings.value
        if (!settings.monitorEnabled) return
        val now = System.currentTimeMillis()
        if (deduper.isDuplicate(dedupKey, now)) return
        MonitorService.start(context)

        val book = book()
        val minute = Instant.ofEpochMilli(message.atEpochMs)
            .atZone(ZoneId.systemDefault())
            .let { it.hour * 60 + it.minute }
        val decision = engine.evaluate(message, settings, book, minute)
        val contactName = if (message.source == Source.SMS) contacts.displayNameFor(message.fromRaw, book) else ""
        val categories = decision.categories.map { it.name }
        val preview = message.text.take(PREVIEW)

        if (!decision.forward) {
            repo.appendLog(
                entry(
                    message = message,
                    contactName = contactName,
                    preview = preview,
                    forwarded = false,
                    reason = decision.reason,
                    categories = categories,
                    httpCode = 0,
                ),
            )
            return
        }

        val token = repo.token()
        if (token.isBlank()) {
            repo.appendLog(
                entry(message, contactName, preview, false, HoldReason.NO_TOKEN, categories, 0),
            )
            return
        }
        val url = settings.webhookUrl.trim()
        val json = if (message.source == Source.SMS) {
            Payloads.sms(
                from = message.fromRaw,
                contact = contactName,
                text = message.text,
                at = Payloads.timestamp(message.atEpochMs),
            )
        } else {
            Payloads.whatsapp(title = message.title, text = message.text)
        }
        val result = webhook.post(url, token, json)
        val reason = when {
            result.ok -> null
            result.detail == "https URL required" || result.detail == "invalid url" -> HoldReason.BAD_URL
            else -> HoldReason.HTTP
        }
        repo.appendLog(
            entry(
                message = message,
                contactName = contactName,
                preview = preview,
                forwarded = result.ok,
                reason = reason,
                categories = categories,
                httpCode = result.code,
            ),
        )
    }

    private fun entry(
        message: Incoming,
        contactName: String,
        preview: String,
        forwarded: Boolean,
        reason: HoldReason?,
        categories: List<String>,
        httpCode: Int,
    ): LogEntry {
        val shownFrom = when {
            message.source == Source.SMS && contactName.isNotBlank() -> contactName
            message.fromRaw.isNotBlank() -> message.fromRaw
            else -> message.title
        }
        return LogEntry(
            id = System.nanoTime(),
            atEpochMs = message.atEpochMs,
            source = message.source.name,
            from = shownFrom,
            preview = preview,
            forwarded = forwarded,
            reason = reason?.name,
            categories = categories,
            httpCode = httpCode,
        )
    }

    private fun book(): ContactBook {
        val now = System.currentTimeMillis()
        if (bookCache.canRead && now - bookAt < BOOK_TTL_MS) return bookCache
        bookCache = try {
            contacts.loadBook()
        } catch (_: Exception) {
            ContactBook()
        }
        bookAt = now
        return bookCache
    }

    private companion object {
        const val PREVIEW = 180
        const val BOOK_TTL_MS = 60_000L
    }
}
