package io.github.kfirs.notificationstogrokbot

import io.github.kfirs.notificationstogrokbot.webhook.Payloads
import io.github.kfirs.notificationstogrokbot.webhook.WebhookClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class PayloadTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun smsPayloadEscapesQuotesAndNewlines() {
        val text = "he said \"hi\"\nnext line\tעברית"
        val raw = Payloads.sms(from = "050", contact = "דנה", text = text, at = "2026-11-30T00:00:00+02:00")
        assertFalse(raw.contains("\n"))
        val obj = json.parseToJsonElement(raw).jsonObject
        assertEquals(setOf("source", "from", "contact", "text", "at"), obj.keys)
        assertEquals("sms", obj.getValue("source").jsonPrimitive.content)
        assertEquals("050", obj.getValue("from").jsonPrimitive.content)
        assertEquals("דנה", obj.getValue("contact").jsonPrimitive.content)
        assertEquals(text, obj.getValue("text").jsonPrimitive.content)
        assertEquals("2026-11-30T00:00:00+02:00", obj.getValue("at").jsonPrimitive.content)
    }

    @Test
    fun whatsappPayloadUsesTitleForFromAndContact() {
        val raw = Payloads.whatsapp(title = "Family chat", text = "line \"one\"")
        val obj = json.parseToJsonElement(raw).jsonObject
        assertEquals(setOf("source", "from", "contact", "text"), obj.keys)
        assertEquals("whatsapp", obj.getValue("source").jsonPrimitive.content)
        assertEquals("Family chat", obj.getValue("from").jsonPrimitive.content)
        assertEquals("Family chat", obj.getValue("contact").jsonPrimitive.content)
        assertEquals("line \"one\"", obj.getValue("text").jsonPrimitive.content)
    }

    @Test
    fun timestampIsIsoOffset() {
        val stamp = Payloads.timestamp(epochMs = 0, zone = ZoneOffset.UTC)
        assertEquals("1970-01-01T00:00:00Z", stamp)
    }

    @Test
    fun webhookRequiresHttpsAndSendsBearerJson() {
        val rejected = WebhookClient(OkHttpClient()).post("http://example.com/hook", "secret", "{}", requireHttps = true)
        assertFalse(rejected.ok)
        assertEquals("https URL required", rejected.detail)

        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(204))
        server.start()
        try {
            val token = "test-token-value"
            val body = Payloads.sms("050", "", "ping \"ok\"", "2026-11-30T00:00:00Z")
            val result = WebhookClient(OkHttpClient()).post(
                url = server.url("/hook").toString(),
                token = token,
                body = body,
                requireHttps = false,
            )
            assertTrue(result.ok)
            assertEquals(204, result.code)
            val recorded = server.takeRequest()
            assertEquals("Bearer $token", recorded.getHeader("Authorization"))
            assertEquals("application/json; charset=utf-8", recorded.getHeader("Content-Type"))
            assertEquals(body, recorded.body.readUtf8())
            assertEquals("bad ••• here", WebhookClient.sanitize("bad $token here", token))
        } finally {
            server.shutdown()
        }
    }
}
