package com.example.data.ai

import com.example.data.model.AgentId
import com.example.data.model.AgentOpinion
import com.example.data.model.CouncilReport
import com.example.data.model.DecisionVerdict
import com.example.data.model.MarketAsset
import com.example.data.model.NewsItem
import com.example.domain.QuantEngine
import kotlinx.coroutines.delay

/**
 * Single abstraction boundary for multi-agent AI analysis.
 * When Firebase AI Logic is enabled in the future, swap PlaceholderAgentAiRepository
 * for a Firebase.ai-backed implementation without changing ViewModel or UI code.
 */
interface AgentAiRepository {
    suspend fun analyzeCouncil(
        asset: MarketAsset,
        news: List<NewsItem>,
        noOpportunityMode: Boolean
    ): CouncilReport
}

/**
 * Local demonstration implementation used when Firebase setup is declined.
 * Returns clearly labeled sample analyses derived from local asset metrics and seed news.
 */
class PlaceholderAgentAiRepository : AgentAiRepository {

    override suspend fun analyzeCouncil(
        asset: MarketAsset,
        news: List<NewsItem>,
        noOpportunityMode: Boolean
    ): CouncilReport {
        val relevantNews = news.filter { it.assetSymbol.equals(asset.symbol, ignoreCase = true) }
        val breakeven = QuantEngine.randomWalkBreakevenPct(10.0, 2.0)

        if (noOpportunityMode) {
            return CouncilReport(
                assetSymbol = asset.symbol,
                generatedAt = "Ejemplo local · Demostración",
                verdict = DecisionVerdict.NO_OPPORTUNITY,
                coordinatorConclusion = "Hoy no hay nada recomendable para operar en ${asset.symbol}. La relación riesgo/recompensa neta no compensa los costes y la incertidumbre actual.",
                contradictions = listOf(
                    "Los catalizadores carecen de confirmación oficial reciente.",
                    "Mantener liquidez ficticia evita sobreoperar."
                ),
                opinions = listOf(
                    AgentOpinion(
                        agentId = AgentId.N,
                        headline = "Sin catalizadores verificados",
                        summary = "No se detectan comunicados oficiales nuevos con impacto asimétrico.",
                        keyPoints = listOf("Filtro de fuentes priorizado", "Sin rumores aceptados"),
                        invalidationCondition = "Comunicado oficial o reporte trimestral confirmado.",
                        confidenceLabel = "Ejemplo local",
                        isBullish = null
                    ),
                    AgentOpinion(
                        agentId = AgentId.A,
                        headline = "Volatilidad sin ventaja clara",
                        summary = "Un ratio +10%/-2% exige acertar >${String.format(java.util.Locale.US, "%.1f", breakeven)}% incluso sin costes.",
                        keyPoints = listOf("Volatilidad anual: ${asset.volatilityAnnualPct}%", "Costes erosionan ventaja marginal"),
                        invalidationCondition = "Ruptura confirmada con volumen superior a 1.5x media.",
                        confidenceLabel = "Ejemplo local",
                        isBullish = false
                    ),
                    AgentOpinion(
                        agentId = AgentId.M,
                        headline = "Presión de riesgo activa",
                        summary = "Se recomienda no abrir exposición nueva sin confirmación de soporte.",
                        keyPoints = listOf("Soporte: \$${String.format(java.util.Locale.US, "%.2f", asset.supportLevel)}", "Riesgo de gap adverso"),
                        invalidationCondition = "Compresión de volatilidad y cierre firme sobre resistencia.",
                        confidenceLabel = "Ejemplo local",
                        isBullish = false
                    ),
                    AgentOpinion(
                        agentId = AgentId.E,
                        headline = "Esperar mejor punto",
                        summary = "La mejor decisión operativa hoy es permanecer en observación.",
                        keyPoints = listOf("Estado: Vigilar", "Capital preservado"),
                        invalidationCondition = "Validación de escenario alcista con fuentes oficiales.",
                        confidenceLabel = "Ejemplo local",
                        isBullish = null
                    )
                ),
                requiresFirebaseNotice = true,
                changeMindTrigger = "Publicación oficial verificada + ruptura con volumen y spread normalizado."
            )
        }

        val isPositive = asset.changePct >= 0
        val verdict = when {
            asset.volatilityAnnualPct > 70 -> DecisionVerdict.DISCARD
            asset.opportunityScore >= 90 && isPositive -> DecisionVerdict.WATCH
            asset.opportunityScore >= 85 -> DecisionVerdict.WATCH
            else -> DecisionVerdict.NO_OPPORTUNITY
        }

        return CouncilReport(
            assetSymbol = asset.symbol,
            generatedAt = "Ejemplo local · Demostración",
            verdict = verdict,
            coordinatorConclusion = if (verdict == DecisionVerdict.DISCARD) {
                "Descartar entrada simulada en ${asset.symbol}: volatilidad elevada (${asset.volatilityAnnualPct}%) y riesgo superior al perfil configurado."
            } else {
                "Esperar confirmación antes de simular entrada en ${asset.symbol}. Existe interés alcista respaldado por contexto, pero el agente Muro señala riesgos regulatorios y valoración exigente."
            },
            contradictions = listOf(
                "Estela (Alcista) destaca fuerza sectorial y defensa de \$${String.format(java.util.Locale.US, "%.2f", asset.supportLevel)}, mientras Muro (Bajista) alerta sobre volatilidad y múltiplos altos.",
                "Sin calibración de 250 operaciones independientes, las probabilidades son solo orientativas."
            ),
            opinions = listOf(
                AgentOpinion(
                    agentId = AgentId.N,
                    headline = "Noticias (${relevantNews.size} fuentes locales)",
                    summary = relevantNews.firstOrNull()?.title
                        ?: "Seguimiento continuo de comunicados oficiales y fuentes primarias para ${asset.name}.",
                    keyPoints = listOf(
                        "${relevantNews.count { it.isVerifiedFact }} hecho(s) etiquetado(s) como verificado",
                        "Rumores separados de comunicados oficiales"
                    ),
                    invalidationCondition = "Desmentido oficial o cambio en calendario de resultados.",
                    confidenceLabel = "Ejemplo local",
                    isBullish = if (isPositive) true else null
                ),
                AgentOpinion(
                    agentId = AgentId.E,
                    headline = "Tesis Alcista (E)",
                    summary = "Crecimiento fuerte del sector ${asset.sector} y defensa técnica del soporte en \$${String.format(java.util.Locale.US, "%.2f", asset.supportLevel)}.",
                    keyPoints = listOf(
                        "Objetivo de vigilancia cerca de resistencia \$${String.format(java.util.Locale.US, "%.2f", asset.resistanceLevel)}",
                        "Liquidez reportada: ${asset.liquidityNote}"
                    ),
                    invalidationCondition = "Cierre diario bajo soporte clave con volumen creciente.",
                    confidenceLabel = "Ejemplo local",
                    isBullish = true
                ),
                AgentOpinion(
                    agentId = AgentId.M,
                    headline = "Tesis Bajista (M)",
                    summary = "Riesgos regulatorios, sensibilidad a tasas y posibilidad de toma de beneficios brusca.",
                    keyPoints = listOf(
                        "Volatilidad anualizada estimada: ${asset.volatilityAnnualPct}%",
                        "Stop loss no garantiza ejecución exacta ante gaps"
                    ),
                    invalidationCondition = "Publicación regulatoria favorable y caída sostenida de volatilidad.",
                    confidenceLabel = "Ejemplo local",
                    isBullish = false
                ),
                AgentOpinion(
                    agentId = AgentId.A,
                    headline = "Análisis Cuantitativo (A)",
                    summary = "Relación +10%/-2% (5:1) requiere >${String.format(java.util.Locale.US, "%.1f", breakeven)}% de acierto en paseo aleatorio puro antes de comisiones.",
                    keyPoints = listOf(
                        "Puntuación de escáner: ${asset.opportunityScore}/100 (${asset.convictionLabel})",
                        "Requiere >= 250 operaciones independientes para validar ventaja"
                    ),
                    invalidationCondition = "Expectativa neta <= 0 en pruebas fuera de muestra.",
                    confidenceLabel = "Cálculo en código",
                    isBullish = if (isPositive) true else false
                )
            ),
            requiresFirebaseNotice = true,
            changeMindTrigger = "Confirmación de cierre sobre \$${String.format(java.util.Locale.US, "%.2f", asset.resistanceLevel)} con volumen > 1.3x y sin alertas regulatorias nuevas."
        )
    }
}
