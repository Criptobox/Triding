package com.example.data.remote

import com.example.domain.NewsHeadline
import com.example.domain.REAL_QUOTE_SYMBOLS
import com.example.domain.PricePoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

data class LiveQuote(
    val symbol: String,
    val price: Double,
    val changePct: Double,
    val source: String,
    val fetchedAtMillis: Long
)

/** Resultado de una carga de precios: cotizaciones logradas y errores por fuente. */
data class LiveQuotesResult(
    val quotes: Map<String, LiveQuote>,
    val errors: List<String>
)

/**
 * Servicio ligero de cotizaciones en vivo con caché en memoria (TTL de 55 s,
 * acorde al refresco de 60 s del ViewModel). Solo pide símbolos que cotizan de
 * verdad; los errores se devuelven para mostrarlos en pantalla, nunca se
 * silencian ni se sustituyen por datos inventados.
 */
class MarketDataService(
    private val cacheTtlMillis: Long = 55 * 1000L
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

    suspend fun fetchLiveQuotes(symbols: List<String>, forceRefresh: Boolean = false): LiveQuotesResult =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val results = mutableMapOf<String, LiveQuote>()
            val errors = mutableListOf<String>()
            // Solo símbolos reales: los semilla inventados (ORN/NVY/HCN) no se piden.
            val requested = symbols.filter { it in REAL_QUOTE_SYMBOLS }

            val cryptoToFetch = requested.filter { it in cryptoIds.keys }
                .filter { forceRefresh || isExpired(it, now) }
            val stocksToFetch = requested.filter { it !in cryptoIds.keys }
                .filter { forceRefresh || isExpired(it, now) }

            // Reutilizar caché vigente
            requested.forEach { sym ->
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
                    val req = Request.Builder().url(url)
                        .header("User-Agent", BROWSER_USER_AGENT)
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            errors.add("CoinGecko respondió ${resp.code}")
                        } else {
                            val json = JSONObject(resp.body?.string().orEmpty())
                            cryptoToFetch.forEach { sym ->
                                val id = cryptoIds[sym] ?: return@forEach
                                val obj = json.optJSONObject(id) ?: return@forEach
                                val price = obj.optDouble("usd", 0.0)
                                val chg = obj.optDouble("usd_24h_change", 0.0)
                                if (price > 0.0) {
                                    val quote = LiveQuote(sym, price, chg, "CoinGecko", now)
                                    cache[sym] = quote
                                    results[sym] = quote
                                }
                            }
                        }
                    }
                }.onFailure { e ->
                    errors.add("CoinGecko: ${e.message ?: "error de red"}")
                }
            }

            // 2. Acciones/ETF vía Yahoo Finance Chart API pública.
            // query1 primero y query2 de respaldo si falla (429/bloqueo frecuente).
            stocksToFetch.forEach { sym ->
                var lastError: String? = null
                for (host in listOf("query1.finance.yahoo.com", "query2.finance.yahoo.com")) {
                    val quote = runCatching {
                        val url = "https://$host/v8/finance/chart/$sym?range=1d&interval=1d"
                        val req = Request.Builder()
                            .url(url)
                            .header("User-Agent", BROWSER_USER_AGENT)
                            .header("Accept", "application/json")
                            .build()
                        client.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) {
                                throw IllegalStateException("Yahoo respondió ${resp.code}")
                            }
                            val meta = JSONObject(resp.body?.string().orEmpty())
                                .optJSONObject("chart")
                                ?.optJSONArray("result")
                                ?.optJSONObject(0)
                                ?.optJSONObject("meta")
                                ?: throw IllegalStateException("Yahoo sin datos para $sym")
                            val price = meta.optDouble("regularMarketPrice", 0.0)
                            if (price <= 0.0) {
                                throw IllegalStateException("Yahoo sin precio para $sym")
                            }
                            val prev = meta.optDouble("chartPreviousClose", price)
                            val chgPct = if (prev > 0.0) ((price - prev) / prev) * 100.0 else 0.0
                            LiveQuote(sym, price, chgPct, "Yahoo", now)
                        }
                    }.onFailure { e ->
                        lastError = e.message ?: "error de red"
                    }.getOrNull()
                    if (quote != null) {
                        cache[sym] = quote
                        results[sym] = quote
                        lastError = null
                        break
                    }
                }
                if (lastError != null) {
                    errors.add("$sym: $lastError")
                }
            }

            LiveQuotesResult(quotes = results, errors = errors)
        }

    /**
     * Velas de 1 minuto de hoy (Yahoo chart API, range=1d&interval=1m) para reconstruir
     * la apertura del piloto automático de opciones. Devuelve timestamps y cierres;
     * lista vacía si el mercado no ha abierto o es feriado. Lanza excepción si la red
     * falla o la respuesta no es válida: el llamador muestra el error, sin inventar datos.
     */
    suspend fun fetchTodayMinuteCandles(symbol: String): List<PricePoint> =
        withContext(Dispatchers.IO) {
            // query1 con respaldo query2 ante 429/bloqueo de Yahoo.
            var lastError: Exception? = null
            for (host in listOf("query1.finance.yahoo.com", "query2.finance.yahoo.com")) {
                try {
                    return@withContext fetchMinuteCandlesFrom(host, symbol)
                } catch (e: Exception) {
                    lastError = e
                }
            }
            throw lastError ?: IllegalStateException("Yahoo sin datos para $symbol")
        }

    private fun fetchMinuteCandlesFrom(host: String, symbol: String): List<PricePoint> {
            val url = "https://$host/v8/finance/chart/$symbol" +
                "?range=1d&interval=1m"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json")
                .build()
            return client.newCall(req).execute().use { resp ->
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

    /**
     * Titulares recientes de un principal desde el RSS público de Yahoo Finance
     * (sin API key). Parseo simple y defensivo de título, fecha y enlace.
     * Lanza excepción si la red falla o la respuesta no es válida: el llamador
     * muestra el error, sin inventar titulares.
     */
    suspend fun fetchNewsHeadlines(symbol: String): List<NewsHeadline> =
        withContext(Dispatchers.IO) {
            val url = "https://feeds.finance.yahoo.com/rss/2.0/headline" +
                "?s=$symbol&region=US&lang=en-US"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException(
                        "Yahoo Noticias respondió ${resp.code} para $symbol"
                    )
                }
                val xml = resp.body?.string().orEmpty()
                if (xml.isBlank()) {
                    throw IllegalStateException("Sin titulares para $symbol")
                }
                parseRssHeadlines(xml)
            }
        }

    private fun parseRssHeadlines(xml: String): List<NewsHeadline> {
        fun tag(block: String, name: String): String {
            val match = Regex(
                "<$name>(?:<!\\[CDATA\\[)?(.*?)(?:\\]\\]>)?</$name>",
                RegexOption.DOT_MATCHES_ALL
            ).find(block) ?: return ""
            return decodeXml(match.groupValues[1].trim())
        }
        val dateFormat = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US)
        return Regex("<item>(.*?)</item>", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml)
            .mapNotNull { item ->
                val block = item.groupValues[1]
                val title = tag(block, "title")
                if (title.isBlank()) return@mapNotNull null
                val published = try {
                    dateFormat.parse(tag(block, "pubDate"))?.time ?: 0L
                } catch (e: Exception) {
                    0L
                }
                NewsHeadline(
                    title = title,
                    publishedMillis = published,
                    link = tag(block, "link")
                )
            }
            .sortedByDescending { it.publishedMillis }
            .take(10)
            .toList()
    }

    private fun decodeXml(text: String): String = text
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")

    private fun isExpired(symbol: String, nowMillis: Long): Boolean {
        val cached = cache[symbol] ?: return true
        return (nowMillis - cached.fetchedAtMillis) > cacheTtlMillis
    }

    companion object {
        // User-Agent completo de navegador: Yahoo bloquea agentes genéricos cortos.
        private const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    }
}
