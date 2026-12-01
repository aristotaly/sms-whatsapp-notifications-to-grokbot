package io.github.kfirs.notificationstogrokbot.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.kfirs.notificationstogrokbot.R
import io.github.kfirs.notificationstogrokbot.contacts.DeviceContact
import io.github.kfirs.notificationstogrokbot.filter.SavedContact

@Composable
fun ContactPickerDialog(
    vm: MonitorViewModel,
    already: List<SavedContact>,
    contactsAllowed: Boolean,
    onGrant: () -> Unit,
    onDismiss: () -> Unit,
    onDone: (List<DeviceContact>) -> Unit,
) {
    var loading by remember { mutableStateOf(contactsAllowed) }
    var contacts by remember { mutableStateOf<List<DeviceContact>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(already.map { it.lookupKey }.filter { it.isNotBlank() }.toSet()) }

    LaunchedEffect(contactsAllowed) {
        if (!contactsAllowed) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        contacts = vm.loadContacts()
        loading = false
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.picker_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.picker_cancel))
                    }
                }
                when {
                    !contactsAllowed -> {
                        Text(stringResource(R.string.contacts_permission_needed))
                        TextButton(onClick = onGrant) { Text(stringResource(R.string.action_grant)) }
                    }
                    loading -> CircularProgressIndicator()
                    else -> {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.search_contacts)) },
                            singleLine = true,
                        )
                        Text(stringResource(R.string.selected_count, selected.size))
                        val shown = contacts.filter { contact ->
                            val needle = query.trim()
                            if (needle.isEmpty()) true
                            else contact.name.contains(needle, ignoreCase = true) ||
                                contact.numbers.any { it.contains(needle) }
                        }
                        if (shown.isEmpty()) {
                            Text(stringResource(R.string.no_contacts))
                        } else {
                            LazyColumn(Modifier.weight(1f)) {
                                items(shown, key = { it.lookupKey }) { contact ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(
                                            checked = contact.lookupKey in selected,
                                            onCheckedChange = { checked ->
                                                selected = if (checked) selected + contact.lookupKey else selected - contact.lookupKey
                                            },
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(contact.name.ifBlank { contact.numbers.firstOrNull().orEmpty() })
                                            val numbers = contact.numbers.joinToString(" · ")
                                            if (numbers.isNotBlank()) {
                                                Text(
                                                    numbers,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onDismiss) { Text(stringResource(R.string.picker_cancel)) }
                            TextButton(onClick = {
                                onDone(contacts.filter { it.lookupKey in selected })
                            }) { Text(stringResource(R.string.picker_done)) }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(initialMinute: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val context = LocalContext.current
    val state = rememberTimePickerState(
        initialHour = initialMinute / 60,
        initialMinute = initialMinute % 60,
        is24Hour = DateFormat.is24HourFormat(context),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onConfirm(state.hour * 60 + state.minute)
                onDismiss()
            }) { Text(stringResource(R.string.picker_done)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.picker_cancel)) }
        },
        text = { TimePicker(state = state) },
    )
}
