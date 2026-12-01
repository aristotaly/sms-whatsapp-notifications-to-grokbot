package io.github.kfirs.notificationstogrokbot.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.kfirs.notificationstogrokbot.MonitorApp

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_USER_UNLOCKED) return
        val app = context.applicationContext as? MonitorApp ?: return
        if (app.graph.repo.settings.value.monitorEnabled) {
            MonitorService.start(app)
        }
    }
}
