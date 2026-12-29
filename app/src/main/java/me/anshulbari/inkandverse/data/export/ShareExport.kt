package me.anshulbari.inkandverse.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import me.anshulbari.inkandverse.data.local.WritingEntity

/**
 * Produces the bytes for one piece in one format, and hands a copy to
 * the system share sheet. The shared file lives in the app cache and
 * is exposed read-only through FileProvider for that one intent; the
 * app still holds no storage or network permission.
 */
object ShareExport {

    fun bytesFor(
        context: Context,
        format: ExportFormat,
        writing: WritingEntity,
        collectionName: String?,
        tagNames: List<String>,
    ): ByteArray = when (format) {
        ExportFormat.PDF -> ByteArrayOutputStream().use { out ->
            PdfExport.write(
                context, writing, collectionName, tagNames, out,
            )
            out.toByteArray()
        }
        ExportFormat.TXT, ExportFormat.MARKDOWN ->
            WritingExport.format(format, writing, collectionName, tagNames)
                .toByteArray(Charsets.UTF_8)
    }

    /** Writes the export to cache and opens the system share sheet. */
    fun share(
        context: Context,
        format: ExportFormat,
        writing: WritingEntity,
        collectionName: String?,
        tagNames: List<String>,
    ) {
        val fileName = WritingExport.fileName(writing, format)
        val directory = File(context.cacheDir, "exports")
            .apply { mkdirs() }
        val file = File(directory, fileName)
        file.writeBytes(
            bytesFor(context, format, writing, collectionName, tagNames),
        )
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, writing.displayTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "Share \"${writing.displayTitle}\""),
        )
    }
}
