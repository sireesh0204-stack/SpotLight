package com.portfolio.spotlight.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.portfolio.spotlight.model.ContactItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class ContactRepository(private val context: Context) {

    fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun searchContacts(rawQuery: String, limit: Int = 3): List<ContactItem> =
        withContext(Dispatchers.IO) {
            val query = rawQuery.trim()
            if (query.length < 2 || !hasContactsPermission()) return@withContext emptyList()

            val results = mutableListOf<ContactItem>()
            val seen = HashSet<String>()
            val escaped = query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone._ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            )
            val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? ESCAPE '\\'"
            val args = arrayOf("%$escaped%")

            try {
                context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    projection,
                    selection,
                    args,
                    "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val numCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    while (cursor.moveToNext() && results.size < limit) {
                        val id = cursor.getLong(idCol)
                        val name = cursor.getString(nameCol)?.trim() ?: continue
                        val num = cursor.getString(numCol)?.trim() ?: continue
                        val digits = num.filter { it.isDigit() }
                        if (digits.length < 6) continue
                        val key = "${name.lowercase(Locale.US)}:${digits.takeLast(10)}"
                        if (seen.add(key)) {
                            results += ContactItem(id = id, name = name, phoneNumber = num)
                        }
                    }
                }
            } catch (_: SecurityException) {
            } catch (_: RuntimeException) {
            }
            results
        }
}
