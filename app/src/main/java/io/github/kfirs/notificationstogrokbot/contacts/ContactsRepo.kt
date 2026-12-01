package io.github.kfirs.notificationstogrokbot.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import io.github.kfirs.notificationstogrokbot.filter.ContactBook
import io.github.kfirs.notificationstogrokbot.filter.Match
import io.github.kfirs.notificationstogrokbot.filter.Phone

data class DeviceContact(
    val lookupKey: String,
    val name: String,
    val numbers: List<String>,
)

data class DeviceGroup(
    val id: Long,
    val title: String,
    val account: String,
)

sealed interface GroupLoad {
    data object NeedPermission : GroupLoad
    data object Unavailable : GroupLoad
    data class Ready(val groups: List<DeviceGroup>) : GroupLoad
}

class ContactsRepo(private val context: Context) {
    fun canRead(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun loadBook(): ContactBook {
        if (!canRead()) return ContactBook()
        return try {
            val names = mutableSetOf<String>()
            val numberKeys = mutableSetOf<String>()
            val nameByKey = mutableMapOf<String, String>()
            val contactIdToName = mutableMapOf<Long, String>()
            val contactIdToKeys = mutableMapOf<Long, MutableSet<String>>()

            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol).orEmpty().trim()
                    val number = cursor.getString(numberCol).orEmpty()
                    val cleaned = Match.cleanName(name)
                    if (cleaned.isNotEmpty()) {
                        names += cleaned
                        contactIdToName.putIfAbsent(id, cleaned)
                    }
                    val keys = Phone.keys(number)
                    numberKeys += keys
                    if (name.isNotEmpty()) {
                        keys.forEach { key -> nameByKey.putIfAbsent(key, name) }
                    }
                    contactIdToKeys.getOrPut(id) { mutableSetOf() }.addAll(keys)
                }
            }

            val groupsByName = mutableMapOf<String, MutableSet<Long>>()
            val groupsByKey = mutableMapOf<String, MutableSet<Long>>()
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(
                    ContactsContract.Data.CONTACT_ID,
                    ContactsContract.CommonDataKinds.GroupMembership.GROUP_ROW_ID,
                ),
                "${ContactsContract.Data.MIMETYPE}=?",
                arrayOf(ContactsContract.CommonDataKinds.GroupMembership.CONTENT_ITEM_TYPE),
                null,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(ContactsContract.Data.CONTACT_ID)
                val groupCol = cursor.getColumnIndexOrThrow(
                    ContactsContract.CommonDataKinds.GroupMembership.GROUP_ROW_ID,
                )
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val groupId = cursor.getLong(groupCol)
                    val name = contactIdToName[id]
                    if (!name.isNullOrEmpty()) {
                        groupsByName.getOrPut(name) { mutableSetOf() }.add(groupId)
                    }
                    contactIdToKeys[id].orEmpty().forEach { key ->
                        groupsByKey.getOrPut(key) { mutableSetOf() }.add(groupId)
                    }
                }
            }

            ContactBook(
                names = names,
                numberKeys = numberKeys,
                nameByKey = nameByKey,
                groupsByName = groupsByName,
                groupsByKey = groupsByKey,
                canRead = true,
            )
        } catch (_: Exception) {
            ContactBook()
        }
    }

    fun displayNameFor(number: String, book: ContactBook): String {
        for (key in Phone.keys(number)) {
            book.nameByKey[key]?.let { return it }
        }
        return ""
    }

    fun listContacts(): List<DeviceContact> {
        if (!canRead()) return emptyList()
        val byKey = linkedMapOf<String, DeviceContact>()
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            ),
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE LOCALIZED ASC",
        )?.use { cursor ->
            val keyCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
            val nameCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val key = cursor.getString(keyCol).orEmpty()
                if (key.isEmpty()) continue
                val name = cursor.getString(nameCol).orEmpty().trim()
                val number = cursor.getString(numberCol).orEmpty().trim()
                val existing = byKey[key]
                if (existing == null) {
                    byKey[key] = DeviceContact(
                        lookupKey = key,
                        name = name,
                        numbers = if (number.isEmpty()) emptyList() else listOf(number),
                    )
                } else if (number.isNotEmpty() && number !in existing.numbers) {
                    byKey[key] = existing.copy(numbers = existing.numbers + number)
                }
            }
        }
        return byKey.values.sortedBy { it.name.lowercase() }
    }

    fun listGroups(): GroupLoad {
        if (!canRead()) return GroupLoad.NeedPermission
        return try {
            val groups = mutableListOf<DeviceGroup>()
            context.contentResolver.query(
                ContactsContract.Groups.CONTENT_URI,
                arrayOf(
                    ContactsContract.Groups._ID,
                    ContactsContract.Groups.TITLE,
                    ContactsContract.Groups.ACCOUNT_NAME,
                    ContactsContract.Groups.DELETED,
                    ContactsContract.Groups.GROUP_VISIBLE,
                ),
                "${ContactsContract.Groups.DELETED}=0",
                null,
                "${ContactsContract.Groups.TITLE} COLLATE LOCALIZED ASC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(ContactsContract.Groups._ID)
                val titleCol = cursor.getColumnIndexOrThrow(ContactsContract.Groups.TITLE)
                val accountCol = cursor.getColumnIndexOrThrow(ContactsContract.Groups.ACCOUNT_NAME)
                val visibleCol = cursor.getColumnIndex(ContactsContract.Groups.GROUP_VISIBLE)
                while (cursor.moveToNext()) {
                    if (visibleCol >= 0 && !cursor.isNull(visibleCol) && cursor.getInt(visibleCol) == 0) {
                        continue
                    }
                    val title = cursor.getString(titleCol).orEmpty().trim()
                    if (title.isEmpty()) continue
                    groups += DeviceGroup(
                        id = cursor.getLong(idCol),
                        title = title,
                        account = cursor.getString(accountCol).orEmpty(),
                    )
                }
            }
            GroupLoad.Ready(groups.distinctBy { it.id })
        } catch (_: Exception) {
            GroupLoad.Unavailable
        }
    }
}
