package io.github.kfirs.notificationstogrokbot.notify

import android.app.Notification
import android.app.Person
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.kfirs.notificationstogrokbot.MonitorApp
import io.github.kfirs.notificationstogrokbot.filter.WHATSAPP_BUSINESS_PACKAGE
import io.github.kfirs.notificationstogrokbot.filter.WHATSAPP_PACKAGE
import io.github.kfirs.notificationstogrokbot.filter.WaKind
import kotlinx.coroutines.launch

/**
 * Reads WhatsApp notification text only. No unofficial API, no database access,
 * and no accessibility service.
 */
class WaListenerService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notice = sbn?.let { extract(it) } ?: return
        val app = applicationContext as? MonitorApp ?: return
        app.scope.launch {
            app.graph.ingress.onWhatsApp(
                packageName = notice.packageName,
                title = notice.title,
                text = notice.text,
                kind = notice.kind,
                senderNames = notice.senderNames,
                postedAt = notice.postedAt,
            )
        }
    }

    data class Notice(
        val packageName: String,
        val title: String,
        val text: String,
        val kind: WaKind,
        val senderNames: List<String>,
        val postedAt: Long,
    )

    companion object {
        private val packages = setOf(WHATSAPP_PACKAGE, WHATSAPP_BUSINESS_PACKAGE)

        fun extract(sbn: StatusBarNotification): Notice? {
            val packageName = sbn.packageName ?: return null
            if (packageName !in packages) return null
            val notification = sbn.notification ?: return null
            if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
            if (notification.category == Notification.CATEGORY_CALL) return null
            val extras = notification.extras ?: return null
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            if (title.isEmpty()) return null

            val latest = latestMessage(extras)
            val text = latest?.text
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                    .ifEmpty { extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty() }
            if (text.isEmpty()) return null
            if (isAppLevelNoise(title, hasMessage = latest != null)) return null
            return Notice(
                packageName = packageName,
                title = title,
                text = text,
                kind = chatKind(extras),
                senderNames = listOfNotNull(latest?.sender),
                postedAt = sbn.postTime.takeIf { it > 0 } ?: System.currentTimeMillis(),
            )
        }

        private fun isAppLevelNoise(title: String, hasMessage: Boolean): Boolean {
            val generic = title.equals("WhatsApp", ignoreCase = true) ||
                title.equals("WhatsApp Business", ignoreCase = true)
            return generic && !hasMessage
        }

        /**
         * Only the platform group flag is trusted. If it is absent, the chat type stays unknown
         * and the chat-type filter does not drop the message.
         */
        private fun chatKind(extras: Bundle): WaKind {
            if (!extras.containsKey(Notification.EXTRA_IS_GROUP_CONVERSATION)) return WaKind.UNKNOWN
            return if (extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION)) WaKind.GROUP else WaKind.DIRECT
        }

        @Suppress("DEPRECATION")
        private fun latestMessage(extras: Bundle): Parsed? {
            val raw = extras.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return null
            for (index in raw.indices.reversed()) {
                val bundle = raw[index] as? Bundle ?: continue
                val text = bundle.getCharSequence("text")?.toString()?.trim().orEmpty()
                if (text.isEmpty()) continue
                val person = bundle.getParcelable("sender_person") as? Person
                val sender = person?.name?.toString()?.trim().orEmpty()
                    .ifEmpty { bundle.getCharSequence("sender")?.toString()?.trim().orEmpty() }
                return Parsed(text, sender.ifEmpty { null })
            }
            return null
        }

        private data class Parsed(val text: String, val sender: String?)
    }
}
