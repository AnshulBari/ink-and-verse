package me.anshulbari.inkandverse.ui.settings

import me.anshulbari.inkandverse.data.OpenTapDefault
import me.anshulbari.inkandverse.data.TextAlignment
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsStateTest {

    @Test
    fun `byte sizes read plainly at every scale`() {
        assertEquals("0 B", formatBytes(0))
        assertEquals("512 B", formatBytes(512))
        assertEquals("1 KB", formatBytes(1024))
        assertEquals("128 KB", formatBytes(128 * 1024))
        assertEquals("1.5 KB", formatBytes(1536))
        assertEquals("3.4 MB", formatBytes((3.4 * 1024 * 1024).toLong()))
        assertEquals("2 GB", formatBytes(2L * 1024 * 1024 * 1024))
    }

    @Test
    fun `counts line pluralises honestly`() {
        assertEquals(
            "0 pieces · 0 fragments · 0 collections",
            StorageInfo().countsLine,
        )
        assertEquals(
            "1 piece · 1 fragment · 1 collection",
            StorageInfo(writings = 1, fragments = 1, collections = 1)
                .countsLine,
        )
        assertEquals(
            "12 pieces · 3 fragments · 4 collections",
            StorageInfo(writings = 12, fragments = 3, collections = 4)
                .countsLine,
        )
    }

    @Test
    fun `choice labels say what happens`() {
        assertEquals(
            "Drafts edit, finished pieces read",
            OpenTapDefault.BY_STATUS.label(),
        )
        assertEquals("Always edit", OpenTapDefault.EDITOR.label())
        assertEquals("Always read", OpenTapDefault.READING.label())
        assertEquals("Start", TextAlignment.START.label())
        assertEquals("Center", TextAlignment.CENTER.label())
    }
}
