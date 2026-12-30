package me.anshulbari.inkandverse.ui.home

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Home's small pieces of language: the time-aware greeting, the date
 * beneath it, and "edited … ago" for Continue Writing. Pure functions
 * of an instant so the boundaries are unit-testable; no name is ever
 * shown — there is no account to take one from.
 */
object HomeFormatting {

    private val DATE_LINE_FORMAT =
        DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)
    private val EDITED_DATE_FORMAT =
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

    /**
     * Late night gets "Still up?" rather than a scolding; the small
     * hours before dawn are still night, not morning.
     */
    fun greeting(nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val hour = Instant.ofEpochMilli(nowMillis).atZone(zone).hour
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..22 -> "Good evening"
            else -> "Still up?"
        }
    }

    /** e.g. "TUESDAY, 22 DECEMBER" — set in small caps by the caller. */
    fun dateLine(nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(nowMillis).atZone(zone)
            .format(DATE_LINE_FORMAT)
            .uppercase(Locale.ENGLISH)
    }

    /** "edited just now" / "edited 3 hours ago" / "edited 12 Dec". */
    fun editedAgo(
        updatedAtMillis: Long,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val elapsed = nowMillis - updatedAtMillis
        val minute = 60_000L
        val hour = 60 * minute
        val day = 24 * hour
        return when {
            elapsed < minute -> "edited just now"
            elapsed < hour -> {
                val minutes = elapsed / minute
                "edited $minutes minute${plural(minutes)} ago"
            }
            elapsed < day -> {
                val hours = elapsed / hour
                "edited $hours hour${plural(hours)} ago"
            }
            elapsed < 7 * day -> {
                val days = elapsed / day
                "edited $days day${plural(days)} ago"
            }
            else -> {
                val date = Instant.ofEpochMilli(updatedAtMillis).atZone(zone)
                    .format(EDITED_DATE_FORMAT)
                "edited $date"
            }
        }
    }

    /** The understated activity line: no streaks, goals, or rings. */
    fun activityLine(piecesThisMonth: Int, totalWords: Int): String {
        val pieces = "$piecesThisMonth piece${plural(piecesThisMonth.toLong())} this month"
        val words = "%,d".format(Locale.ENGLISH, totalWords) +
            " word${plural(totalWords.toLong())}"
        return "$pieces · $words"
    }


    /**
     * Opening lines for list previews: the first non-blank lines,
     * joined for display. The stored body itself is never altered.
     */
    fun openingLines(body: String, maxLines: Int = 2): String =
        body.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(maxLines)
            .joinToString(" ")

    private fun plural(count: Long): String = if (count == 1L) "" else "s"
}
