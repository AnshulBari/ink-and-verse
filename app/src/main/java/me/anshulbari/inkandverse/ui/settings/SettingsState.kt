package me.anshulbari.inkandverse.ui.settings

import java.util.Locale
import me.anshulbari.inkandverse.data.OpenTapDefault
import me.anshulbari.inkandverse.data.TextAlignment

/** What is on the device, for the Storage section. */
data class StorageInfo(
    val writings: Int = 0,
    val fragments: Int = 0,
    val collections: Int = 0,
    val totalWords: Int = 0,
    val databaseBytes: Long = 0L,
) {
    /** "12 pieces · 3 fragments · 4 collections" */
    val countsLine: String
        get() = listOf(
            countLabel(writings, "piece"),
            countLabel(fragments, "fragment"),
            countLabel(collections, "collection"),
        ).joinToString(" · ")
}

internal fun countLabel(count: Int, noun: String): String =
    if (count == 1) "1 $noun" else "$count ${noun}s"

/** "840 B", "128 KB", "3.4 MB" — one decimal past kilobytes. */
internal fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "${trimZero(kb)} KB"
    val mb = kb / 1024.0
    if (mb < 1024) return "${trimZero(mb)} MB"
    return "${trimZero(mb / 1024.0)} GB"
}

private fun trimZero(value: Double): String =
    String.format(Locale.US, "%.1f", value).removeSuffix(".0")

internal fun OpenTapDefault.label(): String = when (this) {
    OpenTapDefault.BY_STATUS -> "Drafts edit, finished pieces read"
    OpenTapDefault.EDITOR -> "Always edit"
    OpenTapDefault.READING -> "Always read"
}

internal fun TextAlignment.label(): String = when (this) {
    TextAlignment.START -> "Start"
    TextAlignment.CENTER -> "Center"
}
