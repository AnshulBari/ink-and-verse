package me.anshulbari.inkandverse.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import org.mockito.Mockito

/**
 * An in-memory database running the real SQLite engine on the host JVM
 * (bundled driver), so DAO tests exercise actual SQL — FTS, foreign
 * keys, triggers — without an emulator. The seed callback is included
 * so tests see the same first-run state as the app.
 */
fun testDatabase(): InkVerseDatabase =
    Room.inMemoryDatabaseBuilder(mockContext(), InkVerseDatabase::class.java)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .allowMainThreadQueries()
        .addCallback(InkVerseDatabase.Companion.SeedCallback())
        .build()

/**
 * Room's Android builder wants a Context even for an in-memory database
 * with an explicit driver; nothing in that path touches the filesystem.
 */
private fun mockContext(): Context {
    val context = Mockito.mock(Context::class.java)
    Mockito.`when`(context.applicationContext).thenReturn(context)
    Mockito.`when`(context.packageName).thenReturn("me.anshulbari.inkandverse")
    return context
}
