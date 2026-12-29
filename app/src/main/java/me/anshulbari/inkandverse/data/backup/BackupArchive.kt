package me.anshulbari.inkandverse.data.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import me.anshulbari.inkandverse.data.export.ExportFormat
import me.anshulbari.inkandverse.data.export.WritingExport
import me.anshulbari.inkandverse.data.local.WritingEntity

/**
 * The ZIP form of a backup: the same validated `backup.json` the JSON
 * form carries, plus a readable Markdown copy of every piece so the
 * archive is useful even without the app. Restore reads only
 * `backup.json` from the archive — the Markdown copies are for the
 * writer, never parsed back — and validates it exactly as a plain
 * JSON backup.
 */
object BackupArchive {

    const val BACKUP_ENTRY = "backup.json"
    private const val MAX_ENTRIES = 10_000

    fun createZip(backup: BackupData): ByteArray {
        val collectionNameByUuid =
            backup.collections.associate { it.uuid to it.name }
        val tagNameByUuid = backup.tags.associate { it.uuid to it.name }
        val live = backup.writings.filter { it.deletedAt == null }
        val fileNames = WritingExport.uniqueFileNames(
            live.map { writing ->
                WritingExport.fileName(
                    writing.toEntity(), ExportFormat.MARKDOWN,
                )
            },
        )

        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.writeEntry(
                BACKUP_ENTRY,
                BackupFormat.encode(backup).toByteArray(Charsets.UTF_8),
            )
            zip.writeEntry("README.txt", readme(backup).toByteArray())
            live.forEachIndexed { index, writing ->
                val markdown = WritingExport.formatMarkdown(
                    writing = writing.toEntity(),
                    collectionName = writing.collectionUuid
                        ?.let { collectionNameByUuid[it] },
                    tagNames = writing.tagUuids
                        .mapNotNull { tagNameByUuid[it] },
                )
                zip.writeEntry(
                    "writings/${fileNames[index]}",
                    markdown.toByteArray(Charsets.UTF_8),
                )
            }
            val liveFragments = backup.fragments
                .filter { it.deletedAt == null }
            if (liveFragments.isNotEmpty()) {
                zip.writeEntry(
                    "fragments.md",
                    fragmentsMarkdown(liveFragments, tagNameByUuid)
                        .toByteArray(Charsets.UTF_8),
                )
            }
            if (backup.rememberedLines.isNotEmpty()) {
                zip.writeEntry(
                    "remembered-lines.md",
                    rememberedLinesMarkdown(backup)
                        .toByteArray(Charsets.UTF_8),
                )
            }
        }
        return bytes.toByteArray()
    }

    /**
     * Reads a backup file the writer picked, JSON or ZIP, and returns
     * it fully validated. Nothing is restored here.
     */
    fun readBackup(input: InputStream): BackupData {
        val bytes = readCapped(input, BackupFormat.MAX_BACKUP_BYTES)
        return readBackup(bytes)
    }

    fun readBackup(bytes: ByteArray): BackupData {
        if (bytes.size > BackupFormat.MAX_BACKUP_BYTES) {
            throw BackupFormatException(
                "This file is too large to be an Ink & Verse backup.",
            )
        }
        val json = if (isZip(bytes)) {
            extractBackupJson(bytes)
        } else {
            bytes.toString(Charsets.UTF_8)
        }
        return BackupFormat.decode(json)
    }

    private fun isZip(bytes: ByteArray): Boolean =
        bytes.size >= 4 &&
            bytes[0] == 'P'.code.toByte() &&
            bytes[1] == 'K'.code.toByte() &&
            bytes[2] == 3.toByte() &&
            bytes[3] == 4.toByte()

    private fun extractBackupJson(bytes: ByteArray): String {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entries = 0
            while (true) {
                val entry = zip.nextEntry ?: break
                entries++
                if (entries > MAX_ENTRIES) {
                    throw BackupFormatException(
                        "This archive holds too many files to be an " +
                            "Ink & Verse backup.",
                    )
                }
                // Only the one known entry is read, in memory; entry
                // names are never used as filesystem paths.
                if (!entry.isDirectory &&
                    (entry.name == BACKUP_ENTRY ||
                        entry.name.endsWith("/$BACKUP_ENTRY"))
                ) {
                    return readCapped(zip, BackupFormat.MAX_BACKUP_BYTES)
                        .toString(Charsets.UTF_8)
                }
            }
        }
        throw BackupFormatException(
            "This ZIP archive does not contain an Ink & Verse " +
                "backup ($BACKUP_ENTRY).",
        )
    }

    private fun readCapped(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            if (out.size() + read > maxBytes) {
                throw BackupFormatException(
                    "This file is too large to be an Ink & Verse backup.",
                )
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun ZipOutputStream.writeEntry(name: String, content: ByteArray) {
        putNextEntry(ZipEntry(name))
        write(content)
        closeEntry()
    }

    private fun readme(backup: BackupData): String = buildString {
        append("Ink & Verse backup\n")
        append("==================\n\n")
        append(
            "backup.json is the complete backup. Restore it from " +
                "Ink & Verse under Settings > Backup & restore; the " +
                "whole ZIP can be picked as-is.\n\n",
        )
        append(
            "The writings/ folder holds a readable Markdown copy of " +
                "each piece (${backup.writingCount} pieces",
        )
        if (backup.trashedCount > 0) {
            append(", plus ${backup.trashedCount} in the trash, " +
                "which are in backup.json only")
        }
        append("). Fragments and remembered lines are alongside.\n")
        append(
            "\nKeep this file somewhere safe: it contains everything " +
                "you have written in the app.\n",
        )
    }

    private fun fragmentsMarkdown(
        fragments: List<BackupFragment>,
        tagNameByUuid: Map<String, String>,
    ): String = buildString {
        append("# Fragments\n")
        for (fragment in fragments.sortedBy { it.createdAt }) {
            append("\n---\n\n").append(fragment.text).append('\n')
            val tags = fragment.tagUuids.mapNotNull { tagNameByUuid[it] }
            if (tags.isNotEmpty()) {
                append('\n')
                    .append(tags.joinToString(", ") { "#$it" })
                    .append('\n')
            }
        }
    }

    private fun rememberedLinesMarkdown(backup: BackupData): String {
        val titleByUuid = backup.writings.associate {
            it.uuid to it.title.ifBlank { "Untitled" }
        }
        return buildString {
            append("# Lines I Want to Remember\n")
            for (line in backup.rememberedLines.sortedBy { it.createdAt }) {
                append("\n> ").append(line.lineText.replace("\n", "\n> "))
                append("\n>\n> — ")
                    .append(titleByUuid[line.writingUuid] ?: "Untitled")
                    .append('\n')
            }
        }
    }

    /** Just enough of an entity for the text formatters. */
    private fun BackupWriting.toEntity() = WritingEntity(
        uuid = uuid,
        title = title,
        subtitle = subtitle,
        description = description,
        body = body,
        type = type,
        customTypeName = customTypeName,
        status = status,
        themeId = themeId,
        isFavorite = isFavorite,
        isPinned = isPinned,
        createdAt = createdAt,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
    )
}
