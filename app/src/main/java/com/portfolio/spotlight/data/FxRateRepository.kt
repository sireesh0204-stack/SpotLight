package com.portfolio.spotlight.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class FxRateRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getCachedRates(): Pair<Map<String, Double>, Boolean> {
        val lastUpdated = prefs.getLong(KEY_LAST_UPDATED, 0L)
        if (lastUpdated <= 0L) return DEFAULT_USD_RATES to false

        val cached = HashMap<String, Double>(SUPPORTED_CODES.size)
        for (code in SUPPORTED_CODES) {
            val raw = prefs.getString("rate_$code", null)?.toDoubleOrNull()
            if (raw != null && raw > 0.0 && raw.isFinite()) {
                cached[code] = raw
            }
        }
        if (cached.isEmpty()) return DEFAULT_USD_RATES to false

        val merged = LinkedHashMap(DEFAULT_USD_RATES)
        merged.putAll(cached)
        val hasAllCurrent = cached.size == SUPPORTED_CODES.size
        return merged to hasAllCurrent
    }

    suspend fun refreshIfStale(): Pair<Map<String, Double>, Boolean>? = withContext(Dispatchers.IO) {
        val lastUpdated = prefs.getLong(KEY_LAST_UPDATED, 0L)
        val cachedSchema = prefs.getInt(KEY_SCHEMA_VERSION, 0)
        val now = System.currentTimeMillis()
        val hasFullCache = cachedSchema == SCHEMA_VERSION &&
            SUPPORTED_CODES.all { prefs.contains("rate_$it") }

        if (hasFullCache && lastUpdated > 0L && (now - lastUpdated) < STALE_AFTER_MS) {
            return@withContext null
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://open.er-api.com/v6/latest/USD")
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                requestMethod = "GET"
            }
            if (conn.responseCode !in 200..299) return@withContext null
            val body = conn.inputStream.bufferedReader().use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(4096)
                var total = 0
                while (true) {
                    val read = reader.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_RESPONSE_CHARS) return@withContext null
                    sb.append(buf, 0, read)
                }
                sb.toString()
            }
            val json = JSONObject(body)
            if (json.optString("result") != "success") return@withContext null
            val ratesJson = json.optJSONObject("rates") ?: return@withContext null

            val editor = prefs.edit()
            val updated = LinkedHashMap(DEFAULT_USD_RATES)
            var liveCount = 0
            for (code in SUPPORTED_CODES) {
                val value = if (code == "USD") 1.0 else ratesJson.optDouble(code, -1.0)
                if (value > 0.0 && value.isFinite()) {
                    updated[code] = value
                    editor.putString("rate_$code", value.toString())
                    liveCount++
                }
            }
            if (liveCount >= MIN_LIVE_CODES) {
                editor
                    .putLong(KEY_LAST_UPDATED, now)
                    .putInt(KEY_SCHEMA_VERSION, SCHEMA_VERSION)
                    .apply()
                updated to true
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    companion object {
        private const val PREFS_NAME = "spotlight_fx"
        private const val KEY_LAST_UPDATED = "last_updated_ms"
        private const val KEY_SCHEMA_VERSION = "fx_schema_version"
        private const val SCHEMA_VERSION = 2
        private const val STALE_AFTER_MS = 12L * 60L * 60L * 1000L
        private const val MAX_RESPONSE_CHARS = 128 * 1024
        private const val MIN_LIVE_CODES = 10

        val DEFAULT_USD_RATES: Map<String, Double> = linkedMapOf(
            "USD" to 1.0,
            "INR" to 84.20,
            "EUR" to 0.92,
            "GBP" to 0.79,
            "JPY" to 154.50,
            "CAD" to 1.39,
            "AUD" to 1.54,
            "AED" to 3.67,
            "SGD" to 1.34,
            "CHF" to 0.88,
            "CNY" to 7.24,
            "HKD" to 7.78,
            "NZD" to 1.69,
            "KRW" to 1395.0,
            "MXN" to 20.10,
            "BRL" to 5.80,
            "SAR" to 3.75,
            "QAR" to 3.64,
            "KWD" to 0.307,
            "OMR" to 0.385,
            "BHD" to 0.377,
            "MYR" to 4.44,
            "THB" to 34.40,
            "IDR" to 15850.0,
            "PHP" to 58.60,
            "VND" to 25400.0,
            "PKR" to 278.0,
            "BDT" to 119.5,
            "LKR" to 292.0,
            "NPR" to 134.7,
            "ZAR" to 18.10,
            "TRY" to 34.60,
            "SEK" to 10.90,
            "NOK" to 11.05,
            "DKK" to 6.86,
            "PLN" to 4.07,
            "TWD" to 32.50,
            "ILS" to 3.72,
        )

        val SUPPORTED_CODES: List<String> = DEFAULT_USD_RATES.keys.toList()
    }
}
