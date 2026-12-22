package org.pulse.launcher.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.concurrent.Executors

@Database(
    entities = [
        FavoriteAppEntity::class,
        HiddenAppEntity::class,
        RecentAppEntity::class,
        CustomShortcutEntity::class,
        AppCustomizationEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class PulseDatabase : RoomDatabase() {

    abstract fun launcherDao(): LauncherDao

    companion object {
        @Volatile
        private var INSTANCE: PulseDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_shortcuts_packageName ON custom_shortcuts(packageName)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_shortcuts_isDock_slotIndex ON custom_shortcuts(isDock, slotIndex)")
            }
        }

        fun getInstance(context: Context): PulseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PulseDatabase::class.java,
                    "pulse_launcher.db"
                )
                    .addMigrations(MIGRATION_3_4)
                    .setJournalMode(JournalMode.TRUNCATE)
                    .setQueryExecutor(Executors.newSingleThreadExecutor())
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            try {
                                db.execSQL("PRAGMA cache_size = -256")
                            } catch (_: Throwable) {}
                        }
                    })
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
