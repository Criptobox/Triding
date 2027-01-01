package com.example.navigation

object NavRoutes {
    const val DASHBOARD = "dashboard"
    const val EXPLORER = "explorer"
    const val COUNCIL = "council"
    const val SIMULATOR = "simulator"
    const val SETTINGS = "settings"

    const val OPPORTUNITIES = "opportunities"
    const val ASSET_DETAIL = "asset_detail/{symbol}"
    const val NEWS = "news"
    const val SCENARIOS = "scenarios"
    const val RISK = "risk"
    const val PAPER_TRADING = "paper_trading"
    const val HISTORY = "history"
    const val RADAR = "radar"
    const val OPTIONS_SIM = "options_sim"

    fun assetDetail(symbol: String) = "asset_detail/$symbol"
}
