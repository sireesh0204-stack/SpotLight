package com.portfolio.spotlight.data

import android.content.Context
import android.content.SharedPreferences
import com.portfolio.spotlight.model.QuickNoteItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class QuickNoteRepository private constructor(private val context: Context) {

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    @Volatile
    private var loaded = false

    private val _notes = MutableStateFlow<List<QuickNoteItem>>(emptyList())
    val notes: StateFlow<List<QuickNoteItem>> = _notes.asStateFlow()

    fun warmUp() {
        ioScope.launch { ensureLoaded() }
    }

    fun addNote(text: String): QuickNoteItem {
        val clean = text.trim()
        val item = QuickNoteItem(
            id = UUID.randomUUID().toString(),
            text = clean,
            createdAtMillis = System.currentTimeMillis(),
        )
        val updated = synchronized(lock) {
            if (!loaded) loadLocked()
            val next = (listOf(item) + _notes.value).take(MAX_NOTES)
            _notes.value = next
            next
        }
        ioScope.launch { persistNotes(updated) }
        return item
    }

    fun deleteNote(id: String) {
        val updated = synchronized(lock) {
            if (!loaded) loadLocked()
            val next = _notes.value.filterNot { it.id == id }
            _notes.value = next
            next
        }
        ioScope.launch { persistNotes(updated) }
    }

    private fun ensureLoaded() {
        if (loaded) return
        synchronized(lock) {
            if (!loaded) loadLocked()
        }
    }

    private fun loadLocked() {
        val raw = prefs.getString(KEY_NOTES_JSON, null)
        _notes.value = if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            try {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val id = obj.optString("id")
                        val text = obj.optString("text")
                        val createdAt = obj.optLong("createdAtMillis", 0L)
                        if (id.isNotBlank() && text.isNotBlank()) {
                            add(QuickNoteItem(id = id, text = text, createdAtMillis = createdAt))
                        }
                    }
                }.take(MAX_NOTES)
            } catch (_: Throwable) {
                emptyList()
            }
        }
        loaded = true
    }

    private fun persistNotes(items: List<QuickNoteItem>) {
        try {
            val array = JSONArray()
            items.take(MAX_NOTES).forEach { note ->
                val obj = JSONObject().apply {
                    put("id", note.id)
                    put("text", note.text)
                    put("createdAtMillis", note.createdAtMillis)
                }
                array.put(obj)
            }
            prefs.edit().putString(KEY_NOTES_JSON, array.toString()).apply()
        } catch (_: Throwable) {
        }
    }

    companion object {
        private const val PREFS_NAME = "spotlight_quick_notes"
        private const val KEY_NOTES_JSON = "notes_json"
        private const val MAX_NOTES = 20

        @Volatile
        private var instance: QuickNoteRepository? = null

        fun getInstance(context: Context): QuickNoteRepository =
            instance ?: synchronized(this) {
                instance ?: QuickNoteRepository(context.applicationContext).also { instance = it }
            }
    }
}
