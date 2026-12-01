package io.github.kfirs.notificationstogrokbot.webhook

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class WebhookResult(
    val ok: Boolean,
    val code: Int,
    val detail: String,
)

class WebhookClient(
    private val client: OkHttpClient = defaultClient(),
) {
    fun post(url: String, token: String, body: String, requireHttps: Boolean = true): WebhookResult {
        val request = try {
            buildRequest(url, token, body, requireHttps)
        } catch (error: IllegalArgumentException) {
            return WebhookResult(ok = false, code = 0, detail = error.message ?: "invalid url")
        }
        return try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    WebhookResult(ok = true, code = response.code, detail = "")
                } else {
                    WebhookResult(ok = false, code = response.code, detail = "HTTP ${response.code}")
                }
            }
        } catch (error: Exception) {
            WebhookResult(ok = false, code = 0, detail = sanitize(error.message ?: "network error", token))
        }
    }

    companion object {
        private val jsonType = "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

        fun buildRequest(url: String, token: String, body: String, requireHttps: Boolean = true): Request {
            val parsed = url.trim().toHttpUrlOrNull()
                ?: throw IllegalArgumentException("invalid url")
            if (requireHttps && parsed.scheme != "https") {
                throw IllegalArgumentException("https URL required")
            }
            return Request.Builder()
                .url(parsed)
                .header("Authorization", "Bearer $token")
                .post(body.toRequestBody(jsonType))
                .build()
        }

        fun sanitize(message: String, token: String): String {
            var cleaned = message
            if (token.isNotEmpty()) cleaned = cleaned.replace(token, "•••")
            cleaned = cleaned.replace(Regex("Bearer\\s+\\S+"), "Bearer •••")
            return cleaned.take(300)
        }
    }
}
