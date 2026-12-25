package com.portfolio.spotlight.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.portfolio.spotlight.model.ContactItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale

class ContactRepository private constructor(private val context: Context) {

    private data class IndexedContact(
        val item: ContactItem,
        val lowerName: String,
        val words: List<String>,
        val digits: String,
    )

    private val loadMutex = Mutex()
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cachedContacts: List<IndexedContact> = emptyList()

    @Volatile
    private var hasLoadedOnce: Boolean = false

    @Volatile
    private var lastLoadedAtMs: Long = 0L

    fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun hasCachedContacts(): Boolean = hasLoadedOnce

    fun invalidateCache() {
        hasLoadedOnce = false
        lastLoadedAtMs = 0L
        cachedContacts = emptyList()
    }

    fun searchCachedContacts(rawQuery: String, limit: Int = 3): List<ContactItem> {
        val query = rawQuery.trim().lowercase(Locale.US)
        if (query.length < 2) return emptyList()
        val snapshot = cachedContacts
        if (snapshot.isEmpty()) return emptyList()
        val queryDigits = query.filter { it.isDigit() }

        val scored = ArrayList<Pair<ContactItem, Int>>()
        for (entry in snapshot) {
            val score = scoreContact(entry.lowerName, entry.words, entry.digits, query, queryDigits)
            if (score > 0) {
                scored += entry.item to score
            }
        }
        if (scored.isEmpty()) return emptyList()

        scored.sortWith(
            compareByDescending<Pair<ContactItem, Int>> { it.second }
                .thenBy { it.first.name.lowercase(Locale.US) }
        )
        val takeCount = minOf(limit, scored.size)
        val results = ArrayList<ContactItem>(takeCount)
        for (i in 0 until takeCount) {
            results += scored[i].first
        }
        return results
    }

    suspend fun warmUp(forceRefresh: Boolean = false) {
        if (!hasContactsPermission()) {
            invalidateCache()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (!forceRefresh && hasLoadedOnce && (now - lastLoadedAtMs) < CACHE_TTL_MS) return

        withContext(Dispatchers.IO) {
            loadMutex.withLock {
                val innerNow = SystemClock.elapsedRealtime()
                if (!forceRefresh && hasLoadedOnce && (innerNow - lastLoadedAtMs) < CACHE_TTL_MS) {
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
                                    words = lowerName.split(' ', '-', '_', '.').filter { it.isNotEmpty() },
                                    digits = digits,
                                )
                            }
                        }
                    }
                    cachedContacts = loaded
                    hasLoadedOnce = true
                    lastLoadedAtMs = SystemClock.elapsedRealtime()
                } catch (_: SecurityException) {
                    invalidateCache()
                } catch (_: RuntimeException) {
                }
            }
        }
    }

    suspend fun searchContacts(rawQuery: String, limit: Int = 3): List<ContactItem> {
        val query = rawQuery.trim()
        if (query.length < 2 || !hasContactsPermission()) return emptyList()

        if (hasLoadedOnce) {
            val hits = searchCachedContacts(query, limit)
            if ((SystemClock.elapsedRealtime() - lastLoadedAtMs) >= CACHE_TTL_MS) {
                bgScope.launch { warmUp(forceRefresh = true) }
            }
            return hits
        }

        warmUp(forceRefresh = false)
        return searchCachedContacts(query, limit)
    }

    companion object {
        private const val CACHE_TTL_MS = 5L * 60L * 1000L

        internal fun scoreContact(
            lowerName: String,
            words: List<String>,
            digits: String,
            lowerQuery: String,
            queryDigits: String,
        ): Int {
            if (lowerName == lowerQuery) return 100
            if (lowerName.startsWith(lowerQuery)) return 85
            if (words.any { it.startsWith(lowerQuery) }) return 75
            if (lowerName.contains(lowerQuery)) return 60
            if (queryDigits.length >= 3 && digits.contains(queryDigits)) return 50
            return 0
        }

        @Volatile
        private var instance: ContactRepository? = null

        fun getInstance(context: Context): ContactRepository =
            instance ?: synchronized(this) {
                instance ?: ContactRepository(context.applicationContext).also { instance = it }
            }
    }
}
