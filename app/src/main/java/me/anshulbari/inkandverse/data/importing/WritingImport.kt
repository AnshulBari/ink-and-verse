package me.anshulbari.inkandverse.data.importing

import java.time.LocalDate
import java.time.ZoneId
import me.anshulbari.inkandverse.data.local.WritingType

/** One piece read from a .txt or .md file, ready to shelve. */
data class ImportedWriting(
    val title: String,
    val subtitle: String? = null,
    val type: WritingType = WritingType.POEM,
    val customTypeName: String? = null,
    val collectionName: String? = null,
    val tags: List<String> = emptyList(),
    /** Original creation date when the file states one (front matter). */
    val createdAt: Long? = null,
    val body: String,
)

/**
 * Reads a plain-text or Markdown file back into a piece. It understands
 * Ink & Verse's own exports first — Markdown front matter, and the TXT
 * title/meta header — so export-then-import round-trips; anything else
 * is taken as it stands: a leading `# Heading` or a short first line
 * followed by a blank line becomes the title, otherwise the file name
 * does and the whole file is the body, verbatim. Line breaks inside
 * the body are never touched; only CRLF is normalised to LF and a BOM
 * dropped, because neither is part of the writing.
 */
object WritingImport {

    fun parse(
        fileName: String,
        text: String,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ImportedWriting? {
        val normalised = text.removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        if (normalised.isBlank()) return null
        val isMarkdown = fileName.lowercase().endsWith(".md") ||
            fileName.lowercase().endsWith(".markdown")
        return when {
            normalised.startsWith("---\n") ->
                parseFrontMatter(normalised, zoneId)
                    ?: plain(fileName, normalised, isMarkdown)
            isMarkdown -> plain(fileName, normalised, markdown = true)
            else -> parseTxtExport(normalised)
                ?: plain(fileName, normalised, markdown = false)
        }
    }

    /** Our Markdown export: YAML-ish front matter, then `# Title`. */
    private fun parseFrontMatter(text: String, zoneId: ZoneId): ImportedWriting? {
        val closing = text.indexOf("\n---\n", startIndex = 3)
        val headerEnd: Int
        val restStart: Int
        if (closing >= 0) {
            headerEnd = closing
            restStart = closing + "\n---\n".length
        } else if (text.endsWith("\n---")) {
            headerEnd = text.length - "\n---".length
            restStart = text.length
        } else {
            return null
        }
        val fields = mutableMapOf<String, String>()
        for (line in text.substring(4, headerEnd).lines()) {
            val colon = line.indexOf(':')
            if (colon <= 0) continue
            val key = line.substring(0, colon).trim().lowercase()
            fields[key] = unquote(line.substring(colon + 1).trim())
        }
        if (fields.isEmpty()) return null

        var body = text.substring(restStart).trimStart('\n')
        var title = fields["title"].orEmpty()
        // The export repeats the title as an H1; do not keep it twice.
        val heading = body.lineSequence().firstOrNull()
        if (heading != null && heading.startsWith("# ")) {
            val headingText = heading.removePrefix("# ").trim()
            if (title.isBlank()) title = headingText
            if (headingText == title) {
                body = body.substringAfter('\n', "").trimStart('\n')
            }
        }
        val subtitle = fields["subtitle"]?.ifBlank { null }
        if (subtitle != null) {
            val first = body.lineSequence().firstOrNull()?.trim()
            if (first == "*$subtitle*") {
                body = body.substringAfter('\n', "").trimStart('\n')
            }
        }
        val (type, custom) = typeFor(fields["type"])
        return ImportedWriting(
            title = title,
            subtitle = subtitle,
            type = type,
            customTypeName = custom,
            collectionName = fields["collection"]?.ifBlank { null },
            tags = parseTags(fields["tags"]),
            createdAt = fields["created"]?.let { parseDate(it, zoneId) },
            body = body.removeSuffix("\n"),
        )
    }

    /**
     * Our TXT export: title, optional subtitle, a
     * "Type · Collection · 3 January 2026 · #tag" meta line, a blank
     * line, then the body. Recognised by that meta line — date and
     * all — so an ordinary text file is never mistaken for one.
     */
    private fun parseTxtExport(text: String): ImportedWriting? {
        val lines = text.lines()
        val metaIndex = (1..3).firstOrNull { index ->
            val line = lines.getOrNull(index) ?: return@firstOrNull false
            line.contains(" · ") &&
                line.split(" · ").any { DATE_LINE.matches(it.trim()) } &&
                lines.getOrNull(index + 1).isNullOrEmpty()
        } ?: return null
        val title = lines[0].trim()
        if (title.isEmpty() || title.length > MAX_TITLE_LENGTH) return null
        val subtitle = if (metaIndex == 2) lines[1].trim().ifBlank { null } else null
        val parts = lines[metaIndex].split(" · ").map { it.trim() }
        val (type, custom) = typeFor(parts.firstOrNull())
        val tags = parts.filter { it.startsWith("#") }
            .flatMap { it.split(Regex("\\s+")) }
            .map { it.removePrefix("#") }
            .filter { it.isNotBlank() }
        // Between the type and the date sits the collection, if any.
        val middle = parts.drop(1).filterNot { it.startsWith("#") }
        val collection = middle.firstOrNull { !DATE_LINE.matches(it) }
        val bodyStart = lines.drop(metaIndex + 2).joinToString("\n")
        return ImportedWriting(
            title = title,
            subtitle = subtitle,
            type = type,
            customTypeName = custom,
            collectionName = collection,
            tags = tags,
            body = bodyStart.removeSuffix("\n"),
        )
    }

    /** A file with no Ink & Verse header: title from heading/line/name. */
    private fun plain(
        fileName: String,
        text: String,
        markdown: Boolean,
    ): ImportedWriting {
        val lines = text.lines()
        val firstIndex = lines.indexOfFirst { it.isNotBlank() }
        val first = lines[firstIndex].trim()
        if (markdown && first.startsWith("# ")) {
            val body = lines.drop(firstIndex + 1).joinToString("\n")
                .trimStart('\n').removeSuffix("\n")
            return ImportedWriting(
                title = first.removePrefix("# ").trim(),
                body = body,
            )
        }
        val followedByBlank = lines.getOrNull(firstIndex + 1).isNullOrEmpty()
        if (followedByBlank && first.length <= MAX_TITLE_LENGTH &&
            lines.size > firstIndex + 2
        ) {
            val body = lines.drop(firstIndex + 2).joinToString("\n")
                .removeSuffix("\n")
            return ImportedWriting(title = first, body = body)
        }
        return ImportedWriting(title = titleFromFileName(fileName), body = text)
    }

    private fun titleFromFileName(fileName: String): String {
        val base = fileName.substringAfterLast('/')
            .substringBeforeLast('.')
            .replace(Regex("[-_]+"), " ")
            .trim()
        return base.ifEmpty { "Untitled" }
    }

    /** Known label/name → that type; anything else → a custom type. */
    private fun typeFor(label: String?): Pair<WritingType, String?> {
        val value = label?.trim().orEmpty()
        if (value.isEmpty()) return WritingType.POEM to null
        val known = WritingType.entries.firstOrNull {
            it != WritingType.CUSTOM &&
                (it.label.equals(value, ignoreCase = true) ||
                    it.name.equals(value, ignoreCase = true))
        }
        return if (known != null) known to null else WritingType.CUSTOM to value
    }

    /** `["a", "b"]`, `[a, b]`, or a plain comma list. */
    private fun parseTags(raw: String?): List<String> {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return emptyList()
        val inner = value.removePrefix("[").removeSuffix("]")
        return splitRespectingQuotes(inner)
            .map { unquote(it.trim()).removePrefix("#").trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    private fun splitRespectingQuotes(value: String): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var escaped = false
        for (char in value) {
            when {
                escaped -> {
                    current.append(char)
                    escaped = false
                }
                char == '\\' && inQuotes -> {
                    current.append(char)
                    escaped = true
                }
                char == '"' -> {
                    current.append(char)
                    inQuotes = !inQuotes
                }
                char == ',' && !inQuotes -> {
                    parts += current.toString()
                    current.clear()
                }
                else -> current.append(char)
            }
        }
        parts += current.toString()
        return parts
    }

    /** Undo the export's YAML double-quoting; plain scalars pass through. */
    private fun unquote(value: String): String {
        if (value.length < 2 || !value.startsWith('"') || !value.endsWith('"')) {
            return value
        }
        val inner = value.substring(1, value.length - 1)
        val out = StringBuilder()
        var index = 0
        while (index < inner.length) {
            val char = inner[index]
            if (char == '\\' && index + 1 < inner.length) {
                when (val next = inner[index + 1]) {
                    'n' -> out.append('\n')
                    'r' -> out.append('\r')
                    't' -> out.append('\t')
                    else -> out.append(next)
                }
                index += 2
            } else {
                out.append(char)
                index++
            }
        }
        return out.toString()
    }

    private fun parseDate(value: String, zoneId: ZoneId): Long? = try {
        LocalDate.parse(value.trim())
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
    } catch (e: Exception) {
        null
    }

    private const val MAX_TITLE_LENGTH = 120
    private val DATE_LINE = Regex("""\d{1,2} \w+ \d{4}""")
}
