package com.example.data.remote

import com.example.domain.BybitDemoEngine
import com.example.domain.BybitOptionContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Error de la API de Bybit con su retCode/retMsg exactos, para mostrarlos tal cual. */
class BybitApiException(
    val retCode: Int,
    val retMsg: String
) : Exception("Bybit retCode=$retCode: $retMsg")

data class BybitDemoBalance(
    val totalEquityUsdt: Double,
    val usdtWalletBalance: Double
)

data class BybitDemoPosition(
    val symbol: String,
    val side: String,
    val size: Double,
    val avgPrice: Double,
    val markPrice: Double,
    val unrealisedPnl: Double
)

data class BybitOrderResult(
    val orderId: String,
    val orderLinkId: String
)

/** Cotización de un contrato de opción: prima de referencia para dimensionar. */
data class BybitOptionQuote(
    val symbol: String,
    val lastPrice: Double,
    val bidPrice: Double,
    val askPrice: Double,
    val markPrice: Double
) {
    /** Prima estimada de compra: ask si existe; si no, mark; si no, último precio. */
    val premiumEstimate: Double
        get() = when {
            askPrice > 0.0 -> askPrice
            markPrice > 0.0 -> markPrice
            else -> lastPrice
        }
}

/**
 * Cliente de Bybit **Demo Trading** (API v5) para las Perp Options sobre
 * acciones. El endpoint está FIJO en código a api-demo.bybit.com: desde la
 * app es imposible apuntar a dinero real, y las claves solo viajan a ese
 * servidor. La clave se crea dentro del modo Demo Trading de la cuenta de
 * Yan (cuenta demo independiente, sin retiros).
 *
 * Firma HMAC-SHA256 sobre timestamp+apiKey+recvWindow+payload (query string
 * exacto en GET, JSON exacto en POST), cabeceras X-BAPI-*.
 */
class BybitDemoClient(
    private val apiKey: String,
    private val apiSecret: String
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val hasKeys: Boolean get() = apiKey.isNotBlank() && apiSecret.isNotBlank()

    /** Balance demo (cuenta UNIFIED): equity total y saldo USDT. */
    suspend fun fetchBalance(): BybitDemoBalance = withContext(Dispatchers.IO) {
        val result = signedGet("/v5/account/wallet-balance", "accountType=UNIFIED")
        val account = result.optJSONArray("list")?.optJSONObject(0)
            ?: throw BybitApiException(-1, "Respuesta sin cuenta UNIFIED")
        var usdt = 0.0
        val coins = account.optJSONArray("coin")
        if (coins != null) {
            for (i in 0 until coins.length()) {
                val coin = coins.optJSONObject(i) ?: continue
                if (coin.optString("coin") == "USDT") {
                    usdt = coin.optString("walletBalance").toDoubleOrNull() ?: 0.0
                }
            }
        }
        BybitDemoBalance(
            totalEquityUsdt = account.optString("totalEquity").toDoubleOrNull() ?: 0.0,
            usdtWalletBalance = usdt
        )
    }

    /**
     * Contratos de opción listados para [baseCoin] (público, sin firma),
     * siguiendo nextPageCursor hasta agotar la lista.
     */
    suspend fun fetchOptionContracts(baseCoin: String): List<BybitOptionContract> =
        withContext(Dispatchers.IO) {
            val contracts = mutableListOf<BybitOptionContract>()
            var cursor: String? = null
            var pages = 0
            do {
                val query = buildString {
                    append("category=option&baseCoin=").append(baseCoin)
                    append("&limit=1000")
                    if (!cursor.isNullOrBlank()) append("&cursor=").append(cursor)
                }
                val result = publicGet("/v5/market/instruments-info", query)
                val list = result.optJSONArray("list")
                if (list != null) {
                    for (i in 0 until list.length()) {
                        val item = list.optJSONObject(i) ?: continue
                        val symbol = item.optString("symbol")
                        if (symbol.isBlank()) continue
                        val priceFilter = item.optJSONObject("priceFilter")
                        val lotFilter = item.optJSONObject("lotSizeFilter")
                        contracts.add(
                            BybitOptionContract(
                                symbol = symbol,
                                baseCoin = item.optString("baseCoin", baseCoin),
                                optionsType = item.optString("optionsType"),
                                strike = BybitDemoEngine.parseStrike(symbol),
                                deliveryTimeMillis = item.optString("deliveryTime")
                                    .toLongOrNull() ?: 0L,
                                tickSize = priceFilter?.optString("tickSize")
                                    ?.toDoubleOrNull() ?: 0.0,
                                minOrderQty = lotFilter?.optString("minOrderQty")
                                    ?.toDoubleOrNull() ?: 0.0,
                                qtyStep = lotFilter?.optString("qtyStep")
                                    ?.toDoubleOrNull() ?: 0.0,
                                status = item.optString("status")
                            )
                        )
                    }
                }
                cursor = result.optString("nextPageCursor").takeIf { it.isNotBlank() }
                pages++
            } while (cursor != null && pages < 10)
            contracts
        }

    /** Cotización de un contrato concreto (público, sin firma). */
    suspend fun fetchOptionQuote(symbol: String): BybitOptionQuote =
        withContext(Dispatchers.IO) {
            val result = publicGet(
                "/v5/market/tickers",
                "category=option&symbol=$symbol"
            )
            val ticker = result.optJSONArray("list")?.optJSONObject(0)
                ?: throw BybitApiException(-1, "Sin cotización para $symbol")
            BybitOptionQuote(
                symbol = symbol,
                lastPrice = ticker.optString("lastPrice").toDoubleOrNull() ?: 0.0,
                bidPrice = ticker.optString("bid1Price").toDoubleOrNull() ?: 0.0,
                askPrice = ticker.optString("ask1Price").toDoubleOrNull() ?: 0.0,
                markPrice = ticker.optString("markPrice").toDoubleOrNull() ?: 0.0
            )
        }

    /** Posiciones de opciones abiertas en la cuenta demo. */
    suspend fun fetchPositions(): List<BybitDemoPosition> = withContext(Dispatchers.IO) {
        val result = signedGet("/v5/position/list", "category=option")
        val positions = mutableListOf<BybitDemoPosition>()
        val list = result.optJSONArray("list")
        if (list != null) {
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val size = item.optString("size").toDoubleOrNull() ?: 0.0
                if (size <= 0.0) continue
                positions.add(
                    BybitDemoPosition(
                        symbol = item.optString("symbol"),
                        side = item.optString("side"),
                        size = size,
                        avgPrice = item.optString("avgPrice").toDoubleOrNull() ?: 0.0,
                        markPrice = item.optString("markPrice").toDoubleOrNull() ?: 0.0,
                        unrealisedPnl = item.optString("unrealisedPnl")
                            .toDoubleOrNull() ?: 0.0
                    )
                )
            }
        }
        positions
    }

    /**
     * Orden de compra a mercado de un contrato, con TP/SL de tamaño completo
     * si se pasan (en opciones Bybit los ejecuta a mercado). orderLinkId
     * único obligatorio en opciones: protege contra duplicados.
     */
    suspend fun placeBuyOrder(
        symbol: String,
        qty: String,
        orderLinkId: String,
        takeProfit: String? = null,
        stopLoss: String? = null
    ): BybitOrderResult {
        val body = JSONObject()
            .put("category", "option")
            .put("symbol", symbol)
            .put("side", "Buy")
            .put("orderType", "Market")
            .put("qty", qty)
            .put("orderLinkId", orderLinkId)
        if (!takeProfit.isNullOrBlank()) body.put("takeProfit", takeProfit)
        if (!stopLoss.isNullOrBlank()) body.put("stopLoss", stopLoss)
        if (!takeProfit.isNullOrBlank() || !stopLoss.isNullOrBlank()) {
            body.put("tpslMode", "Full")
        }
        return createOrder(body)
    }

    /** Cierre manual de una posición: venta a mercado con reduceOnly. */
    suspend fun closePosition(
        symbol: String,
        qty: String,
        orderLinkId: String
    ): BybitOrderResult {
        val body = JSONObject()
            .put("category", "option")
            .put("symbol", symbol)
            .put("side", "Sell")
            .put("orderType", "Market")
            .put("qty", qty)
            .put("reduceOnly", true)
            .put("orderLinkId", orderLinkId)
        return createOrder(body)
    }

    private suspend fun createOrder(body: JSONObject): BybitOrderResult =
        withContext(Dispatchers.IO) {
            val result = signedPost("/v5/order/create", body.toString())
            BybitOrderResult(
                orderId = result.optString("orderId"),
                orderLinkId = result.optString("orderLinkId")
            )
        }

    // --- Transporte firmado/público ---

    private fun publicGet(path: String, query: String): JSONObject {
        val request = Request.Builder()
            .url("$BASE_URL$path?$query")
            .header("Accept", "application/json")
            .build()
        return execute(request)
    }

    private fun signedGet(path: String, query: String): JSONObject {
        requireKeys()
        val timestamp = System.currentTimeMillis()
        val signature = BybitDemoEngine.sign(timestamp, apiKey, apiSecret, query)
        val request = Request.Builder()
            .url("$BASE_URL$path?$query")
            .header("Accept", "application/json")
            .header("X-BAPI-API-KEY", apiKey)
            .header("X-BAPI-TIMESTAMP", timestamp.toString())
            .header("X-BAPI-RECV-WINDOW", BybitDemoEngine.RECV_WINDOW)
            .header("X-BAPI-SIGN", signature)
            .build()
        return execute(request)
    }

    private fun signedPost(path: String, jsonBody: String): JSONObject {
        requireKeys()
        val timestamp = System.currentTimeMillis()
        // Se firma el JSON exacto que se envía, byte a byte.
        val signature = BybitDemoEngine.sign(timestamp, apiKey, apiSecret, jsonBody)
        val request = Request.Builder()
            .url("$BASE_URL$path")
            .header("Accept", "application/json")
            .header("X-BAPI-API-KEY", apiKey)
            .header("X-BAPI-TIMESTAMP", timestamp.toString())
            .header("X-BAPI-RECV-WINDOW", BybitDemoEngine.RECV_WINDOW)
            .header("X-BAPI-SIGN", signature)
            .post(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        return execute(request)
    }

    private fun requireKeys() {
        if (!hasKeys) {
            throw BybitApiException(-1, "Faltan las claves API de Bybit Demo")
        }
    }

    /** Ejecuta y devuelve el objeto result; retCode != 0 lanza con el error exacto. */
    private fun execute(request: Request): JSONObject {
        client.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            val root = try {
                JSONObject(text)
            } catch (e: Exception) {
                throw BybitApiException(
                    resp.code,
                    "Respuesta no válida de Bybit Demo (HTTP ${resp.code})"
                )
            }
            val retCode = root.optInt("retCode", -1)
            if (!resp.isSuccessful || retCode != 0) {
                throw BybitApiException(
                    retCode,
                    root.optString("retMsg").ifBlank { "HTTP ${resp.code}" }
                )
            }
            return root.optJSONObject("result") ?: JSONObject()
        }
    }

    companion object {
        /**
         * Endpoint Demo FIJO. No hay ajuste para cambiarlo: la app nunca
         * puede apuntar a la cuenta de dinero real de Bybit.
         */
        const val BASE_URL = "https://api-demo.bybit.com"

        private val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
