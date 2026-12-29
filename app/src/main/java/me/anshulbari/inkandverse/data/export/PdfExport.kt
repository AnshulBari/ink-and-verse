package me.anshulbari.inkandverse.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import me.anshulbari.inkandverse.R
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.ui.reading.MarkdownRender
import me.anshulbari.inkandverse.ui.reading.ReadingBlock
import me.anshulbari.inkandverse.ui.reading.ReadingSpan

/** The typographic role of one laid-out PDF line. */
enum class PdfLineStyle {
    TITLE, SUBTITLE, META, HEADING_1, HEADING_2, BODY, QUOTE, BLANK, RULE,
}

/** One word with its emphasis, ready for wrapping. */
data class PdfWord(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
)

/** One visual line after wrapping; [words] is empty for blank/rule. */
data class PdfLine(
    val style: PdfLineStyle,
    val words: List<PdfWord> = emptyList(),
) {
    val text: String get() = words.joinToString(" ") { it.text }
}

/**
 * Wrapping and pagination as pure functions over a measurer, so the
 * layout rules are unit-tested on the host even though PdfDocument
 * itself needs a device.
 */
object PdfTextLayout {

    /**
     * Greedy word wrap. A single word wider than the line is left on
     * its own line rather than split — the writer's words stay whole.
     */
    fun wrap(
        words: List<PdfWord>,
        maxWidth: Float,
        measure: (PdfWord) -> Float,
        spaceWidth: Float,
    ): List<List<PdfWord>> {
        if (words.isEmpty()) return listOf(emptyList())
        val lines = mutableListOf<List<PdfWord>>()
        var current = mutableListOf<PdfWord>()
        var currentWidth = 0f
        for (word in words) {
            val wordWidth = measure(word)
            val needed = if (current.isEmpty()) {
                wordWidth
            } else {
                currentWidth + spaceWidth + wordWidth
            }
            if (current.isNotEmpty() && needed > maxWidth) {
                lines += current
                current = mutableListOf(word)
                currentWidth = wordWidth
            } else {
                current += word
                currentWidth = needed
            }
        }
        if (current.isNotEmpty()) lines += current
        return lines
    }

    /** Splits words out of styled spans, keeping each word's emphasis. */
    fun wordsOf(spans: List<ReadingSpan>): List<PdfWord> =
        spans.flatMap { span ->
            span.text.split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
                .map { PdfWord(it, span.bold, span.italic) }
        }

    /**
     * Groups line indexes into pages. A line taller than a whole page
     * still gets its own page rather than looping forever.
     */
    fun paginate(
        lineHeights: List<Float>,
        pageContentHeight: Float,
    ): List<List<Int>> {
        if (lineHeights.isEmpty()) return listOf(emptyList())
        val pages = mutableListOf<List<Int>>()
        var page = mutableListOf<Int>()
        var used = 0f
        lineHeights.forEachIndexed { index, height ->
            if (page.isNotEmpty() && used + height > pageContentHeight) {
                pages += page
                page = mutableListOf()
                used = 0f
            }
            page += index
            used += height
        }
        if (page.isNotEmpty()) pages += page
        return pages
    }
}

/**
 * Renders one piece as an A4 PDF reading document: title page block,
 * then the body with Markdown-lite emphasis, headings, quotes, and
 * exact blank lines preserved. Set in the bundled Lora.
 */
object PdfExport {

    // A4 in PostScript points, the unit PdfDocument works in.
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 56f
    private const val QUOTE_INDENT = 18f

    fun write(
        context: Context,
        writing: WritingEntity,
        collectionName: String?,
        tagNames: List<String>,
        output: OutputStream,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ) {
        val fonts = Fonts(context)
        val lines = layout(writing, collectionName, tagNames, fonts, zoneId)
        val contentHeight = PAGE_HEIGHT - 2 * MARGIN
        val pages = PdfTextLayout.paginate(
            lines.map { lineHeight(it.style) },
            contentHeight,
        )

        val document = PdfDocument()
        try {
            pages.forEachIndexed { pageIndex, lineIndexes ->
                val page = document.startPage(
                    PdfDocument.PageInfo.Builder(
                        PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1,
                    ).create(),
                )
                drawPage(page.canvas, lineIndexes.map { lines[it] }, fonts)
                document.finishPage(page)
            }
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    private fun layout(
        writing: WritingEntity,
        collectionName: String?,
        tagNames: List<String>,
        fonts: Fonts,
        zoneId: ZoneId,
    ): List<PdfLine> {
        val lines = mutableListOf<PdfLine>()
        fun addWrapped(
            style: PdfLineStyle,
            words: List<PdfWord>,
            indent: Float = 0f,
        ) {
            val paint = fonts.paint(style, bold = false, italic = false)
            val wrapped = PdfTextLayout.wrap(
                words = words,
                maxWidth = PAGE_WIDTH - 2 * MARGIN - indent,
                measure = { word ->
                    fonts.paint(style, word.bold, word.italic)
                        .measureText(word.text)
                },
                spaceWidth = paint.measureText(" "),
            )
            wrapped.forEach { lines += PdfLine(style, it) }
        }

        addWrapped(
            PdfLineStyle.TITLE,
            PdfTextLayout.wordsOf(
                listOf(ReadingSpan(writing.displayTitle, bold = true)),
            ),
        )
        writing.subtitle?.takeIf { it.isNotBlank() }?.let { subtitle ->
            addWrapped(
                PdfLineStyle.SUBTITLE,
                PdfTextLayout.wordsOf(
                    listOf(ReadingSpan(subtitle, italic = true)),
                ),
            )
        }
        val meta = buildList {
            add(writing.typeLabel)
            collectionName?.let { add(it) }
            add(
                DISPLAY_DATE.format(
                    Instant.ofEpochMilli(writing.createdAt).atZone(zoneId),
                ),
            )
            if (tagNames.isNotEmpty()) {
                add(tagNames.joinToString(", ") { "#$it" })
            }
        }.joinToString(" · ")
        addWrapped(
            PdfLineStyle.META,
            PdfTextLayout.wordsOf(listOf(ReadingSpan(meta))),
        )
        lines += PdfLine(PdfLineStyle.BLANK)
        lines += PdfLine(PdfLineStyle.RULE)
        lines += PdfLine(PdfLineStyle.BLANK)

        for (block in MarkdownRender.parse(writing.body)) {
            when (block) {
                is ReadingBlock.Heading -> addWrapped(
                    if (block.level == 1) {
                        PdfLineStyle.HEADING_1
                    } else {
                        PdfLineStyle.HEADING_2
                    },
                    PdfTextLayout.wordsOf(block.spans),
                )
                is ReadingBlock.Paragraph -> block.lines.forEach { spans ->
                    // Each stored line wraps on its own: a stanza's
                    // line breaks are never reflowed together.
                    addWrapped(
                        PdfLineStyle.BODY,
                        PdfTextLayout.wordsOf(spans),
                    )
                }
                is ReadingBlock.Quote -> block.lines.forEach { spans ->
                    addWrapped(
                        PdfLineStyle.QUOTE,
                        PdfTextLayout.wordsOf(spans),
                        indent = QUOTE_INDENT,
                    )
                }
                ReadingBlock.Rule -> lines += PdfLine(PdfLineStyle.RULE)
                is ReadingBlock.Blank -> repeat(block.count) {
                    lines += PdfLine(PdfLineStyle.BLANK)
                }
            }
        }
        return lines
    }

    private fun drawPage(
        canvas: Canvas,
        lines: List<PdfLine>,
        fonts: Fonts,
    ) {
        var y = MARGIN
        for (line in lines) {
            val height = lineHeight(line.style)
            when (line.style) {
                PdfLineStyle.BLANK -> Unit
                PdfLineStyle.RULE -> {
                    val paint = Paint().apply {
                        color = Color.rgb(0xB8, 0xAC, 0x9C)
                        strokeWidth = 0.7f
                    }
                    val ruleY = y + height / 2
                    canvas.drawLine(
                        MARGIN, ruleY, PAGE_WIDTH - MARGIN, ruleY, paint,
                    )
                }
                else -> {
                    var x = MARGIN +
                        if (line.style == PdfLineStyle.QUOTE) {
                            QUOTE_INDENT
                        } else {
                            0f
                        }
                    val baseline = y + textSize(line.style)
                    val spaceWidth = fonts
                        .paint(line.style, bold = false, italic = false)
                        .measureText(" ")
                    line.words.forEachIndexed { index, word ->
                        if (index > 0) x += spaceWidth
                        val paint = fonts.paint(
                            line.style, word.bold, word.italic,
                        )
                        canvas.drawText(word.text, x, baseline, paint)
                        x += paint.measureText(word.text)
                    }
                }
            }
            y += height
        }
    }

    private fun textSize(style: PdfLineStyle): Float = when (style) {
        PdfLineStyle.TITLE -> 22f
        PdfLineStyle.SUBTITLE -> 13f
        PdfLineStyle.META -> 9.5f
        PdfLineStyle.HEADING_1 -> 16f
        PdfLineStyle.HEADING_2 -> 13.5f
        PdfLineStyle.BODY, PdfLineStyle.QUOTE -> 11.5f
        PdfLineStyle.BLANK, PdfLineStyle.RULE -> 0f
    }

    private fun lineHeight(style: PdfLineStyle): Float = when (style) {
        PdfLineStyle.TITLE -> 28f
        PdfLineStyle.SUBTITLE -> 18f
        PdfLineStyle.META -> 14f
        PdfLineStyle.HEADING_1 -> 24f
        PdfLineStyle.HEADING_2 -> 20f
        PdfLineStyle.BODY, PdfLineStyle.QUOTE -> 17.5f
        PdfLineStyle.BLANK -> 9f
        PdfLineStyle.RULE -> 14f
    }

    /** Lora faces from the bundled fonts, serif fallback if missing. */
    private class Fonts(context: Context) {
        private val regular: Typeface =
            load(context, R.font.lora_400) ?: Typeface.SERIF
        private val bold: Typeface =
            load(context, R.font.lora_600)
                ?: Typeface.create(Typeface.SERIF, Typeface.BOLD)
        private val italic: Typeface =
            load(context, R.font.lora_italic_400)
                ?: Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        private val boldItalic: Typeface =
            Typeface.create(italic, Typeface.BOLD)

        fun paint(
            style: PdfLineStyle,
            bold: Boolean,
            italic: Boolean,
        ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = when {
                bold && italic -> boldItalic
                bold -> this@Fonts.bold
                italic -> this@Fonts.italic
                style == PdfLineStyle.TITLE ||
                    style == PdfLineStyle.HEADING_1 ||
                    style == PdfLineStyle.HEADING_2 -> this@Fonts.bold
                style == PdfLineStyle.SUBTITLE ||
                    style == PdfLineStyle.QUOTE -> this@Fonts.italic
                else -> regular
            }
            textSize = textSize(style)
            color = if (style == PdfLineStyle.META) {
                Color.rgb(0x6E, 0x64, 0x58)
            } else {
                Color.rgb(0x2B, 0x25, 0x20)
            }
        }

        private fun load(context: Context, resId: Int): Typeface? =
            runCatching {
                ResourcesCompat.getFont(context, resId)
            }.getOrNull()
    }

    private val DISPLAY_DATE: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMMM yyyy")
}
