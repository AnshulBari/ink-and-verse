package me.anshulbari.inkandverse.ui.home

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeFormattingTest {

    private val zone: ZoneId = ZoneId.of("Asia/Calcutta")

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, minute)
            .atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `greeting follows the hour`() {
        assertEquals("Still up?", HomeFormatting.greeting(millis(2026, 12, 22, 0), zone))
        assertEquals("Still up?", HomeFormatting.greeting(millis(2026, 12, 22, 4, 59), zone))
        assertEquals("Good morning", HomeFormatting.greeting(millis(2026, 12, 22, 5), zone))
        assertEquals("Good morning", HomeFormatting.greeting(millis(2026, 12, 22, 11, 59), zone))
        assertEquals("Good afternoon", HomeFormatting.greeting(millis(2026, 12, 22, 12), zone))
        assertEquals("Good afternoon", HomeFormatting.greeting(millis(2026, 12, 22, 16, 59), zone))
        assertEquals("Good evening", HomeFormatting.greeting(millis(2026, 12, 22, 17), zone))
        assertEquals("Good evening", HomeFormatting.greeting(millis(2026, 12, 22, 22, 59), zone))
        assertEquals("Still up?", HomeFormatting.greeting(millis(2026, 12, 22, 23), zone))
    }

    @Test
    fun `date line is weekday and date in small caps`() {
        // 22 December 2026 is a Tuesday.
        assertEquals(
            "TUESDAY, 22 DECEMBER",
            HomeFormatting.dateLine(millis(2026, 12, 22, 9), zone),
        )
    }

    @Test
    fun `edited ago covers minutes hours days and dates`() {
        val now = millis(2026, 12, 22, 12)
        assertEquals("edited just now", HomeFormatting.editedAgo(now - 30_000, now, zone))
        assertEquals(
            "edited 1 minute ago",
            HomeFormatting.editedAgo(now - 60_000, now, zone),
        )
        assertEquals(
            "edited 45 minutes ago",
            HomeFormatting.editedAgo(now - 45 * 60_000, now, zone),
        )
        assertEquals(
            "edited 1 hour ago",
            HomeFormatting.editedAgo(now - 3_600_000, now, zone),
        )
        assertEquals(
            "edited 3 days ago",
            HomeFormatting.editedAgo(now - 3 * 86_400_000L, now, zone),
        )
        assertEquals(
            "edited 1 Dec 2026",
            HomeFormatting.editedAgo(millis(2026, 12, 1, 12), now, zone),
        )
    }

    @Test
    fun `activity line pluralises and groups thousands`() {
        assertEquals("1 piece this month · 1 word", HomeFormatting.activityLine(1, 1))
        assertEquals(
            "3 pieces this month · 1,240 words",
            HomeFormatting.activityLine(3, 1240),
        )
        assertEquals("0 pieces this month · 0 words", HomeFormatting.activityLine(0, 0))
    }

    @Test
    fun `opening lines skip blanks and cap the preview`() {
        assertEquals(
            "first line second line",
            HomeFormatting.openingLines("\n\n  first line  \n\nsecond line\nthird"),
        )
        assertEquals("", HomeFormatting.openingLines("  \n\n "))
        assertEquals("only", HomeFormatting.openingLines("only", maxLines = 2))
    }
}
