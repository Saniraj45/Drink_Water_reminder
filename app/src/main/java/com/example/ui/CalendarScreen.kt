package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CalendarStatsCalculator
import com.example.data.MonthSummary
import com.example.data.VolumeUnit
import com.example.data.WaterEntry
import com.example.data.YearSummary
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.SuccessTeal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class CalendarPeriod(val label: String) {
    DAILY("Daily"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    uiState: WaterUiState,
    selectedDate: LocalDate,
    selectedDateEntries: List<WaterEntry>,
    onSelectDate: (LocalDate) -> Unit,
    onAddWaterForDate: (Int, LocalDate) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var period by remember { mutableStateOf(CalendarPeriod.DAILY) }
    var visibleMonth by remember(selectedDate) { mutableStateOf(YearMonth.from(selectedDate)) }
    var selectedYear by remember { mutableIntStateOf(LocalDate.now().year) }

    val streak = remember(uiState.allDailyTotals, uiState.dailyGoalMl) {
        CalendarStatsCalculator.computeCurrentStreak(
            dailyTotals = uiState.allDailyTotals,
            goalMl = uiState.dailyGoalMl,
        )
    }

    val monthSummaries = remember(selectedYear, uiState.allDailyTotals, uiState.dailyGoalMl) {
        CalendarStatsCalculator.buildMonthSummariesForYear(
            year = selectedYear,
            dailyTotals = uiState.allDailyTotals,
            goalMl = uiState.dailyGoalMl,
        )
    }

    val yearSummaries = remember(uiState.allDailyTotals, uiState.dailyGoalMl) {
        CalendarStatsCalculator.buildYearSummaries(
            dailyTotals = uiState.allDailyTotals,
            goalMl = uiState.dailyGoalMl,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hydration Calendar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Track daily, monthly & yearly progress",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (streak > 0) SuccessMint else MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = if (streak > 0) "\uD83D\uDD25 $streak day streak" else "0 day streak",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (streak > 0) SuccessTeal else MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                CalendarPeriod.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = period == item,
                        onClick = { period = item },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = CalendarPeriod.entries.size,
                        ),
                        modifier = Modifier.testTag("calendar_tab_${item.name.lowercase()}"),
                    ) {
                        Text(item.label)
                    }
                }
            }

            when (period) {
                CalendarPeriod.DAILY -> {
                    DailyCalendarCard(
                        visibleMonth = visibleMonth,
                        selectedDate = selectedDate,
                        dailyTotals = uiState.allDailyTotals,
                        goalMl = uiState.dailyGoalMl,
                        onPreviousMonth = { visibleMonth = visibleMonth.minusMonths(1) },
                        onNextMonth = { visibleMonth = visibleMonth.plusMonths(1) },
                        onSelectDate = onSelectDate,
                    )

                    SelectedDayCard(
                        date = selectedDate,
                        totalMl = uiState.allDailyTotals[selectedDate] ?: 0,
                        goalMl = uiState.dailyGoalMl,
                        unit = uiState.settings.volumeUnit,
                        quickAddAmount = uiState.settings.quickAddPrimaryMl,
                        entries = selectedDateEntries,
                        onAddQuick = { onAddWaterForDate(uiState.settings.quickAddPrimaryMl, selectedDate) },
                        onDeleteEntry = onDeleteEntry,
                    )
                }

                CalendarPeriod.MONTHLY -> {
                    MonthlyCalendarView(
                        year = selectedYear,
                        months = monthSummaries,
                        unit = uiState.settings.volumeUnit,
                        onPreviousYear = { selectedYear -= 1 },
                        onNextYear = { selectedYear += 1 },
                        onSelectMonth = { ym ->
                            visibleMonth = ym
                            val targetDay = ym.atDay(1)
                            onSelectDate(targetDay)
                            period = CalendarPeriod.DAILY
                        },
                    )
                }

                CalendarPeriod.YEARLY -> {
                    YearlyCalendarView(
                        years = yearSummaries,
                        unit = uiState.settings.volumeUnit,
                        onSelectYear = { year ->
                            selectedYear = year
                            period = CalendarPeriod.MONTHLY
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DailyCalendarCard(
    visibleMonth: YearMonth,
    selectedDate: LocalDate,
    dailyTotals: Map<LocalDate, Int>,
    goalMl: Int,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
) {
    val today = LocalDate.now()
    val monthName = visibleMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
    val firstDayOfMonth = visibleMonth.atDay(1)
    // Sunday = 0 .. Saturday = 6
    val leadingEmptyCells = firstDayOfMonth.dayOfWeek.value % 7
    val daysInMonth = visibleMonth.lengthOfMonth()
    val totalCells = ((leadingEmptyCells + daysInMonth + 6) / 7) * 7

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                    )
                }
                Text(
                    text = "$monthName ${visibleMonth.year}",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onNextMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            for (weekStart in 0 until totalCells step 7) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (col in 0..6) {
                        val cellIndex = weekStart + col
                        val dayNum = cellIndex - leadingEmptyCells + 1
                        if (dayNum in 1..daysInMonth) {
                            val date = visibleMonth.atDay(dayNum)
                            val totalMl = dailyTotals[date] ?: 0
                            val goalMet = totalMl >= goalMl && goalMl > 0
                            val hasWater = totalMl > 0
                            val isSelected = date == selectedDate
                            val isToday = date == today

                            val bgColor = when {
                                goalMet -> SuccessMint
                                hasWater -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            }
                            val textColor = when {
                                goalMet -> SuccessTeal
                                hasWater -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Surface(
                                shape = CircleShape,
                                color = bgColor,
                                border = when {
                                    isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                    isToday -> BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                                    else -> null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .clickable { onSelectDate(date) },
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = "$dayNum",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = textColor,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    if (goalMet) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .background(SuccessTeal, CircleShape),
                                        )
                                    } else if (hasWater) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendDot(color = SuccessTeal, label = "Goal met")
                Spacer(modifier = Modifier.width(16.dp))
                LegendDot(color = MaterialTheme.colorScheme.primary, label = "Partial")
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SelectedDayCard(
    date: LocalDate,
    totalMl: Int,
    goalMl: Int,
    unit: VolumeUnit,
    quickAddAmount: Int,
    entries: List<WaterEntry>,
    onAddQuick: () -> Unit,
    onDeleteEntry: (Long) -> Unit,
) {
    val reached = totalMl >= goalMl && goalMl > 0
    val progress = if (goalMl <= 0) 0f else (totalMl.toFloat() / goalMl.toFloat()).coerceIn(0f, 1f)
    val dateTitle = date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()))
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (date == LocalDate.now()) "Today • $dateTitle" else dateTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${formatVolume(totalMl, unit)} / ${formatVolume(goalMl, unit)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (reached) SuccessTeal else MaterialTheme.colorScheme.primary,
                    )
                }

                if (reached) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SuccessMint,
                    ) {
                        Text(
                            text = "✅ Goal Met",
                            style = MaterialTheme.typography.labelLarge,
                            color = SuccessTeal,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (reached) SuccessTeal else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            if (!date.isAfter(LocalDate.now())) {
                FilledTonalButton(
                    onClick = onAddQuick,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Log +$quickAddAmount ml for this day",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (entries.isEmpty()) {
                Text(
                    text = "No water entries logged on this date.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                entries.forEach { entry ->
                    val timeLabel = Instant.ofEpochMilli(entry.timestampMillis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalTime()
                        .format(timeFormatter)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WaterDrop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = formatVolume(entry.amountMl, unit),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        IconButton(onClick = { onDeleteEntry(entry.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete entry",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyCalendarView(
    year: Int,
    months: List<MonthSummary>,
    unit: VolumeUnit,
    onPreviousYear: () -> Unit,
    onNextYear: () -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
) {
    val yearTotalMl = months.sumOf { it.totalMl }
    val yearDaysMet = months.sumOf { it.daysGoalMet }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPreviousYear) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous year",
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "$year Monthly Breakdown",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${formatLitersShort(yearTotalMl)} total • $yearDaysMet goal days",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onNextYear) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next year",
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            months.forEachIndexed { index, summary ->
                val monthName = summary.yearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
                val monthRatio = if (summary.totalDaysInMonth > 0) {
                    (summary.daysGoalMet.toFloat() / summary.totalDaysInMonth.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectMonth(summary.yearMonth) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = monthName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${formatLitersShort(summary.totalMl)} • ${summary.daysGoalMet}/${summary.totalDaysInMonth} ✅",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            color = if (summary.daysGoalMet > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { monthRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    if (summary.activeDays > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Daily avg: ${formatVolume(summary.averageDailyMl, unit)} (${summary.activeDays} active days)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (index < months.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                }
            }
        }
    }
}

@Composable
private fun YearlyCalendarView(
    years: List<YearSummary>,
    unit: VolumeUnit,
    onSelectYear: (Int) -> Unit,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        years.forEach { yearSummary ->
            val maxMonthMl = (yearSummary.months.maxOfOrNull { it.totalMl } ?: 1).coerceAtLeast(1)

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onSelectYear(yearSummary.year) },
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${yearSummary.year}",
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "${yearSummary.daysGoalMet} goal days ✅",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatMiniItem(
                            label = "Total Intake",
                            value = formatLitersShort(yearSummary.totalMl),
                        )
                        StatMiniItem(
                            label = "Daily Average",
                            value = formatVolume(yearSummary.averageDailyMl, unit),
                        )
                        StatMiniItem(
                            label = "Active Days",
                            value = "${yearSummary.activeDays}",
                        )
                    }

                    // 12-Month Mini Bar Chart
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(76.dp),
                    ) {
                        val barCount = 12
                        val spacing = 8.dp.toPx()
                        val barWidth = ((size.width - spacing * (barCount - 1)) / barCount).coerceAtLeast(4f)
                        yearSummary.months.forEachIndexed { idx, m ->
                            val x = idx * (barWidth + spacing)
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(x, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = CornerRadius(6f, 6f),
                            )
                            val ratio = (m.totalMl.toFloat() / maxMonthMl.toFloat()).coerceIn(0f, 1f)
                            if (ratio > 0f) {
                                val h = (size.height * ratio).coerceAtLeast(6f)
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(x, size.height - h),
                                    size = Size(barWidth, h),
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D").forEach { m ->
                            Text(
                                text = m,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniItem(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
