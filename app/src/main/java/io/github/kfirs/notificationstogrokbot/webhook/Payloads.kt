package io.github.kfirs.notificationstogrokbot.webhook

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Serializable
data class SmsPayload(
    val source: String,
    val from: String,
    val contact: String,
    val text: String,
    val at: String,
)

@Serializable
data class WhatsAppPayload(
    val source: String,
    val from: String,
    val contact: String,
    val text: String,
)

object Payloads {
    private val json = Json { encodeDefaults = true }

    fun sms(from: String, contact: String, text: String, at: String): String =
        json.encodeToString(SmsPayload(source = "sms", from = from, contact = contact, text = text, at = at))

    fun whatsapp(title: String, text: String): String =
        json.encodeToString(
            WhatsAppPayload(source = "whatsapp", from = title, contact = title, text = text),
        )

    fun timestamp(epochMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        OffsetDateTime.ofInstant(Instant.ofEpochMilli(epochMs), zone)
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
}
