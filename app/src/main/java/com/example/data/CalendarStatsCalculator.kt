package com.example.data

import java.time.LocalDate
import java.time.YearMonth

object CalendarStatsCalculator {

    fun buildMonthSummariesForYear(
        year: Int,
        dailyTotals: Map<LocalDate, Int>,
        goalMl: Int,
    ): List<MonthSummary> {
        val safeGoal = goalMl.coerceAtLeast(1)
        return (1..12).map { month ->
            val ym = YearMonth.of(year, month)
            val entriesInMonth = dailyTotals.filterKeys { date ->
                date.year == year && date.monthValue == month && (dailyTotals[date] ?: 0) > 0
            }
            val totalMl = entriesInMonth.values.sum()
            val activeDays = entriesInMonth.size
            val daysGoalMet = entriesInMonth.count { (_, amount) -> amount >= safeGoal }
            val averageDailyMl = if (activeDays > 0) totalMl / activeDays else 0

            MonthSummary(
                yearMonth = ym,
                totalMl = totalMl,
                averageDailyMl = averageDailyMl,
                daysGoalMet = daysGoalMet,
                activeDays = activeDays,
                totalDaysInMonth = ym.lengthOfMonth(),
                goalMl = safeGoal,
            )
        }
    }

    fun buildYearSummaries(
        dailyTotals: Map<LocalDate, Int>,
        goalMl: Int,
        currentYear: Int = LocalDate.now().year,
    ): List<YearSummary> {
        val safeGoal = goalMl.coerceAtLeast(1)
        val years = (dailyTotals.keys.map { it.year } + currentYear)
            .distinct()
            .sortedDescending()

        return years.map { year ->
            val months = buildMonthSummariesForYear(year, dailyTotals, safeGoal)
            val totalMl = months.sumOf { it.totalMl }
            val activeDays = months.sumOf { it.activeDays }
            val daysGoalMet = months.sumOf { it.daysGoalMet }
            val averageDailyMl = if (activeDays > 0) totalMl / activeDays else 0

            YearSummary(
                year = year,
                totalMl = totalMl,
                averageDailyMl = averageDailyMl,
                daysGoalMet = daysGoalMet,
                activeDays = activeDays,
                months = months,
            )
        }
    }

    fun computeCurrentStreak(
        dailyTotals: Map<LocalDate, Int>,
        goalMl: Int,
        today: LocalDate = LocalDate.now(),
    ): Int {
        if (goalMl <= 0) return 0
        var streak = 0
        var cursor = if ((dailyTotals[today] ?: 0) >= goalMl) today else today.minusDays(1)
        while ((dailyTotals[cursor] ?: 0) >= goalMl) {
            streak += 1
            cursor = cursor.minusDays(1)
        }
        return streak
    }
}
