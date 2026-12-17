package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.YearMonth

@Entity(
    tableName = "water_entries",
    indices = [Index(value = ["dateKey"])],
)
data class WaterEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amountMl: Int,
    val dateKey: String = LocalDate.now().toString(),
    val timestampMillis: Long = System.currentTimeMillis(),
)

data class DailyTotal(
    val dateKey: String,
    val totalMl: Int,
)

data class DaySummary(
    val date: LocalDate,
    val totalMl: Int,
    val goalMl: Int,
) {
    val reachedGoal: Boolean
        get() = totalMl >= goalMl && goalMl > 0
}

data class MonthSummary(
    val yearMonth: YearMonth,
    val totalMl: Int,
    val averageDailyMl: Int,
    val daysGoalMet: Int,
    val activeDays: Int,
    val totalDaysInMonth: Int,
    val goalMl: Int,
)

data class YearSummary(
    val year: Int,
    val totalMl: Int,
    val averageDailyMl: Int,
    val daysGoalMet: Int,
    val activeDays: Int,
    val months: List<MonthSummary>,
)
