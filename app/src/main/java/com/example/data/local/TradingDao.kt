package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TradingDao {
    // Positions
    @Query("SELECT * FROM paper_positions ORDER BY openedAtMillis DESC")
    fun observePositions(): Flow<List<PaperPositionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPosition(position: PaperPositionEntity)

    @Query("DELETE FROM paper_positions WHERE symbol = :symbol")
    suspend fun deletePosition(symbol: String)

    // Orders
    @Query("SELECT * FROM paper_orders ORDER BY createdAtMillis DESC")
    fun observeOrders(): Flow<List<PaperOrderEntity>>

    @Query("SELECT COUNT(*) FROM paper_orders WHERE idempotencyKey = :key")
    suspend fun countOrdersByKey(key: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: PaperOrderEntity)

    // Predictions & History
    @Query("SELECT * FROM prediction_records ORDER BY createdAtMillis DESC")
    fun observePredictions(): Flow<List<PredictionRecordEntity>>

    @Query("SELECT COUNT(*) FROM prediction_records")
    suspend fun countPredictions(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrediction(record: PredictionRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPredictions(records: List<PredictionRecordEntity>)

    @Query("SELECT * FROM prediction_records WHERE symbol = :symbol AND outcomeStatus = 'PENDING' ORDER BY createdAtMillis DESC")
    suspend fun getPendingPredictionsForSymbol(symbol: String): List<PredictionRecordEntity>

    // Risk Audit Log
    @Query("SELECT * FROM risk_audit_log ORDER BY createdAtMillis DESC LIMIT 50")
    fun observeRiskLogs(): Flow<List<RiskAuditEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRiskLog(log: RiskAuditEntity)

    // Watchlist / Alerts
    @Query("SELECT * FROM watchlist ORDER BY addedAtMillis DESC")
    fun observeWatchlist(): Flow<List<WatchlistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchlist(item: WatchlistEntity)

    @Query("DELETE FROM watchlist WHERE symbol = :symbol")
    suspend fun removeWatchlist(symbol: String)
}
