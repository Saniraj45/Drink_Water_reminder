package com.example

import com.example.data.WaterSettings
import com.example.reminder.ReminderScheduler
import com.example.reminder.WaterRingtoneGenerator
import com.example.widget.WaterWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant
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
}
