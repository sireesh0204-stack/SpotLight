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
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getCachedRates(): Pair<Map<String, Double>, Boolean> {
        val lastUpdated = prefs.getLong(KEY_LAST_UPDATED, 0L)
        if (lastUpdated <= 0L) return DEFAULT_USD_RATES to false
        val rates = mutableMapOf<String, Double>()
        for (code in SUPPORTED_CODES) {
            val raw = prefs.getString("rate_$code", null)?.toDoubleOrNull()
            if (raw != null && raw > 0.0) rates[code] = raw
        }
        return if (rates.size == SUPPORTED_CODES.size) {
            rates to true
        } else {
            DEFAULT_USD_RATES to false
        }
    }

    suspend fun refreshIfStale(): Pair<Map<String, Double>, Boolean>? = withContext(Dispatchers.IO) {
        val lastUpdated = prefs.getLong(KEY_LAST_UPDATED, 0L)
        val now = System.currentTimeMillis()
        if (lastUpdated > 0L && (now - lastUpdated) < STALE_AFTER_MS) {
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
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            if (json.optString("result") != "success") return@withContext null
            val ratesJson = json.optJSONObject("rates") ?: return@withContext null

            val editor = prefs.edit()
            val updated = mutableMapOf<String, Double>()
            for (code in SUPPORTED_CODES) {
                val value = if (code == "USD") 1.0 else ratesJson.optDouble(code, -1.0)
                if (value > 0.0 && value.isFinite()) {
                    updated[code] = value
                    editor.putString("rate_$code", value.toString())
                }
            }
            if (updated.size == SUPPORTED_CODES.size) {
                editor.putLong(KEY_LAST_UPDATED, now).apply()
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
        private const val STALE_AFTER_MS = 12L * 60L * 60L * 1000L

        val SUPPORTED_CODES = listOf("USD", "INR", "EUR", "GBP", "JPY", "CAD", "AUD", "AED", "SGD", "CHF")

        val DEFAULT_USD_RATES = mapOf(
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
        )
    }
}
