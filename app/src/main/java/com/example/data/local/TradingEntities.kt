package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "paper_positions")
data class PaperPositionEntity(
    @PrimaryKey val symbol: String,
    val name: String,
    val segment: String, // STOCKS or CRYPTO
    val quantity: Double,
    val avgEntryPrice: Double,
    val stopLossPrice: Double,
    val takeProfitPrice: Double,
    val openedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "paper_orders")
data class PaperOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val idempotencyKey: String,
    val symbol: String,
    val segment: String,
    val side: String, // BUY or SELL
    val status: String, // FILLED_SIM, REJECTED_RISK, OPEN_PENDING
    val quantity: Double,
    val requestedPrice: Double,
    val executedPrice: Double,
    val feesPaid: Double,
    val stopLossPrice: Double,
    val takeProfitPrice: Double,
    val origin: String, // MANUAL or SYSTEM
    val note: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "prediction_records")
data class PredictionRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val segment: String,
    val horizonLabel: String,
    val predictedChangePct: Double,
    val actualChangePct: Double?,
    val referencePrice: Double,
    val verdict: String,
    val outcomeStatus: String, // HIT, MISS, PARTIAL, PENDING, DISCARDED
    val sourcesSummary: String,
    val modelVersion: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "risk_audit_log")
data class RiskAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val action: String, // APPROVED, BLOCKED, KILL_SWITCH
    val reason: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "watchlist")
data class WatchlistEntity(
    @PrimaryKey val symbol: String,
    val alertPriceTarget: Double? = null,
    val alertNote: String = "",
    val addedAtMillis: Long = System.currentTimeMillis()
)
