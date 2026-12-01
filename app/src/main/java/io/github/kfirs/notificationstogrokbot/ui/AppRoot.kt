package io.github.kfirs.notificationstogrokbot.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.kfirs.notificationstogrokbot.R
import io.github.kfirs.notificationstogrokbot.ui.theme.NotificationsTheme

private enum class Tab { Status, Filters, Connection }

@Composable
fun AppRoot(vm: MonitorViewModel = viewModel()) {
    val context = LocalContext.current
    var tabName by rememberSaveable { mutableStateOf(Tab.Status.name) }
    val tab = Tab.valueOf(tabName)
    val language by vm.language.collectAsStateWithLifecycle()

    val smsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.refreshGates()
        if (!granted) vm.showBanner(R.string.sms_denied)
    }
    val contactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.refreshGates()
        vm.loadGroups()
        if (!granted) vm.showBanner(R.string.contacts_denied)
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.refreshGates()
        if (!granted) vm.showBanner(R.string.notifs_denied)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshGates()
                vm.loadGroups()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        vm.refreshGates()
        vm.loadGroups()
    }

    NotificationsTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                LanguageBar(
                    selected = language,
                    onSelect = vm::setLanguage,
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = tab == Tab.Status,
                        onClick = { tabName = Tab.Status.name },
                        icon = { Icon(Icons.Filled.Notifications, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_status)) },
                    )
                    NavigationBarItem(
                        selected = tab == Tab.Filters,
                        onClick = { tabName = Tab.Filters.name },
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_filters)) },
                    )
                    NavigationBarItem(
                        selected = tab == Tab.Connection,
                        onClick = { tabName = Tab.Connection.name },
                        icon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_connection)) },
                    )
                }
            },
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                when (tab) {
                    Tab.Status -> StatusScreen(
                        vm = vm,
                        onGrantSms = { smsLauncher.launch(Manifest.permission.RECEIVE_SMS) },
                        onGrantContacts = { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) },
                        onGrantNotifications = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        onOpenListener = { openListenerSettings(context) { vm.showBanner(R.string.failed_to_open) } },
                        onOpenBattery = { openBatterySettings(context) { vm.showBanner(R.string.failed_to_open) } },
                        onOpenBatteryList = { openBatteryList(context) { vm.showBanner(R.string.failed_to_open) } },
                        onOpenAppSettings = { openAppSettings(context) },
                        onOpenConnection = { tabName = Tab.Connection.name },
                    )
                    Tab.Filters -> FiltersScreen(
                        vm = vm,
                        onGrantContacts = { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) },
                    )
                    Tab.Connection -> ConnectionScreen(vm)
                }
            }
        }
    }
}

@Composable
private fun LanguageBar(selected: String, onSelect: (String) -> Unit) {
    val description = stringResource(R.string.cd_language)
    Column(
        Modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { contentDescription = description },
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
        )
        Row(
            Modifier
                .padding(top = 8.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LanguageChip(stringResource(R.string.lang_system), selected == "system") { onSelect("system") }
            LanguageChip(stringResource(R.string.lang_en), selected == "en") { onSelect("en") }
            LanguageChip(stringResource(R.string.lang_he), selected == "he") { onSelect("he") }
        }
    }
}

@Composable
private fun LanguageChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

private fun openListenerSettings(context: android.content.Context, onFail: () -> Unit) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    if (!safeStart(context, intent)) onFail()
}

private fun openBatterySettings(context: android.content.Context, onFail: () -> Unit) {
    val direct = Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        Uri.parse("package:${context.packageName}"),
    )
    if (!safeStart(context, direct) && !safeStart(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) {
        onFail()
    }
}

private fun openBatteryList(context: android.content.Context, onFail: () -> Unit) {
    if (!safeStart(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) onFail()
}

private fun openAppSettings(context: android.content.Context) {
    safeStart(
        context,
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ),
    )
}

private fun safeStart(context: android.content.Context, intent: Intent): Boolean = try {
    context.startActivity(intent)
    true
} catch (_: Exception) {
    false
}
