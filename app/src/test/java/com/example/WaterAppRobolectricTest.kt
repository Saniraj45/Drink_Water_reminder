package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.HydroDatabase
import com.example.data.WaterEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WaterAppRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `room dao tracks daily totals separates midnight and supports undo`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, HydroDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.waterDao()

        val today = LocalDate.of(2026, 12, 17)
        val yesterday = today.minusDays(1)

        dao.insert(WaterEntry(amountMl = 5000, dateKey = yesterday.toString(), timestampMillis = 100L))
        dao.insert(WaterEntry(amountMl = 250, dateKey = today.toString(), timestampMillis = 200L))
        dao.insert(WaterEntry(amountMl = 500, dateKey = today.toString(), timestampMillis = 300L))

        assertEquals(750, dao.getTotalForDate(today.toString()))
        assertEquals(5000, dao.getTotalForDate(yesterday.toString()))

        val undone = dao.deleteLatestForDate(today.toString())
        assertEquals(500, undone?.amountMl)
        assertEquals(250, dao.getTotalForDate(today.toString()))

        val totals = dao.observeDailyTotalsSince(yesterday.toString()).first()
        assertEquals(2, totals.size)
        db.close()
    }

    @Test
    fun `home screen quick add undo and settings navigation work`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("today_total_text").assertTextContains("0 ml")

        composeRule.onNodeWithTag("quick_add_250").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("today_total_text").assertTextContains("250 ml")

        composeRule.onNodeWithTag("undo_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("today_total_text").assertTextContains("0 ml")

        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Daily Water Goal").assertIsDisplayed()
    }
}
