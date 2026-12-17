package com.example

import com.example.data.CalendarStatsCalculator
import com.example.data.RingtoneMode
import com.example.data.VolumeUnit
import com.example.data.WaterSettings
import com.example.reminder.ReminderScheduler
import com.example.reminder.WaterRingtoneGenerator
import com.example.ui.formatVolume
import com.example.widget.WaterWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderSchedulerTest {

    private val zone = ZoneId.of("UTC")

    @Test
    fun `disabled reminders return null trigger`() {
        val now = ZonedDateTime.of(2026, 12, 17, 10, 0, 0, 0, zone)
        val settings = WaterSettings(remindersEnabled = false)

        val trigger = ReminderScheduler.computeNextReminderTriggerMillis(now, settings)

        assertNull(trigger)
    }

    @Test
    fun `before active window schedules at start time today`() {
        val now = ZonedDateTime.of(2026, 12, 17, 5, 30, 0, 0, zone)
        val settings = WaterSettings(startHour = 7, startMinute = 0, endHour = 22, endMinute = 0)

        val trigger = ReminderScheduler.computeNextReminderTriggerMillis(now, settings)
        val expected = ZonedDateTime.of(2026, 12, 17, 7, 0, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals(expected, trigger)
    }

    @Test
    fun `inside active window adds interval minutes`() {
        val now = ZonedDateTime.of(2026, 12, 17, 14, 15, 0, 0, zone)
        val settings = WaterSettings(intervalMinutes = 60, startHour = 7, endHour = 22)

        val trigger = ReminderScheduler.computeNextReminderTriggerMillis(now, settings)
        val expected = ZonedDateTime.of(2026, 12, 17, 15, 15, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals(expected, trigger)
    }

    @Test
    fun `past end time schedules start time tomorrow`() {
        val now = ZonedDateTime.of(2026, 12, 17, 21, 30, 0, 0, zone)
        val settings = WaterSettings(intervalMinutes = 60, startHour = 7, endHour = 22)

        val trigger = ReminderScheduler.computeNextReminderTriggerMillis(now, settings)
        val expected = ZonedDateTime.of(2026, 12, 18, 7, 0, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals(expected, trigger)
    }

    @Test
    fun `widget liter formatter omits trailing zeros cleanly`() {
        assertEquals("0 L", WaterWidget.formatLiters(0))
        assertEquals("0.25 L", WaterWidget.formatLiters(250))
        assertEquals("2.5 L", WaterWidget.formatLiters(2500))
        assertEquals("5 L", WaterWidget.formatLiters(5000))
    }

    @Test
    fun `debug 1 minute interval schedules exactly 60 seconds later`() {
        val now = ZonedDateTime.of(2026, 12, 17, 12, 0, 0, 0, zone)
        val settings = WaterSettings(intervalMinutes = 1, startHour = 7, endHour = 22)

        val trigger = ReminderScheduler.computeNextReminderTriggerMillis(now, settings)!!
        val deltaMillis = trigger - Instant.from(now).toEpochMilli()

        assertEquals(60_000L, deltaMillis)
    }

    @Test
    fun `chime wav generator produces valid readable wav and combines with voice`() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "hydrodrop_test_${System.nanoTime()}")
        tempDir.mkdirs()
        try {
            val chimeFile = File(tempDir, "chime.wav")
            val combinedFile = File(tempDir, "combined.wav")

            WaterRingtoneGenerator.generateChimeWav(chimeFile)
            val parsedChime = WaterRingtoneGenerator.readWavFile(chimeFile)
            assertTrue(parsedChime != null && parsedChime.pcmSamples.isNotEmpty())

            val combinedOk = WaterRingtoneGenerator.buildCombinedRingtone(chimeFile, combinedFile)
            assertTrue(combinedOk)

            val parsedCombined = WaterRingtoneGenerator.readWavFile(combinedFile)
            assertTrue(parsedCombined != null && parsedCombined.pcmSamples.size > parsedChime!!.pcmSamples.size)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `15 minute reminder interval schedules exactly 15 minutes later`() {
        val now = ZonedDateTime.of(2026, 12, 17, 10, 0, 0, 0, zone)
        val settings = WaterSettings(intervalMinutes = 15, startHour = 7, endHour = 22)

        val trigger = ReminderScheduler.computeNextReminderTriggerMillis(now, settings)!!
        val deltaMillis = trigger - Instant.from(now).toEpochMilli()

        assertEquals(15 * 60_000L, deltaMillis)
    }

    @Test
    fun `calendar calculator aggregates monthly yearly and streak stats accurately`() {
        val totals = mapOf(
            LocalDate.of(2026, 12, 17) to 5250,
            LocalDate.of(2026, 12, 16) to 5000,
            LocalDate.of(2026, 12, 15) to 3500,
            LocalDate.of(2026, 11, 20) to 5500,
            LocalDate.of(2025, 12, 10) to 5000,
        )

        val months2026 = CalendarStatsCalculator.buildMonthSummariesForYear(2026, totals, goalMl = 5000)
        assertEquals(12, months2026.size)
        val dec2026 = months2026[11]
        assertEquals(13750, dec2026.totalMl)
        assertEquals(3, dec2026.activeDays)
        assertEquals(2, dec2026.daysGoalMet)
        assertEquals(4583, dec2026.averageDailyMl)

        val years = CalendarStatsCalculator.buildYearSummaries(totals, goalMl = 5000, currentYear = 2026)
        assertEquals(listOf(2026, 2025), years.map { it.year })
        assertEquals(19250, years[0].totalMl)
        assertEquals(3, years[0].daysGoalMet)
        assertEquals(5000, years[1].totalMl)

        val streak = CalendarStatsCalculator.computeCurrentStreak(
            dailyTotals = totals,
            goalMl = 5000,
            today = LocalDate.of(2026, 12, 17),
        )
        assertEquals(2, streak)
    }

    @Test
    fun `ringtone mode preserves notification only and legacy system default`() {
        assertEquals(RingtoneMode.NOTIFICATION_ONLY, RingtoneMode.fromStored("NOTIFICATION_ONLY"))
        assertEquals(RingtoneMode.NOTIFICATION_ONLY, RingtoneMode.fromStored("SYSTEM_DEFAULT"))
        assertEquals(RingtoneMode.SILENT_NOTIFICATION, RingtoneMode.fromStored("SILENT_NOTIFICATION"))
        assertEquals(RingtoneMode.NOTIFICATION_ONLY, RingtoneMode.fromStored(null))
    }

    @Test
    fun `reminder window allows slight inexact alarm delivery delay near end hour`() {
        val delayed = ZonedDateTime.of(2026, 12, 17, 22, 8, 0, 0, zone)
        val settings = WaterSettings(startHour = 7, endHour = 22)
        assertTrue(ReminderScheduler.isWithinReminderWindow(delayed, settings))
    }

    @Test
    fun `volume formatter supports ml and liters`() {
        assertEquals("2,500 ml", formatVolume(2500, VolumeUnit.MILLILITERS))
        assertEquals("2.5 L", formatVolume(2500, VolumeUnit.LITERS))
    }

    @Test
    fun `shouldFireReminder respects pauseWhenGoalReached setting`() {
        val now = ZonedDateTime.of(2026, 12, 17, 12, 0, 0, 0, zone)
        val pausedSettings = WaterSettings(
            dailyGoalMl = 5000,
            startHour = 7,
            endHour = 22,
            pauseWhenGoalReached = true,
        )
        val unpausedSettings = pausedSettings.copy(pauseWhenGoalReached = false)

        assertTrue(ReminderScheduler.shouldFireReminder(now, pausedSettings, todayMl = 4500))
        assertTrue(!ReminderScheduler.shouldFireReminder(now, pausedSettings, todayMl = 5000))
        assertTrue(ReminderScheduler.shouldFireReminder(now, unpausedSettings, todayMl = 5500))
    }

    @Test
    fun `debug 1 minute test fires even outside active hours`() {
        val lateNight = ZonedDateTime.of(2026, 12, 17, 22, 45, 0, 0, zone)
        val settings = WaterSettings(
            intervalMinutes = 1,
            startHour = 8,
            endHour = 12,
        )

        val trigger = ReminderScheduler.computeNextReminderTriggerMillis(lateNight, settings)!!
        val deltaMillis = trigger - Instant.from(lateNight).toEpochMilli()

        assertEquals(60_000L, deltaMillis)
        assertTrue(ReminderScheduler.shouldFireReminder(lateNight, settings, todayMl = 0))
    }
}
