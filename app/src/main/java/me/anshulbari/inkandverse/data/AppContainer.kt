package me.anshulbari.inkandverse.data

import android.content.Context
import me.anshulbari.inkandverse.data.backup.BackupRepository
import me.anshulbari.inkandverse.data.local.InkVerseDatabase

/**
 * Manual dependency wiring for a one-person app: one database, the
 * repositories over it, and the preferences. No DI framework to keep
 * the build (and the APK) as small as the job allows.
 */
class AppContainer(context: Context) {

    val database: InkVerseDatabase by lazy {
        InkVerseDatabase.create(context.applicationContext)
    }

    val themePreferences = ThemePreferences(context)
    val appPreferences = AppPreferences(context)

    val tagRepository: TagRepository by lazy {
        TagRepository(database.tagDao())
    }

    val writingRepository: WritingRepository by lazy {
        WritingRepository(database.writingDao(), tagRepository)
    }

    val collectionRepository: CollectionRepository by lazy {
        CollectionRepository(database.collectionDao())
    }

    val fragmentRepository: FragmentRepository by lazy {
        FragmentRepository(database, writingRepository, tagRepository)
    }

    val rememberedLineRepository: RememberedLineRepository by lazy {
        RememberedLineRepository(database.rememberedLineDao())
    }

    val backupRepository: BackupRepository by lazy {
        BackupRepository(database, appPreferences, themePreferences)
    }

    val searchRepository: SearchRepository by lazy {
        SearchRepository(database.searchDao())
    }
}
