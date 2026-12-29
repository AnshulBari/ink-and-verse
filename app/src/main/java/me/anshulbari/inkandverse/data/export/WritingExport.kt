package me.anshulbari.inkandverse.data.export

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import me.anshulbari.inkandverse.data.TextFolding
import me.anshulbari.inkandverse.data.local.WritingEntity

/** The single-piece export formats offered from the Library. */
enum class ExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
) {
    TXT("Plain text (.txt)", "txt", "text/plain"),
    MARKDOWN("Markdown (.md)", "md", "text/markdown"),
    PDF("PDF (.pdf)", "pdf", "application/pdf"),
}

/**
 * Renders one piece as portable text. The body is carried verbatim —
 * line breaks and blank lines exactly as written — with only a title
 * block added above it and a final newline ensured.
 */
object WritingExport {

    fun format(
        format: ExportFormat,
        writing: WritingEntity,
        collectionName: String?,
        tagNames: List<String>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = when (format) {
        ExportFormat.TXT -> formatTxt(writing, collectionName, tagNames, zoneId)
        ExportFormat.MARKDOWN ->
            formatMarkdown(writing, collectionName, tagNames, zoneId)
        ExportFormat.PDF -> error("PDF export is rendered, not formatted.")
    }

    fun formatTxt(
        writing: WritingEntity,
        collectionName: String?,
        tagNames: List<String>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = buildString {
        append(writing.displayTitle).append('\n')
        writing.subtitle?.takeIf { it.isNotBlank() }?.let {
            append(it).append('\n')
        }
        append(metaLine(writing, collectionName, tagNames, zoneId))
        append("\n\n")
        append(writing.body)
        if (!writing.body.endsWith("\n")) append('\n')
    }

    fun formatMarkdown(
        writing: WritingEntity,
        collectionName: String?,
        tagNames: List<String>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = buildString {
        append("---\n")
        append("title: ").append(yamlQuoted(writing.displayTitle)).append('\n')
        writing.subtitle?.takeIf { it.isNotBlank() }?.let {
            append("subtitle: ").append(yamlQuoted(it)).append('\n')
        }
        append("type: ").append(yamlQuoted(writing.typeLabel)).append('\n')
        collectionName?.let {
            append("collection: ").append(yamlQuoted(it)).append('\n')
        }
        if (tagNames.isNotEmpty()) {
            append("tags: [")
                .append(tagNames.joinToString(", ") { yamlQuoted(it) })
                .append("]\n")
        }
        append("created: ").append(isoDate(writing.createdAt, zoneId))
            .append('\n')
        append("updated: ").append(isoDate(writing.updatedAt, zoneId))
            .append('\n')
        append("---\n\n")
        append("# ").append(writing.displayTitle).append("\n\n")
        writing.subtitle?.takeIf { it.isNotBlank() }?.let {
            append('*').append(it).append("*\n\n")
        }
        append(writing.body)
        if (!writing.body.endsWith("\n")) append('\n')
    }

    /** "my-poem.md" — folded, filesystem-safe, never empty. */
    fun fileName(writing: WritingEntity, format: ExportFormat): String =
        "${slug(writing.displayTitle)}.${format.extension}"

    fun slug(title: String): String {
        val folded = TextFolding.fold(title)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(MAX_SLUG_LENGTH)
            .trim('-')
        return folded.ifEmpty { "untitled" }
    }

    /**
     * Makes [names] unique for archive entries by numbering repeats:
     * "poem.md", "poem-2.md", "poem-3.md".
     */
    fun uniqueFileNames(names: List<String>): List<String> {
        val seen = mutableMapOf<String, Int>()
        return names.map { name ->
            val count = (seen[name] ?: 0) + 1
            seen[name] = count
            if (count == 1) {
                name
            } else {
                val dot = name.lastIndexOf('.')
                if (dot > 0) {
                    name.substring(0, dot) + "-$count" + name.substring(dot)
                } else {
                    "$name-$count"
                }
            }
        }
    }

    private fun metaLine(
        writing: WritingEntity,
        collectionName: String?,
        tagNames: List<String>,
        zoneId: ZoneId,
    ): String {
        val parts = mutableListOf(writing.typeLabel)
        collectionName?.let { parts += it }
        parts += displayDate(writing.createdAt, zoneId)
        if (tagNames.isNotEmpty()) {
            parts += tagNames.joinToString(", ") { "#$it" }
        }
        return parts.joinToString(" · ")
    }

    private fun displayDate(millis: Long, zoneId: ZoneId): String =
        DISPLAY_DATE.format(Instant.ofEpochMilli(millis).atZone(zoneId))

    private fun isoDate(millis: Long, zoneId: ZoneId): String =
        ISO_DATE.format(Instant.ofEpochMilli(millis).atZone(zoneId))

    /** YAML double-quoted scalar; titles may hold quotes and colons. */
    private fun yamlQuoted(value: String): String = buildString {
        append('"')
        for (char in value) {
            when (char) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(char)
            }
        }
        append('"')
    }

    private const val MAX_SLUG_LENGTH = 60
    private val DISPLAY_DATE: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMMM yyyy")
    private val ISO_DATE: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd")
}

/** Suggested file names for whole-library backups, dated for keeping. */
object BackupFileNames {

    fun json(exportedAt: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        "ink-and-verse-backup-${stamp(exportedAt, zoneId)}.json"

    fun zip(exportedAt: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        "ink-and-verse-backup-${stamp(exportedAt, zoneId)}.zip"

    private fun stamp(millis: Long, zoneId: ZoneId): String =
        STAMP.format(Instant.ofEpochMilli(millis).atZone(zoneId))

    private val STAMP: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")
}
