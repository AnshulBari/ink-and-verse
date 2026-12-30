package me.anshulbari.inkandverse.ui.archive

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.data.local.WritingType

/** The Archive's three views of one chronological surface. */
enum class ArchiveTab(val label: String) {
    TIMELINE("Timeline"),
    CALENDAR("Calendar"),
    ON_THIS_DAY("On This Day"),
}

/**
 * Filters that apply across every Archive tab. Null means "not
 * filtering on this axis"; type and theme stay independent axes,
 * exactly as in the Library.
 */
data class ArchiveFilters(
    val type: WritingType? = null,
    val themeId: String? = null,
) {
    val isEmpty: Boolean get() = this == ArchiveFilters()

    val activeCount: Int
        get() = listOf(type != null, themeId != null).count { it }
}

/** One month of the timeline, with its quiet one-line summary. */
data class ArchiveMonth(
    val month: YearMonth,
    val writings: List<WritingEntity>,
) {
    val label: String get() = ArchiveLogic.monthLabel(month)
    val summary: String get() = ArchiveLogic.monthSummary(writings)
}

/**
 * Pure Archive decisions, kept out of the screen so they are
 * unit-testable: filtering, month grouping, the calendar grid,
 * On This Day framing, and which lines of a piece can be remembered.
 * Dates are the piece's creation date — the Archive is a history of
 * when things were begun, not when they were last touched.
 */
object ArchiveLogic {

    // Formatters are thread-safe and built once, not per row.
    private val MONTH_FORMAT =
        DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val DATE_FORMAT =
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

    fun applyFilters(
        writings: List<WritingEntity>,
        filters: ArchiveFilters,
    ): List<WritingEntity> = writings.filter { writing ->
        (filters.type == null || writing.type == filters.type) &&
            (filters.themeId == null || writing.themeId == filters.themeId)
    }

    /** Newest month first; within a month, newest piece first. */
    fun groupByMonth(
        writings: List<WritingEntity>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<ArchiveMonth> =
        writings
            .sortedByDescending { it.createdAt }
            .groupBy { YearMonth.from(localDate(it.createdAt, zone)) }
            .entries
            .sortedByDescending { it.key }
            .map { (month, pieces) -> ArchiveMonth(month, pieces) }

    fun monthLabel(month: YearMonth): String =
        month.format(MONTH_FORMAT)

    /** "6 pieces · 4,120 words" — informative, never competitive. */
    fun monthSummary(writings: List<WritingEntity>): String {
        val pieces = writings.size
        val words = writings.sumOf { it.wordCount }
        return "$pieces piece${plural(pieces)} · " +
            "%,d".format(Locale.ENGLISH, words) + " word${plural(words)}"
    }

    /**
     * The calendar grid for [month]: whole weeks, Monday first, with
     * nulls padding the days that belong to neighbouring months.
     */
    fun calendarWeeks(month: YearMonth): List<List<LocalDate?>> {
        val first = month.atDay(1)
        val leadingBlanks = first.dayOfWeek.value - 1 // Monday = 1
        val cells = List<LocalDate?>(leadingBlanks) { null } +
            (1..month.lengthOfMonth()).map { month.atDay(it) }
        val trailingBlanks = (7 - cells.size % 7) % 7
        return (cells + List<LocalDate?>(trailingBlanks) { null })
            .chunked(7)
    }

    /** How many pieces were begun on each day of [month], by day number. */
    fun countsByDay(
        writings: List<WritingEntity>,
        month: YearMonth,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Map<Int, Int> =
        writings
            .map { localDate(it.createdAt, zone) }
            .filter { YearMonth.from(it) == month }
            .groupingBy { it.dayOfMonth }
            .eachCount()

    /** Pieces begun on [day], newest first. */
    fun writingsOnDay(
        writings: List<WritingEntity>,
        day: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<WritingEntity> =
        writings
            .filter { localDate(it.createdAt, zone) == day }
            .sortedByDescending { it.createdAt }

    /** Years offered by the calendar's jump picker, newest first. */
    fun jumpYears(
        writings: List<WritingEntity>,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Int> {
        val earliest = writings.minOfOrNull {
            localDate(it.createdAt, zone).year
        } ?: today.year
        return (today.year downTo minOf(earliest, today.year)).toList()
    }

    /** "MM-dd" for the On This Day query, in local time. */
    fun monthDay(today: LocalDate): String =
        "%02d-%02d".format(Locale.ENGLISH, today.monthValue, today.dayOfMonth)

    /** "1 year ago today" / "3 years ago today" framing for a card. */
    fun yearsAgoLabel(
        createdAtMillis: Long,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val years = today.year - localDate(createdAtMillis, zone).year
        return when {
            years <= 0 -> "Earlier today"
            years == 1 -> "1 year ago today"
            else -> "$years years ago today"
        }
    }

    /** "27 Dec 2026" — the created date on timeline and calendar rows. */
    fun dateLabel(
        createdAtMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String = localDate(createdAtMillis, zone)
        .format(DATE_FORMAT)

    /**
     * Lines that can be saved to Lines I Want to Remember: the piece's
     * non-blank lines, trimmed for display, duplicates offered once.
     * The stored body itself is never altered.
     */
    fun rememberableLines(body: String): List<String> =
        body.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()

    /** Why a tab is empty, in the Archive's own voice. */
    fun emptyMessage(
        tab: ArchiveTab,
        filters: ArchiveFilters,
        totalPieces: Int,
    ): String = when {
        totalPieces == 0 ->
            "The archive is empty for now. Everything you write will " +
                "gather here by month and year."
        !filters.isEmpty ->
            "Nothing in the archive matches these filters. " +
                "Your pieces are safe — they are just filtered out."
        tab == ArchiveTab.ON_THIS_DAY ->
            "Nothing from this day in past years — yet."
        tab == ArchiveTab.CALENDAR ->
            "Nothing was begun in this month."
        else -> "Nothing here yet."
    }

    fun localDate(millis: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    private fun plural(count: Int): String = if (count == 1) "" else "s"
}
