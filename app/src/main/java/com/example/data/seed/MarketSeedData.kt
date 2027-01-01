package com.example.data.seed

import com.example.data.local.PaperPositionEntity
import com.example.data.local.PredictionRecordEntity
import com.example.data.local.RiskAuditEntity
import com.example.data.local.WatchlistEntity
import com.example.data.model.AssetCategory
import com.example.data.model.CandlePoint
import com.example.data.model.DecisionVerdict
import com.example.data.model.GlobalIndexQuote
import com.example.data.model.MarketAsset
import com.example.data.model.MarketSegment
import com.example.data.model.NewsItem
import com.example.data.model.RadarProject
import com.example.data.model.SentimentPolarity
import com.example.data.model.SourceTier
import com.example.data.model.Timeframe
import kotlin.math.abs
import kotlin.math.sin

object MarketSeedData {

    val globalIndices = listOf(
        GlobalIndexQuote("S&P 500", "6,075.11", 1.12, MarketSegment.STOCKS),
        GlobalIndexQuote("NASDAQ", "19,692.48", 1.35, MarketSegment.STOCKS),
        GlobalIndexQuote("BTC", "104,250", 2.18, MarketSegment.CRYPTO)
    )

    val portfolioHistoryStocks = listOf(
        10000.0, 10120.0, 10080.0, 10310.0, 10440.0, 10390.0,
        10680.0, 10910.0, 10840.0, 11180.0, 11420.0, 11690.0,
        11810.0, 12050.0, 11990.0, 12280.0, 12450.75
    )

    val assets = listOf(
        MarketAsset(
            symbol = "NVDA",
            name = "NVIDIA",
            category = AssetCategory.STOCK,
            price = 148.75,
            changePct = 2.31,
            volumeDisplay = "54.2M",
            supportLevel = 145.00,
            resistanceLevel = 152.00,
            opportunityScore = 95,
            convictionLabel = "Alto",
            selectionReason = "Ruptura de volumen 1.4x sobre media 20 sesiones con soporte técnico defendido en \$145.",
            liquidityNote = "Spread estimado bajo (0.02%). Alta profundidad.",
            sparkline = listOf(141.2, 142.8, 142.1, 143.9, 145.2, 144.8, 146.5, 147.0, 148.75),
            updatedAt = "Simulación · 01 Ene 2027",
            volatilityAnnualPct = 42.5,
            sector = "Semiconductores",
            peRatio = "48.2x",
            dividendYield = "0.03%",
            marketCap = "3.64T"
        ),
        MarketAsset(
            symbol = "TSLA",
            name = "Tesla",
            category = AssetCategory.STOCK,
            price = 398.40,
            changePct = -0.87,
            volumeDisplay = "38.1M",
            supportLevel = 385.00,
            resistanceLevel = 418.00,
            opportunityScore = 92,
            convictionLabel = "Alto",
            selectionReason = "Volatilidad elevada previa a entregas trimestrales; debate abierto entre margen y crecimiento.",
            liquidityNote = "Spread bajo (0.03%). Riesgo de gaps en apertura.",
            sparkline = listOf(406.0, 408.2, 404.5, 402.0, 405.1, 401.3, 399.8, 400.2, 398.40),
            updatedAt = "Simulación · 01 Ene 2027",
            volatilityAnnualPct = 58.0,
            sector = "Automoción / Energía",
            peRatio = "71.4x",
            dividendYield = "—",
            marketCap = "1.27T"
        ),
        MarketAsset(
            symbol = "AAPL",
            name = "Apple",
            category = AssetCategory.STOCK,
            price = 203.17,
            changePct = 1.24,
            volumeDisplay = "42.1M",
            supportLevel = 197.50,
            resistanceLevel = 208.00,
            opportunityScore = 84,
            convictionLabel = "Medio",
            selectionReason = "Tendencia alcista estable con menor volatilidad que sus pares tecnológicos.",
            liquidityNote = "Liquidez institucional máxima. Spread mínimo.",
            sparkline = listOf(198.1, 198.9, 199.5, 199.2, 200.4, 201.0, 201.8, 202.4, 203.17),
            updatedAt = "Simulación · 01 Ene 2027",
            volatilityAnnualPct = 22.8,
            sector = "Tecnología",
            peRatio = "31.5x",
            dividendYield = "0.49%",
            marketCap = "3.08T"
        ),
        MarketAsset(
            symbol = "MSFT",
            name = "Microsoft",
            category = AssetCategory.STOCK,
            price = 442.60,
            changePct = 0.94,
            volumeDisplay = "19.8M",
            supportLevel = 432.00,
            resistanceLevel = 455.00,
            opportunityScore = 87,
            convictionLabel = "Medio",
            selectionReason = "Consolidación saludable sobre media móvil de 50 sesiones con flujo de caja sólido.",
            liquidityNote = "Spread mínimo (0.01%). Adecuado para horizonte de varios días.",
            sparkline = listOf(435.0, 437.2, 436.5, 438.9, 439.1, 440.8, 441.5, 442.0, 442.60),
            updatedAt = "Simulación · 01 Ene 2027",
            volatilityAnnualPct = 21.4,
            sector = "Software / Cloud",
            peRatio = "34.1x",
            dividendYield = "0.75%",
            marketCap = "3.29T"
        ),
        MarketAsset(
            symbol = "SPY",
            name = "SPDR S&P 500",
            category = AssetCategory.ETF,
            price = 605.80,
            changePct = 0.72,
            volumeDisplay = "61.5M",
            supportLevel = 594.00,
            resistanceLevel = 612.00,
            opportunityScore = 76,
            convictionLabel = "Referencia",
            selectionReason = "Índice de referencia base para comparar si las estrategias activas superan a mantener el mercado.",
            liquidityNote = "ETF más líquido del mundo.",
            sparkline = listOf(599.2, 600.1, 601.4, 600.8, 602.5, 603.1, 604.2, 605.0, 605.80),
            updatedAt = "Simulación · 01 Ene 2027",
            volatilityAnnualPct = 14.2,
            sector = "Índice Amplio",
            peRatio = "23.8x",
            dividendYield = "1.24%",
            marketCap = "620B"
        ),
        MarketAsset(
            symbol = "QQQ",
            name = "Invesco Nasdaq 100",
            category = AssetCategory.ETF,
            price = 528.15,
            changePct = 1.18,
            volumeDisplay = "35.4M",
            supportLevel = 515.00,
            resistanceLevel = 538.00,
            opportunityScore = 79,
            convictionLabel = "Referencia",
            selectionReason = "Referencia sectorial tecnológica para evaluar alfa neto frente a exposición pasiva.",
            liquidityNote = "Spread muy reducido.",
            sparkline = listOf(518.5, 520.2, 519.8, 522.4, 524.0, 523.1, 525.8, 526.9, 528.15),
            updatedAt = "Simulación · 01 Ene 2027",
            volatilityAnnualPct = 19.8,
            sector = "Índice Tecnológico",
            peRatio = "29.2x",
            dividendYield = "0.58%",
            marketCap = "325B"
        ),
        MarketAsset(
            symbol = "BTC",
            name = "Bitcoin",
            category = AssetCategory.CRYPTO,
            price = 104250.0,
            changePct = 1.89,
            volumeDisplay = "245K BTC",
            supportLevel = 99800.0,
            resistanceLevel = 108500.0,
            opportunityScore = 90,
            convictionLabel = "Medio",
            selectionReason = "Mercado 24/7 con corte 00:00 UTC. Ruptura de rango semanal; requiere control estricto de volatilidad.",
            liquidityNote = "Solo spot simulado, sin apalancamiento.",
            sparkline = listOf(99900.0, 100800.0, 100400.0, 101900.0, 102600.0, 102100.0, 103400.0, 103900.0, 104250.0),
            updatedAt = "Simulación 24/7 · UTC",
            volatilityAnnualPct = 54.0,
            sector = "Activo Digital Spot",
            marketCap = "2.06T"
        ),
        MarketAsset(
            symbol = "ETH",
            name = "Ethereum",
            category = AssetCategory.CRYPTO,
            price = 3840.25,
            changePct = 1.42,
            volumeDisplay = "1.8M ETH",
            supportLevel = 3680.0,
            resistanceLevel = 4020.0,
            opportunityScore = 81,
            convictionLabel = "Medio",
            selectionReason = "Seguimiento de actividad en cadena y comisiones de red; correlación elevada con BTC.",
            liquidityNote = "Solo spot simulado. Riesgo correlacionado alto con BTC.",
            sparkline = listOf(3720.0, 3745.0, 3730.0, 3765.0, 3790.0, 3780.0, 3810.0, 3825.0, 3840.25),
            updatedAt = "Simulación 24/7 · UTC",
            volatilityAnnualPct = 62.0,
            sector = "Smart Contracts Spot",
            marketCap = "462B"
        ),
        MarketAsset(
            symbol = "SOL",
            name = "Solana",
            category = AssetCategory.CRYPTO,
            price = 218.60,
            changePct = -1.15,
            volumeDisplay = "14.6M SOL",
            supportLevel = 205.0,
            resistanceLevel = 232.0,
            opportunityScore = 71,
            convictionLabel = "Bajo",
            selectionReason = "Alta beta y retroceso intradía. Se vigila estabilidad de volumen antes de simular entradas.",
            liquidityNote = "Mayor deslizamiento potencial en ventanas de baja liquidez.",
            sparkline = listOf(226.0, 224.8, 225.5, 222.9, 221.0, 222.1, 220.4, 219.2, 218.60),
            updatedAt = "Simulación 24/7 · UTC",
            volatilityAnnualPct = 78.5,
            sector = "Capa 1 Spot",
            marketCap = "104B"
        )
    )

    val newsItems = listOf(
        NewsItem(
            id = "n1",
            assetSymbol = "NVDA",
            source = "Reuters",
            publishedAgo = "hace 5 min",
            eventDate = "01 Ene 2027",
            title = "NVIDIA impulsa el mercado con nueva generación de chips para centros de datos",
            summary = "Comunicado oficial confirma disponibilidad comercial para el primer trimestre con guía de márgenes estables.",
            polarity = SentimentPolarity.POSITIVE,
            tier = SourceTier.OFFICIAL,
            isVerifiedFact = true,
            sourceUrl = "https://www.reuters.com"
        ),
        NewsItem(
            id = "n2",
            assetSymbol = "NVDA",
            source = "Bloomberg",
            publishedAgo = "hace 12 min",
            eventDate = "01 Ene 2027",
            title = "El sector semiconductores lidera la apertura ante mayor demanda empresarial",
            summary = "Analistas institucionales destacan mejora en cartera de pedidos, aunque advierten sobre múltiplos exigentes.",
            polarity = SentimentPolarity.POSITIVE,
            tier = SourceTier.MEDIA,
            isVerifiedFact = true,
            sourceUrl = "https://www.bloomberg.com"
        ),
        NewsItem(
            id = "n3",
            assetSymbol = "NVDA",
            source = "CNBC",
            publishedAgo = "hace 20 min",
            eventDate = "31 Dic 2026",
            title = "Evaluación regulatoria sobre exportaciones de hardware de alto rendimiento",
            summary = "Factores regulatorios podrían introducir volatilidad temporal. El agente Muro solicita vigilar el informe oficial.",
            polarity = SentimentPolarity.NEUTRAL,
            tier = SourceTier.REGULATORY,
            isVerifiedFact = false,
            sourceUrl = "https://www.cnbc.com"
        ),
        NewsItem(
            id = "n4",
            assetSymbol = "TSLA",
            source = "Investor Relations",
            publishedAgo = "hace 42 min",
            eventDate = "01 Ene 2027",
            title = "Calendario confirmado para reporte trimestral de entregas y márgenes",
            summary = "El evento histórico suele provocar gaps superiores al 4 % en la apertura posterior.",
            polarity = SentimentPolarity.NEUTRAL,
            tier = SourceTier.OFFICIAL,
            isVerifiedFact = true,
            sourceUrl = "https://ir.tesla.com"
        ),
        NewsItem(
            id = "n5",
            assetSymbol = "BTC",
            source = "Análisis On-Chain",
            publishedAgo = "hace 18 min",
            eventDate = "01 Ene 2027",
            title = "Flujos netos en exchanges spot muestran menor presión vendedora semanal",
            summary = "Señal de contexto de mercado; no constituye garantía de dirección ni sustituye gestión de riesgo.",
            polarity = SentimentPolarity.POSITIVE,
            tier = SourceTier.COMMUNITY,
            isVerifiedFact = false,
            sourceUrl = "https://bitcoin.org"
        ),
        NewsItem(
            id = "n6",
            assetSymbol = "AAPL",
            source = "SEC Filing",
            publishedAgo = "hace 2 h",
            eventDate = "30 Dic 2026",
            title = "Presentación trimestral destaca crecimiento estable en división de servicios",
            summary = "Márgenes brutos resilientes y generación sostenida de flujo de caja libre.",
            polarity = SentimentPolarity.POSITIVE,
            tier = SourceTier.REGULATORY,
            isVerifiedFact = true,
            sourceUrl = "https://www.sec.gov"
        )
    )

    val radarProjects = listOf(
        RadarProject(
            id = "r1",
            name = "Protocolo Orion L2",
            symbol = "ORN",
            category = "Infraestructura / Red",
            launchDate = "Sin confirmar",
            verdict = DecisionVerdict.WATCH,
            auditStatus = "Auditoría preliminar publicada (no garantiza seguridad)",
            liquidityStatus = "Sin mercado secundario líquido aún",
            contractAddress = "No publicado oficialmente",
            warnings = listOf(
                "Desbloqueo del 18 % de tokens del equipo en el mes 6.",
                "Permisos de actualización de contrato bajo multisig 2/3."
            ),
            missingData = listOf(
                "Dirección verificada del contrato final",
                "Distribución detallada de tesorería",
                "Fecha oficial de lanzamiento en exchange regulado"
            )
        ),
        RadarProject(
            id = "r2",
            name = "NovaYield Token",
            symbol = "NVY",
            category = "DeFi",
            launchDate = "Sin confirmar",
            verdict = DecisionVerdict.DISCARD,
            auditStatus = "Sin auditoría verificable",
            liquidityStatus = "Muy baja profundidad estimada",
            contractAddress = "Pendiente de verificación",
            warnings = listOf(
                "Promesas de rentabilidad fija incompatibles con riesgo de mercado.",
                "Equipo anónimo sin historial técnico comprobable."
            ),
            missingData = listOf(
                "Informe de auditoría independiente",
                "Prueba de liquidez bloqueada",
                "Marco legal"
            )
        ),
        RadarProject(
            id = "r3",
            name = "Helios Compute Network",
            symbol = "HCN",
            category = "Cómputo distribuido",
            launchDate = "Q2 2027 (anuncio oficial)",
            verdict = DecisionVerdict.WATCH,
            auditStatus = "En revisión por firma externa",
            liquidityStatus = "Solo fase testnet educativa",
            contractAddress = "Testnet únicamente",
            warnings = listOf(
                "Modelo económico aún en borrador.",
                "Alta dependencia de subsidios iniciales."
            ),
            missingData = listOf(
                "Métricas independientes de uso real",
                "Calendario definitivo de emisión"
            )
        )
    )

    val initialPositions = listOf(
        PaperPositionEntity(
            symbol = "NVDA",
            name = "NVIDIA",
            segment = MarketSegment.STOCKS.name,
            quantity = 10.0,
            avgEntryPrice = 145.39,
            stopLossPrice = 142.48,
            takeProfitPrice = 159.93
        )
    )

    val initialPredictions = listOf(
        PredictionRecordEntity(
            symbol = "NVDA",
            segment = MarketSegment.STOCKS.name,
            horizonLabel = "5 días",
            predictedChangePct = 10.0,
            actualChangePct = 11.2,
            referencePrice = 133.77,
            verdict = "Acertada",
            outcomeStatus = "HIT",
            sourcesSummary = "Comunicado oficial + ruptura volumen 1.4x",
            modelVersion = "Reglas v2.0 + Demostración"
        ),
        PredictionRecordEntity(
            symbol = "TSLA",
            segment = MarketSegment.STOCKS.name,
            horizonLabel = "5 días",
            predictedChangePct = -2.0,
            actualChangePct = -3.1,
            referencePrice = 411.15,
            verdict = "Acertada",
            outcomeStatus = "HIT",
            sourcesSummary = "Volatilidad previa a entregas + presión soporte",
            modelVersion = "Reglas v2.0 + Demostración"
        ),
        PredictionRecordEntity(
            symbol = "AAPL",
            segment = MarketSegment.STOCKS.name,
            horizonLabel = "5 días",
            predictedChangePct = 8.0,
            actualChangePct = 7.5,
            referencePrice = 188.99,
            verdict = "Parcial",
            outcomeStatus = "PARTIAL",
            sourcesSummary = "Informe SEC servicios + tendencia EMA20",
            modelVersion = "Reglas v2.0 + Demostración"
        ),
        PredictionRecordEntity(
            symbol = "BTC",
            segment = MarketSegment.CRYPTO.name,
            horizonLabel = "5 días",
            predictedChangePct = 6.0,
            actualChangePct = null,
            referencePrice = 104250.0,
            verdict = "En curso",
            outcomeStatus = "PENDING",
            sourcesSummary = "Datos 24/7 UTC + correlación spot",
            modelVersion = "Reglas v2.0 + Demostración"
        ),
        PredictionRecordEntity(
            symbol = "SOL",
            segment = MarketSegment.CRYPTO.name,
            horizonLabel = "3 días",
            predictedChangePct = 4.5,
            actualChangePct = -1.2,
            referencePrice = 221.25,
            verdict = "Descartada",
            outcomeStatus = "DISCARDED",
            sourcesSummary = "Filtro de volatilidad excedido por el motor de riesgo",
            modelVersion = "Motor de riesgo v2.0"
        )
    )

    val initialRiskLogs = listOf(
        RiskAuditEntity(
            symbol = "SOL",
            action = "BLOCKED",
            reason = "Volatilidad anualizada (78.5%) supera umbral máximo para posición nueva."
        ),
        RiskAuditEntity(
            symbol = "NVDA",
            action = "APPROVED",
            reason = "Simulación aprobada: riesgo 1.9% <= límite 2.0%, liquidez verificada."
        )
    )

    val initialWatchlist = listOf(
        WatchlistEntity(symbol = "NVDA", alertPriceTarget = 152.0, alertNote = "Vigilar ruptura de resistencia"),
        WatchlistEntity(symbol = "TSLA", alertPriceTarget = 385.0, alertNote = "Soporte clave pre-reporte"),
        WatchlistEntity(symbol = "BTC", alertPriceTarget = 108500.0, alertNote = "Corte diario 00:00 UTC")
    )

    fun generateCandles(asset: MarketAsset, timeframe: Timeframe): List<CandlePoint> {
        val count = timeframe.candleCount
        val seedOffset = asset.symbol.hashCode().toDouble() % 7.0
        val amplitude = when (timeframe) {
            Timeframe.D1 -> asset.price * 0.006
            Timeframe.W1 -> asset.price * 0.015
            Timeframe.M1 -> asset.price * 0.025
            Timeframe.M3 -> asset.price * 0.04
            Timeframe.Y1 -> asset.price * 0.07
        }
        val trendStart = if (asset.changePct >= 0) asset.price * 0.945 else asset.price * 1.045
        val points = mutableListOf<CandlePoint>()
        var prevClose = trendStart

        for (i in 0 until count) {
            val progress = i.toDouble() / (count - 1).coerceAtLeast(1)
            val target = trendStart + (asset.price - trendStart) * progress
            val wave = sin(i * 0.72 + seedOffset) * amplitude * 0.85
            val micro = sin(i * 1.91 - seedOffset) * amplitude * 0.45
            val open = prevClose
            val close = if (i == count - 1) asset.price else (target + wave + micro).coerceAtLeast(asset.price * 0.6)
            val bodyHigh = maxOf(open, close)
            val bodyLow = minOf(open, close)
            val wickUp = abs(sin(i * 2.3 + seedOffset)) * amplitude * 0.55
            val wickDown = abs(sin(i * 1.4 - seedOffset)) * amplitude * 0.50
            val high = bodyHigh + wickUp
            val low = (bodyLow - wickDown).coerceAtLeast(bodyLow * 0.92)
            val vol = 100.0 + abs(sin(i * 1.1 + seedOffset)) * 180.0
            points.add(
                CandlePoint(
                    label = when (timeframe) {
                        Timeframe.D1 -> "${(i % 24)}h"
                        Timeframe.W1 -> "D${i + 1}"
                        else -> "${i + 1}"
                    },
                    open = open,
                    high = high,
                    low = low,
                    close = close,
                    volume = vol
                )
            )
            prevClose = close
        }
        return points
    }

    fun assetBySymbol(symbol: String): MarketAsset =
        assets.firstOrNull { it.symbol.equals(symbol, ignoreCase = true) } ?: assets.first()
}
