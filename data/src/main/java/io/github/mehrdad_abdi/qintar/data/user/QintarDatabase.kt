package io.github.mehrdad_abdi.qintar.data.user

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * The user's data (DESIGN.md §7.5): the reading log, khatms, bookmarks and groups. File `qintar.db`,
 * separate from the bundled `quran.db`.
 *
 * This database must never be opened with a destructive-migration fallback: losing it loses the
 * user's history. Every version bump adds a [Migration] to [MIGRATIONS] and a migration test that
 * starts from the exported schema under `data/schemas/`.
 */
@Database(
    entities = [
        ReadEventEntity::class,
        ReadTallyEntity::class,
        KhatmEntity::class,
        BookmarkGroupEntity::class,
        BookmarkEntity::class,
    ],
    version = QintarDatabase.VERSION,
    exportSchema = true,
)
abstract class QintarDatabase : RoomDatabase() {

    abstract fun readLogDao(): ReadLogDao

    abstract fun khatmDao(): KhatmDao

    abstract fun bookmarkDao(): BookmarkDao

    companion object {
        const val VERSION = 2
        const val FILE_NAME = "qintar.db"

        /**
         * 1 → 2 (2.2.0): `khatm.count_from`, the day a khatm's running count starts again (owner,
         * 2026-12-09). Nullable, so every existing khatm keeps counting from its start.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE khatm ADD COLUMN count_from INTEGER")
            }
        }

        /** Every migration between released versions, oldest first. */
        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

        fun create(context: Context, name: String = FILE_NAME): QintarDatabase =
            Room.databaseBuilder(context.applicationContext, QintarDatabase::class.java, name)
                .addMigrations(*MIGRATIONS)
                .build()

        /** For tests. Same schema and foreign keys, nothing on disk. */
        fun inMemory(context: Context): QintarDatabase =
            Room.inMemoryDatabaseBuilder(context.applicationContext, QintarDatabase::class.java).build()
    }
}
