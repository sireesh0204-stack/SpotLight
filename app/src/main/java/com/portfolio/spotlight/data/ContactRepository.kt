package com.portfolio.spotlight.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.portfolio.spotlight.model.ContactItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale

class ContactRepository private constructor(private val context: Context) {

    private data class IndexedContact(
        val item: ContactItem,
        val lowerName: String,
        val digits: String,
    )

    private val loadMutex = Mutex()

    @Volatile
    private var cachedContacts: List<IndexedContact> = emptyList()

    @Volatile
    private var lastLoadedAtMs: Long = 0L

    fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun hasCachedContacts(): Boolean = cachedContacts.isNotEmpty()

    fun searchCachedContacts(rawQuery: String, limit: Int = 3): List<ContactItem> {
        val query = rawQuery.trim().lowercase(Locale.US)
        if (query.length < 2) return emptyList()
        val snapshot = cachedContacts
        if (snapshot.isEmpty()) return emptyList()
        val queryDigits = query.filter { it.isDigit() }
        val results = ArrayList<ContactItem>(limit)
        for (entry in snapshot) {
            val matchName = entry.lowerName.contains(query)
            val matchPhone = queryDigits.length >= 3 && entry.digits.contains(queryDigits)
            if (matchName || matchPhone) {
                results += entry.item
                if (results.size >= limit) break
            }
        }
        return results
    }

    suspend fun warmUp(forceRefresh: Boolean = false) {
        if (!hasContactsPermission()) return
        val now = SystemClock.elapsedRealtime()
        if (!forceRefresh && cachedContacts.isNotEmpty() && (now - lastLoadedAtMs) < CACHE_TTL_MS) return

        withContext(Dispatchers.IO) {
            loadMutex.withLock {
                val innerNow = SystemClock.elapsedRealtime()
                if (!forceRefresh && cachedContacts.isNotEmpty() && (innerNow - lastLoadedAtMs) < CACHE_TTL_MS) {
                    return@withLock
                }
                val loaded = ArrayList<IndexedContact>()
                val seen = HashSet<String>()
                val projection = arrayOf(
                    ContactsContract.CommonDataKinds.Phone._ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                )

                try {
                    context.contentResolver.query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        projection,
                        null,
                        null,
                        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
                    )?.use { cursor ->
                        val idCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone._ID)
                        val nameCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                        val numCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idCol)
                            val name = cursor.getString(nameCol)?.trim() ?: continue
                            val num = cursor.getString(numCol)?.trim() ?: continue
                            val digits = num.filter { it.isDigit() }
                            if (digits.length < 6) continue
                            val lowerName = name.lowercase(Locale.US)
                            val key = "$lowerName:${digits.takeLast(10)}"
                            if (seen.add(key)) {
                                loaded += IndexedContact(
                                    item = ContactItem(id = id, name = name, phoneNumber = num),
                                    lowerName = lowerName,
                                    digits = digits,
                                )
                            }
                        }
                    }
                    cachedContacts = loaded
                    lastLoadedAtMs = SystemClock.elapsedRealtime()
                } catch (_: SecurityException) {
                } catch (_: RuntimeException) {
                }
            }
        }
    }

    suspend fun searchContacts(rawQuery: String, limit: Int = 3): List<ContactItem> {
        val query = rawQuery.trim()
        if (query.length < 2 || !hasContactsPermission()) return emptyList()

        if (cachedContacts.isNotEmpty()) {
            val hits = searchCachedContacts(query, limit)
            if ((SystemClock.elapsedRealtime() - lastLoadedAtMs) >= CACHE_TTL_MS) {
                warmUp(forceRefresh = false)
            }
            return hits
        }

        warmUp(forceRefresh = false)
        return searchCachedContacts(query, limit)
    }

    companion object {
        private const val CACHE_TTL_MS = 5L * 60L * 1000L

        @Volatile
        private var instance: ContactRepository? = null

        fun getInstance(context: Context): ContactRepository =
            instance ?: synchronized(this) {
                instance ?: ContactRepository(context.applicationContext).also { instance = it }
            }
    }
}
