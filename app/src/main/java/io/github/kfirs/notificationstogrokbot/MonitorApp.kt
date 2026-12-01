package io.github.kfirs.notificationstogrokbot

import android.app.Application
import io.github.kfirs.notificationstogrokbot.contacts.ContactsRepo
import io.github.kfirs.notificationstogrokbot.data.Repository
import io.github.kfirs.notificationstogrokbot.pipeline.Ingress
import io.github.kfirs.notificationstogrokbot.webhook.WebhookClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class MonitorApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    lateinit var graph: Graph
        private set

    override fun onCreate() {
        super.onCreate()
        val tag = getSharedPreferences("ui_prefs", MODE_PRIVATE).getString("lang", "system") ?: "system"
        Language.apply(tag)
        graph = Graph(this)
    }
}

class Graph(app: Application) {
    val repo = Repository(app)
    val contacts = ContactsRepo(app)
    val webhook = WebhookClient()
    val ingress = Ingress(app, repo, contacts, webhook)
}
