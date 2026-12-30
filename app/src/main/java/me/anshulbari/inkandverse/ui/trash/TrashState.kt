package me.anshulbari.inkandverse.ui.trash

import me.anshulbari.inkandverse.data.WritingRepository

/**
 * Pure trash arithmetic, kept apart from the screen so the retention
 * promise ("restorable for 30 days") is testable to the millisecond.
 */
object TrashState {

    private const val DAY_MILLIS = 24L * 60 * 60 * 1000

    /**
     * Whole days a piece trashed at [deletedAt] still has before the
     * purge may remove it. Any partial day counts as a day remaining,
     * so the label never says "0 days left" while restore still works;
     * zero means the retention window has fully passed.
     */
    fun daysRemaining(
        deletedAt: Long,
        now: Long,
        retentionDays: Long = WritingRepository.TRASH_RETENTION_DAYS,
    ): Long {
        val remaining = deletedAt + retentionDays * DAY_MILLIS - now
        if (remaining <= 0) return 0
        return (remaining + DAY_MILLIS - 1) / DAY_MILLIS
    }

    /** "30 days left", "1 day left", "Due to be removed". */
    fun remainingLabel(
        deletedAt: Long,
        now: Long,
        retentionDays: Long = WritingRepository.TRASH_RETENTION_DAYS,
    ): String = when (val days = daysRemaining(deletedAt, now, retentionDays)) {
        0L -> "Due to be removed"
        1L -> "1 day left"
        else -> "$days days left"
    }
}
