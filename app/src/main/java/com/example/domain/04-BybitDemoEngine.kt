package com.example.domain

import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs
import kotlin.math.floor

/**
 * Lógica pura de la conexión a Bybit Demo (Perp Options / opciones TradFi):
 * firma HMAC-SHA256 de la API v5, elección del contrato at-the-money del
 * vencimiento más cercano y cálculo de cantidad según inversión y lote.
 *
 * Solo entorno Demo: el endpoint está fijo en el cliente
 * (api-demo.bybit.com); desde la app es imposible apuntar a dinero real.
 */

/** Un contrato de opción listado en Bybit (category=option). */
data class BybitOptionContract(
    /** Símbolo completo del contrato, con vencimiento, strike y C/P. Nunca solo «NVDA». */
    val symbol: String,
    val baseCoin: String,
    /** "Call" o "Put" según instruments-info (optionsType). */
    val optionsType: String,
    /** Strike parseado del símbolo; null si no se pudo parsear. */
    val strike: Double?,
    /** Vencimiento en millis (deliveryTime); 0 si la API no lo da. */
    val deliveryTimeMillis: Long,
    val tickSize: Double,
    val minOrderQty: Double,
    val qtyStep: Double,
    val status: String = ""
) {
    val isCall: Boolean get() = optionsType.equals("Call", ignoreCase = true)
    val isPut: Boolean get() = optionsType.equals("Put", ignoreCase = true)
    val isTrading: Boolean get() = status.isBlank() || status.equals("Trading", ignoreCase = true)
}

/** Par call+put at-the-money elegido para un principal. */
data class BybitAtmPair(
    val baseCoin: String,
    val call: BybitOptionContract,
    val put: BybitOptionContract,
    val deliveryTimeMillis: Long
)

object BybitDemoEngine {

    const val RECV_WINDOW = "5000"

    /**
     * Firma de la API v5 de Bybit: HMAC-SHA256 en hex minúsculas sobre
     * timestamp + apiKey + recvWindow + payload, donde payload es el query
     * string exacto en GET y el JSON exacto en POST.
     */
    fun sign(
        timestampMillis: Long,
        apiKey: String,
        apiSecret: String,
        payload: String,
        recvWindow: String = RECV_WINDOW
    ): String {
        val message = "$timestampMillis$apiKey$recvWindow$payload"
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(apiSecret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val digest = mac.doFinal(message.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte ->
            String.format(Locale.US, "%02x", byte.toInt() and 0xff)
        }
    }

    /**
     * Strike desde el símbolo del contrato. Formato típico:
     * NVDA-27MAR26-150-C-USDT o BTC-25JUN27-66000-P-USDT: el strike es el
     * segmento anterior a la C/P. Null si el formato no encaja.
     */
    fun parseStrike(symbol: String): Double? {
        val parts = symbol.split("-")
        val typeIndex = parts.indexOfFirst {
            it.equals("C", ignoreCase = true) || it.equals("P", ignoreCase = true)
        }
        if (typeIndex <= 0) return null
        return parts[typeIndex - 1].toDoubleOrNull()
    }

    /**
     * Elige el par call+put at-the-money del vencimiento más cercano para
     * [baseCoin] dado el precio real del subyacente. Solo contratos en
     * estado Trading con strike parseable y vencimiento futuro (si la API
     * no da deliveryTime se trata como sin vencimiento cercano y va al
     * final). Null si no hay par completo: no se inventa contrato.
     */
    fun chooseAtmPair(
        contracts: List<BybitOptionContract>,
        baseCoin: String,
        underlyingPrice: Double,
        nowMillis: Long
    ): BybitAtmPair? {
        if (underlyingPrice <= 0.0) return null
        val usable = contracts.filter {
            it.baseCoin.equals(baseCoin, ignoreCase = true) &&
                it.isTrading && it.strike != null &&
                (it.deliveryTimeMillis == 0L || it.deliveryTimeMillis > nowMillis)
        }
        if (usable.isEmpty()) return null
        // Vencimiento más cercano que tenga call y put.
        val expiries = usable
            .map { if (it.deliveryTimeMillis == 0L) Long.MAX_VALUE else it.deliveryTimeMillis }
            .distinct()
            .sorted()
        for (expiry in expiries) {
            val atExpiry = usable.filter {
                (if (it.deliveryTimeMillis == 0L) Long.MAX_VALUE else it.deliveryTimeMillis) == expiry
            }
            val call = atExpiry.filter { it.isCall }
                .minByOrNull { abs((it.strike ?: 0.0) - underlyingPrice) }
            val put = atExpiry.filter { it.isPut }
                .minByOrNull { abs((it.strike ?: 0.0) - underlyingPrice) }
            if (call != null && put != null) {
                return BybitAtmPair(
                    baseCoin = baseCoin,
                    call = call,
                    put = put,
                    deliveryTimeMillis = if (expiry == Long.MAX_VALUE) 0L else expiry
                )
            }
        }
        return null
    }

    /**
     * Cantidad a comprar con [legInvestment] USDT a prima [premium] por
     * contrato, redondeada hacia abajo al paso de lote. Null si la inversión
     * no alcanza para el lote mínimo: en ese caso no se ordena.
     */
    fun qtyForInvestment(
        legInvestment: Double,
        premium: Double,
        minOrderQty: Double,
        qtyStep: Double
    ): Double? {
        if (legInvestment <= 0.0 || premium <= 0.0) return null
        val step = if (qtyStep > 0.0) qtyStep else 0.01
        val raw = legInvestment / premium
        val qty = floor(raw / step) * step
        // Evitar residuos de coma flotante tipo 0.30000000000000004.
        val clean = Math.round(qty * 1_000_000.0) / 1_000_000.0
        if (clean <= 0.0) return null
        if (minOrderQty > 0.0 && clean < minOrderQty - 1e-9) return null
        return clean
    }

    /** Precio de take-profit de la pata: prima × (1 + objetivo %). */
    fun takeProfitPrice(premium: Double, targetPct: Double): Double =
        premium * (1.0 + targetPct / 100.0)

    /** Precio de stop-loss de la pata: prima × (1 − stop %). */
    fun stopLossPrice(premium: Double, stopPct: Double): Double =
        premium * (1.0 - stopPct / 100.0)

    /**
     * Formatea un precio/cantidad como string para la API, respetando los
     * decimales que implica [step] (tickSize o qtyStep). Sin notación
     * científica y sin ceros de más.
     */
    fun formatDecimal(value: Double, step: Double): String {
        val decimals = decimalsForStep(step)
        var text = String.format(Locale.US, "%.${decimals}f", value)
        if (text.contains(".")) {
            text = text.trimEnd('0').trimEnd('.')
        }
        return if (text.isBlank() || text == "-0") "0" else text
    }

    private fun decimalsForStep(step: Double): Int {
        if (step <= 0.0) return 6
        var decimals = 0
        var scaled = step
        while (decimals < 8 && abs(scaled - Math.round(scaled)) > 1e-9) {
            scaled *= 10.0
            decimals++
        }
        return decimals
    }

    /**
     * orderLinkId único y determinista por día/principal/pata: si la app se
     * reabre o el piloto se re-ejecuta, Bybit rechaza el duplicado en vez de
     * poner la orden dos veces. Máx. 36 caracteres según la API.
     */
    fun orderLinkId(etDayStartMillis: Long, baseCoin: String, isCall: Boolean): String {
        val day = etDayStartMillis / (24L * 60 * 60 * 1000)
        return "ti-$day-${baseCoin.uppercase(Locale.US)}-${if (isCall) "C" else "P"}"
            .take(36)
    }
}
