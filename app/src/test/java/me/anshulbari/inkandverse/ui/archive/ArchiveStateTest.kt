package me.anshulbari.inkandverse.ui.archive

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.data.local.WritingType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveStateTest {

    private val zone: ZoneId = ZoneId.of("Asia/Calcutta")

    private fun millis(date: LocalDate): Long =
        date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    private fun writing(
        id: Long,
        created: LocalDate,
        type: WritingType = WritingType.POEM,
        themeId: String? = null,
        wordCount: Int = 100,
    ) = WritingEntity(
        id = id,
        uuid = "uuid-$id",
        title = "Piece $id",
        type = type,
        themeId = themeId,
        wordCount = wordCount,
        createdAt = millis(created),
        updatedAt = millis(created),
    )

    @Test
    fun `timeline groups by month newest first with summaries`() {
        val pieces = listOf(
            writing(1, LocalDate.of(2026, 11, 3), wordCount = 120),
            writing(2, LocalDate.of(2026, 12, 27), wordCount = 4_000),
            writing(3, LocalDate.of(2026, 12, 2), wordCount = 120),
        )
        val months = ArchiveLogic.groupByMonth(pieces, zone)
        assertEquals(
            listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11)),
            months.map { it.month },
        )
        assertEquals(listOf(2L, 3L), months[0].writings.map { it.id })
        assertEquals("December 2026", months[0].label)
        assertEquals("2 pieces · 4,120 words", months[0].summary)
        assertEquals("1 piece · 120 words", months[1].summary)
    }

    @Test
    fun `type and theme filters combine and stay independent`() {
        val pieces = listOf(
            writing(1, LocalDate.of(2026, 12, 1), WritingType.POEM, "midnight"),
            writing(2, LocalDate.of(2026, 12, 2), WritingType.POEM, "autumn"),
            writing(3, LocalDate.of(2026, 12, 3), WritingType.ESSAY, "midnight"),
        )
        assertEquals(
            listOf(1L),
            ArchiveLogic.applyFilters(
                pieces,
                ArchiveFilters(type = WritingType.POEM, themeId = "midnight"),
            ).map { it.id },
        )
        assertEquals(
            listOf(1L, 2L, 3L),
            ArchiveLogic.applyFilters(pieces, ArchiveFilters()).map { it.id },
        )
        assertEquals(2, ArchiveFilters(WritingType.POEM, "midnight").activeCount)
    }

    @Test
    fun `calendar grid is whole Monday-first weeks`() {
        // December 2026 starts on a Tuesday.
        val weeks = ArchiveLogic.calendarWeeks(YearMonth.of(2026, 12))
        assertTrue(weeks.all { it.size == 7 })
        assertNull(weeks.first()[0])
        assertEquals(LocalDate.of(2026, 12, 1), weeks.first()[1])
        assertEquals(
            LocalDate.of(2026, 12, 31),
            weeks.flatten().filterNotNull().last(),
        )
        // February 2027 starts on a Monday: no leading blanks.
        val february = ArchiveLogic.calendarWeeks(YearMonth.of(2027, 2))
        assertEquals(LocalDate.of(2027, 2, 1), february.first()[0])
    }

    @Test
    fun `calendar counts and day list use creation dates`() {
        val pieces = listOf(
            writing(1, LocalDate.of(2026, 12, 27)),
            writing(2, LocalDate.of(2026, 12, 27)),
            writing(3, LocalDate.of(2026, 12, 5)),
            writing(4, LocalDate.of(2026, 11, 27)),
        )
        assertEquals(
            mapOf(27 to 2, 5 to 1),
            ArchiveLogic.countsByDay(pieces, YearMonth.of(2026, 12), zone),
        )
        assertEquals(
            listOf(1L, 2L),
            ArchiveLogic.writingsOnDay(
                pieces,
                LocalDate.of(2026, 12, 27),
                zone,
            ).map { it.id }.sorted(),
        )
    }

    @Test
    fun `on this day framing counts whole years`() {
        val today = LocalDate.of(2026, 12, 27)
        assertEquals("12-27", ArchiveLogic.monthDay(today))
        assertEquals(
            "1 year ago today",
            ArchiveLogic.yearsAgoLabel(
                millis(LocalDate.of(2025, 12, 27)),
                today,
                zone,
            ),
        )
        assertEquals(
            "3 years ago today",
            ArchiveLogic.yearsAgoLabel(
                millis(LocalDate.of(2023, 12, 27)),
                today,
                zone,
            ),
        )
    }

    @Test
    fun `jump years run from this year back to the earliest piece`() {
        val pieces = listOf(
            writing(1, LocalDate.of(2024, 5, 1)),
            writing(2, LocalDate.of(2026, 1, 1)),
        )
        assertEquals(
            listOf(2026, 2025, 2024),
            ArchiveLogic.jumpYears(pieces, LocalDate.of(2026, 12, 27), zone),
        )
        assertEquals(
            listOf(2026),
            ArchiveLogic.jumpYears(emptyList(), LocalDate.of(2026, 12, 27), zone),
        )
    }

    @Test
    fun `rememberable lines are non-blank trimmed and offered once`() {
        val body = "  first line  \n\nsecond line\nfirst line\n   \nthird"
        assertEquals(
            listOf("first line", "second line", "third"),
            ArchiveLogic.rememberableLines(body),
        )
        assertEquals(emptyList<String>(), ArchiveLogic.rememberableLines(" \n\n"))
    }

    @Test
    fun `empty messages name the reason`() {
        assertTrue(
            ArchiveLogic.emptyMessage(
                ArchiveTab.ON_THIS_DAY,
                ArchiveFilters(),
                totalPieces = 5,
            ).contains("past years"),
        )
        assertTrue(
            ArchiveLogic.emptyMessage(
                ArchiveTab.TIMELINE,
                ArchiveFilters(type = WritingType.POEM),
                totalPieces = 5,
            ).contains("filtered out"),
        )
        assertTrue(
            ArchiveLogic.emptyMessage(
                ArchiveTab.CALENDAR,
                ArchiveFilters(),
                totalPieces = 0,
            ).contains("empty for now"),
        )
    }
}
