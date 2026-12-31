package me.anshulbari.inkandverse.ui.editor

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownLiteTest {

    @Test
    fun `bold wraps the selection and keeps it selected`() {
        val edit = MarkdownLite.apply(MarkdownAction.BOLD, "a quiet word", 2, 7)
        assertEquals("a **quiet** word", edit.text)
        assertEquals(4, edit.selectionStart)
        assertEquals(9, edit.selectionEnd)
    }

    @Test
    fun `bold toggles off again`() {
        val edit = MarkdownLite.apply(MarkdownAction.BOLD, "a **quiet** word", 4, 9)
        assertEquals("a quiet word", edit.text)
        assertEquals(2, edit.selectionStart)
        assertEquals(7, edit.selectionEnd)
    }

    @Test
    fun `italic does not strip one star from bold`() {
        val edit = MarkdownLite.apply(MarkdownAction.ITALIC, "**quiet**", 2, 7)
        assertEquals("***quiet***", edit.text)
    }

    @Test
    fun `empty selection places the cursor between markers`() {
        val edit = MarkdownLite.apply(MarkdownAction.ITALIC, "ab", 1, 1)
        assertEquals("a**b", edit.text)
        assertEquals(2, edit.selectionStart)
        assertEquals(2, edit.selectionEnd)
    }

    @Test
    fun `quote prefixes every touched line and toggles`() {
        val quoted = MarkdownLite.apply(
            MarkdownAction.QUOTE,
            "first\nsecond\nthird",
            2,
            9,
        )
        assertEquals("> first\n> second\nthird", quoted.text)

        val unquoted = MarkdownLite.apply(
            MarkdownAction.QUOTE,
            quoted.text,
            quoted.selectionStart,
            quoted.selectionEnd,
        )
        assertEquals("first\nsecond\nthird", unquoted.text)
    }

    @Test
    fun `rule lands on its own lines with blank lines around`() {
        val mid = MarkdownLite.apply(MarkdownAction.RULE, "above below", 5, 5)
        assertEquals("above\n\n---\n\n below", mid.text)

        val atEnd = MarkdownLite.apply(MarkdownAction.RULE, "above", 5, 5)
        assertEquals("above\n\n---\n", atEnd.text)

        val empty = MarkdownLite.apply(MarkdownAction.RULE, "", 0, 0)
        assertEquals("---\n", empty.text)
    }

    @Test
    fun `save indicator follows the spec wording`() {
        val zone = ZoneId.of("Asia/Calcutta")
        val at = LocalDateTime.of(2026, 12, 23, 21, 43)
            .atZone(zone).toInstant().toEpochMilli()
        assertEquals("Saved · 21:43", saveIndicatorText(SaveState.Saved(at), zone))
        assertEquals("Saving…", saveIndicatorText(SaveState.Saving, zone))
        assertEquals("Unsaved", saveIndicatorText(SaveState.Unsaved, zone))
        assertEquals("Not saved", saveIndicatorText(SaveState.Failed("x"), zone))
    }

    @Test
    fun `counts are grouped and singular-aware`() {
        assertEquals("1 word · 1 character", countsText(1, 1))
        assertEquals("1,240 words · 7,893 characters", countsText(1240, 7893))
        assertEquals("0 words · 0 characters", countsText(0, 0))
    }

    @Test
    fun `compact chrome shortens save indicator and counts`() {
        val zone = ZoneId.of("Asia/Calcutta")
        val at = LocalDateTime.of(2026, 12, 23, 21, 43)
            .atZone(zone).toInstant().toEpochMilli()
        assertEquals(
            "Saved",
            saveIndicatorText(SaveState.Saved(at), zone, compact = true),
        )
        assertEquals("1,240 words", countsText(1240, 7893, compact = true))
    }
}
