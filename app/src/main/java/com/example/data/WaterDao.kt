package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterDao {

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_entries WHERE dateKey = :dateKey")
    fun observeTotalForDate(dateKey: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_entries WHERE dateKey = :dateKey")
    suspend fun getTotalForDate(dateKey: String): Int

    @Query(
        "SELECT * FROM water_entries WHERE dateKey = :dateKey " +
            "ORDER BY timestampMillis DESC, id DESC"
    )
    fun observeEntriesForDate(dateKey: String): Flow<List<WaterEntry>>

    @Query(
        "SELECT * FROM water_entries WHERE dateKey = :dateKey " +
            "ORDER BY timestampMillis DESC, id DESC LIMIT 1"
    )
    fun observeLatestEntryForDate(dateKey: String): Flow<WaterEntry?>

    @Query(
        "SELECT * FROM water_entries WHERE dateKey = :dateKey " +
            "ORDER BY timestampMillis DESC, id DESC LIMIT 1"
    )
    suspend fun getLatestEntryForDate(dateKey: String): WaterEntry?

    @Query(
        "SELECT dateKey, COALESCE(SUM(amountMl), 0) AS totalMl " +
            "FROM water_entries WHERE dateKey >= :startDateKey GROUP BY dateKey"
    )
    fun observeDailyTotalsSince(startDateKey: String): Flow<List<DailyTotal>>

    @Query(
        "SELECT dateKey, COALESCE(SUM(amountMl), 0) AS totalMl " +
            "FROM water_entries GROUP BY dateKey ORDER BY dateKey DESC"
    )
    fun observeAllDailyTotals(): Flow<List<DailyTotal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: WaterEntry): Long

    @Query("DELETE FROM water_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Transaction
    suspend fun deleteLatestForDate(dateKey: String): WaterEntry? {
        val latest = getLatestEntryForDate(dateKey) ?: return null
        deleteById(latest.id)
        return latest
    }
}
