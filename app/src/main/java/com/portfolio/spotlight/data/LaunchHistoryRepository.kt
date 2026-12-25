package com.portfolio.spotlight.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Zero-permission local launch history tracking ONLY apps launched through SpotLight.
 * Powers adaptive frecency search ranking and the optional Recent Apps quick-access strip
 * without ever requesting Usage Access (PACKAGE_USAGE_STATS).
 */
class LaunchHistoryRepository private constructor(private val context: Context) {

    data class LaunchRecord(
        val stableKey: String,
        val count: Int,
        val lastLaunchedAtMs: Long,
    )

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    @Volatile
    private var loaded = false

    private val _records = MutableStateFlow<Map<String, LaunchRecord>>(emptyMap())
    val records: StateFlow<Map<String, LaunchRecord>> = _records.asStateFlow()

    fun warmUp() {
        ioScope.launch { ensureLoaded() }
    }

    fun getSnapshot(): Map<String, LaunchRecord> {
        if (!loaded) ensureLoaded()
        return _records.value
    }

    fun frecencyMap(nowMs: Long = System.currentTimeMillis()): Map<String, Long> {
        val current = getSnapshot()
        if (current.isEmpty()) return emptyMap()
        val result = HashMap<String, Long>(current.size)
        for ((key, record) in current) {
            result[key] = computeFrecencyScore(record, nowMs)
        }
        return result
    }

    fun recentStableKeys(limit: Int = 8): List<String> {
        val current = getSnapshot()
        if (current.isEmpty()) return emptyList()
        return current.values
            .asSequence()
            .filter { it.count > 0 }
            .sortedWith(
                compareByDescending<LaunchRecord> { it.lastLaunchedAtMs }
                    .thenByDescending { it.count }
            )
            .take(limit)
            .map { it.stableKey }
            .toList()
    }

    fun recordLaunch(stableKey: String, nowMs: Long = System.currentTimeMillis()) {
        if (stableKey.isBlank()) return
        val updated = synchronized(lock) {
            if (!loaded) loadLocked()
            val prev = _records.value[stableKey]
            val nextRecord = LaunchRecord(
                stableKey = stableKey,
                count = ((prev?.count ?: 0) + 1).coerceAtMost(MAX_COUNT),
                lastLaunchedAtMs = nowMs,
            )
            val mutable = LinkedHashMap(_records.value)
            mutable[stableKey] = nextRecord
            val trimmed = trimToMaxEntries(mutable)
            _records.value = trimmed
            trimmed
        }
        ioScope.launch { persist(updated) }
    }

    fun pruneMissing(validKeys: Set<String>) {
        if (validKeys.isEmpty()) return
        val updated = synchronized(lock) {
            if (!loaded) loadLocked()
            val current = _records.value
            val filtered = current.filterKeys { it in validKeys }
            if (filtered.size == current.size) return
            _records.value = filtered
            filtered
        }
        ioScope.launch { persist(updated) }
    }

    fun clearHistory() {
        synchronized(lock) {
            loaded = true
            _records.value = emptyMap()
        }
        ioScope.launch {
            prefs.edit().remove(KEY_HISTORY_JSON).apply()
        }
    }

    private fun ensureLoaded() {
        if (loaded) return
        synchronized(lock) {
            if (!loaded) loadLocked()
        }
    }

    private fun loadLocked() {
        val raw = prefs.getString(KEY_HISTORY_JSON, null)
        val parsed = if (raw.isNullOrBlank()) {
            emptyMap()
        } else {
            try {
                val root = JSONObject(raw)
                val map = LinkedHashMap<String, LaunchRecord>()
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val count = obj.optInt("c", 0)
                    val lastMs = obj.optLong("t", 0L)
                    if (key.isNotBlank() && count > 0) {
                        map[key] = LaunchRecord(
                            stableKey = key,
                            count = count.coerceAtMost(MAX_COUNT),
                            lastLaunchedAtMs = lastMs,
                        )
                    }
                }
                trimToMaxEntries(map)
            } catch (_: Throwable) {
                emptyMap()
            }
        }
        _records.value = parsed
        loaded = true
    }

    private fun persist(map: Map<String, LaunchRecord>) {
        try {
            val root = JSONObject()
            for ((key, rec) in map) {
                val obj = JSONObject().apply {
                    put("c", rec.count)
                    put("t", rec.lastLaunchedAtMs)
                }
                root.put(key, obj)
            }
            prefs.edit().putString(KEY_HISTORY_JSON, root.toString()).apply()
        } catch (_: Throwable) {
        }
    }

    private fun trimToMaxEntries(map: Map<String, LaunchRecord>): Map<String, LaunchRecord> {
        if (map.size <= MAX_ENTRIES) return map
        return map.values
            .sortedWith(
                compareByDescending<LaunchRecord> { it.lastLaunchedAtMs }
                    .thenByDescending { it.count }
            )
            .take(MAX_ENTRIES)
            .associateBy { it.stableKey }
    }

    companion object {
        private const val PREFS_NAME = "spotlight_launch_history"
        private const val KEY_HISTORY_JSON = "launch_history_v1"
        private const val MAX_ENTRIES = 64
        private const val MAX_COUNT = 10_000

        fun computeFrecencyScore(record: LaunchRecord, nowMs: Long = System.currentTimeMillis()): Long {
            if (record.count <= 0) return 0L
            val ageMs = (nowMs - record.lastLaunchedAtMs).coerceAtLeast(0L)
            val ageHours = ageMs / 3_600_000L
            val recencyBonus = when {
                ageHours < 1L -> 600L
                ageHours < 6L -> 450L
                ageHours < 24L -> 320L
                ageHours < 72L -> 200L
                ageHours < 168L -> 120L
                ageHours < 720L -> 50L
                else -> 15L
            }
            val frequencyScore = record.count.coerceAtMost(500).toLong() * 80L
            return frequencyScore + recencyBonus
        }

        @Volatile
        private var instance: LaunchHistoryRepository? = null

        fun getInstance(context: Context): LaunchHistoryRepository =
            instance ?: synchronized(this) {
                instance ?: LaunchHistoryRepository(context.applicationContext).also { instance = it }
            }
    }
}
