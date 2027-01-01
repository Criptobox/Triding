package com.example.domain

import com.example.data.remote.LiveQuote

/** Símbolos semilla que sí cotizan en mercado real y se pueden cargar en vivo. */
val REAL_QUOTE_SYMBOLS: Set<String> = setOf(
    "NVDA", "TSLA", "AAPL", "MSFT", "SPY", "QQQ", "BTC", "ETH", "SOL"
)

/** Precio listo para mostrar: real en vivo o semilla de ejemplo, nunca mezclados. */
data class DisplayPrice(
    val price: Double,
    val changePct: Double,
    val isLive: Boolean,
    val sourceLabel: String
)

/**
 * Elige qué precio mostrar para un activo. Si hay cotización real cargada y el
 * símbolo cotiza de verdad, manda el precio real con su fuente. En cualquier
 * otro caso devuelve el precio semilla marcado como ejemplo, para no presentar
 * nunca un dato inventado como si fuera real.
 */
fun selectDisplayPrice(
    symbol: String,
    seedPrice: Double,
    seedChangePct: Double,
    liveQuote: LiveQuote?
): DisplayPrice {
    return if (symbol in REAL_QUOTE_SYMBOLS && liveQuote != null && liveQuote.price > 0.0) {
        DisplayPrice(
            price = liveQuote.price,
            changePct = liveQuote.changePct,
            isLive = true,
            sourceLabel = liveQuote.source
        )
    } else {
        DisplayPrice(
            price = seedPrice,
            changePct = seedChangePct,
            isLive = false,
            sourceLabel = "Ejemplo · sin conexión"
        )
    }
}
