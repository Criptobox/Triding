package com.example.data.remote

import com.example.domain.PricePoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class LiveQuote(
    val symbol: String,
    val price: Double,
    val changePct: Double,
    val source: String,
    val fetchedAtMillis: Long
)

/**
 * Servicio ligero de cotizaciones en vivo con caché en memoria (TTL de 5 minutos)
 * para evitar agotar límites de API. Si falla la red o el símbolo no existe,
 * el ViewModel mantiene los datos semilla offline sin interrumpir la app.
 */
class MarketDataService(
    private val cacheTtlMillis: Long = 5 * 60 * 1000L
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val cache = mutableMapOf<String, LiveQuote>()

    private val cryptoIds = mapOf(
        "BTC" to "bitcoin",
        "ETH" to "ethereum",
        "SOL" to "solana"
    )

    suspend fun fetchLiveQuotes(symbols: List<String>, forceRefresh: Boolean = false): Map<String, LiveQuote> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val results = mutableMapOf<String, LiveQuote>()

            val cryptoToFetch = symbols.filter { it in cryptoIds.keys }
                .filter { forceRefresh || isExpired(it, now) }
            val stocksToFetch = symbols.filter { it !in cryptoIds.keys }
                .filter { forceRefresh || isExpired(it, now) }

            // Reutilizar caché vigente
            symbols.forEach { sym ->
                val cached = cache[sym]
                if (cached != null && !isExpired(sym, now) && !forceRefresh) {
                    results[sym] = cached
                }
            }

            // 1. Cripto vía CoinGecko API pública (sin API key)
            if (cryptoToFetch.isNotEmpty()) {
                val idsParam = cryptoToFetch.mapNotNull { cryptoIds[it] }.joinToString(",")
                runCatching {
                    val url = "https://api.coingecko.com/api/v3/simple/price?ids=$idsParam&vs_currencies=usd&include_24hr_change=true"
                    val req = Request.Builder().url(url).build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val json = JSONObject(resp.body?.string().orEmpty())
                            cryptoToFetch.forEach { sym ->
                                val id = cryptoIds[sym] ?: return@forEach
                                val obj = json.optJSONObject(id) ?: return@forEach
                                val price = obj.optDouble("usd", 0.0)
                                val chg = obj.optDouble("usd_24h_change", 0.0)
                                if (price > 0.0) {
                                    val quote = LiveQuote(sym, price, chg, "CoinGecko Live", now)
                                    cache[sym] = quote
                                    results[sym] = quote
                                }
                            }
                        }
                    }
                }
            }

            // 2. Acciones/ETF vía Yahoo Finance Chart API pública (fallback silencioso)
            stocksToFetch.forEach { sym ->
                runCatching {
                    val url = "https://query1.finance.yahoo.com/v8/finance/chart/$sym?range=1d&interval=1d"
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", "Mozilla/5.0")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val root = JSONObject(resp.body?.string().orEmpty())
                            val meta = root.optJSONObject("chart")
                                ?.optJSONArray("result")
                                ?.optJSONObject(0)
                                ?.optJSONObject("meta") ?: return@use
                            val price = meta.optDouble("regularMarketPrice", 0.0)
                            val prev = meta.optDouble("chartPreviousClose", price)
                            val chgPct = if (prev > 0.0) ((price - prev) / prev) * 100.0 else 0.0
                            if (price > 0.0) {
                                val quote = LiveQuote(sym, price, chgPct, "Yahoo Live", now)
                                cache[sym] = quote
                                results[sym] = quote
                            }
                        }
                    }
                }
            }

            results
        }

    /**
     * Velas de 1 minuto de hoy (Yahoo chart API, range=1d&interval=1m) para reconstruir
     * la apertura del piloto automático de opciones. Devuelve timestamps y cierres;
     * lista vacía si el mercado no ha abierto o es feriado. Lanza excepción si la red
     * falla o la respuesta no es válida: el llamador muestra el error, sin inventar datos.
     */
    suspend fun fetchTodayMinuteCandles(symbol: String): List<PricePoint> =
        withContext(Dispatchers.IO) {
            val url = "https://query1.finance.yahoo.com/v8/finance/chart/$symbol" +
                "?range=1d&interval=1m"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Yahoo respondió ${resp.code} para $symbol")
                }
                val result = JSONObject(resp.body?.string().orEmpty())
                    .optJSONObject("chart")
                    ?.optJSONArray("result")
                    ?.optJSONObject(0)
                    ?: throw IllegalStateException("Respuesta sin datos para $symbol")
                val timestamps = result.optJSONArray("timestamp")
                    ?: return@use emptyList()
                val closes = result.optJSONObject("indicators")
                    ?.optJSONArray("quote")
                    ?.optJSONObject(0)
                    ?.optJSONArray("close")
                    ?: return@use emptyList()
                val points = mutableListOf<PricePoint>()
                val count = minOf(timestamps.length(), closes.length())
                for (i in 0 until count) {
                    if (closes.isNull(i)) continue
                    val close = closes.optDouble(i, 0.0)
                    val tsSeconds = timestamps.optLong(i, 0L)
                    if (close > 0.0 && tsSeconds > 0L) {
                        points.add(PricePoint(tsSeconds * 1000L, close))
                    }
                }
                points.sortedBy { it.timestampMillis }
            }
        }

    private fun isExpired(symbol: String, nowMillis: Long): Boolean {
        val cached = cache[symbol] ?: return true
        return (nowMillis - cached.fetchedAtMillis) > cacheTtlMillis
    }
}
