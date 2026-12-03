package com.fingrad.app.data.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class CoinQuote(val priceUsd: Double, val change24h: Double)

/** Fetches public market data. No API keys, no personal data leaves the device. */
class PriceService {

    suspend fun coinQuotes(coinIds: List<String>): Map<String, CoinQuote> = withContext(Dispatchers.IO) {
        if (coinIds.isEmpty()) return@withContext emptyMap()
        val ids = URLEncoder.encode(coinIds.distinct().joinToString(","), "UTF-8")
        val body = get("https://api.coingecko.com/api/v3/simple/price?ids=$ids&vs_currencies=usd&include_24hr_change=true")
        val json = JSONObject(body)
        buildMap {
            json.keys().forEach { id ->
                val o = json.optJSONObject(id) ?: return@forEach
                val price = o.optDouble("usd", Double.NaN)
                if (!price.isNaN()) put(id, CoinQuote(price, o.optDouble("usd_24h_change", 0.0).let { if (it.isNaN()) 0.0 else it }))
            }
        }
    }

    /** Units of [currencyCode] per one US dollar. */
    suspend fun usdRate(currencyCode: String): Double? = withContext(Dispatchers.IO) {
        if (currencyCode == "USD") return@withContext 1.0
        runCatching {
            val json = JSONObject(get("https://open.er-api.com/v6/latest/USD"))
            json.getJSONObject("rates").optDouble(currencyCode, Double.NaN).takeIf { !it.isNaN() }
        }.getOrNull()
    }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        return try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("User-Agent", "FinGrad-Android")
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
