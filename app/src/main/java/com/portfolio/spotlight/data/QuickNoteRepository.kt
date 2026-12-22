package com.portfolio.spotlight.data

import android.content.Context
import android.content.SharedPreferences
import com.portfolio.spotlight.model.QuickNoteItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class QuickNoteRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _notes = MutableStateFlow(readNotes())
    val notes: StateFlow<List<QuickNoteItem>> = _notes.asStateFlow()

    fun addNote(text: String): QuickNoteItem {
        val clean = text.trim()
        val item = QuickNoteItem(
            id = UUID.randomUUID().toString(),
            text = clean,
            createdAtMillis = System.currentTimeMillis(),
        )
        val updated = (listOf(item) + _notes.value).take(MAX_NOTES)
        _notes.value = updated
        persistNotes(updated)
        return item
    }

    fun deleteNote(id: String) {
        val updated = _notes.value.filterNot { it.id == id }
        _notes.value = updated
        persistNotes(updated)
    }

    private fun readNotes(): List<QuickNoteItem> {
        val raw = prefs.getString(KEY_NOTES_JSON, null) ?: return emptyList()
        return try {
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

    private fun persistNotes(items: List<QuickNoteItem>) {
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
    }

    companion object {
        private const val PREFS_NAME = "spotlight_quick_notes"
        private const val KEY_NOTES_JSON = "notes_json"
        private const val MAX_NOTES = 20
    }
}
