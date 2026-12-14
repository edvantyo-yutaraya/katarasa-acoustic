package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        StageEntity::class,
        SongRequestEntity::class,
        RepertoireSongEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class KatarasaDatabase : RoomDatabase() {
    abstract fun katarasaDao(): KatarasaDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE song_requests ADD COLUMN source TEXT NOT NULL DEFAULT 'guest'")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stage_sessions ADD COLUMN artistGenre TEXT NOT NULL DEFAULT 'Acoustic • Indie Pop'")
                db.execSQL("ALTER TABLE stage_sessions ADD COLUMN artistBio TEXT NOT NULL DEFAULT 'Membawakan lagu-lagu akustik hangat dan aransemen santai untuk menemani malam kamu di Katarasa.'")
                db.execSQL("ALTER TABLE stage_sessions ADD COLUMN performDate TEXT NOT NULL DEFAULT 'Jumat, 14 Desember 2026'")
                db.execSQL("ALTER TABLE stage_sessions ADD COLUMN performTime TEXT NOT NULL DEFAULT '20:00 - 23:00 WIB'")
                db.execSQL("ALTER TABLE stage_sessions ADD COLUMN artistImagePath TEXT")
                db.execSQL("ALTER TABLE stage_sessions ADD COLUMN sawerRecipient TEXT NOT NULL DEFAULT 'Katarasa Acoustic'")
                db.execSQL("ALTER TABLE stage_sessions ADD COLUMN sawerMessage TEXT NOT NULL DEFAULT 'Scan barcode QRIS di bawah ini untuk memberikan saweran & dukungan kepada musisi malam ini.'")
                db.execSQL("ALTER TABLE stage_sessions ADD COLUMN qrisImagePath TEXT")
            }
        }

        @Volatile
        private var INSTANCE: KatarasaDatabase? = null

        fun getInstance(context: Context): KatarasaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KatarasaDatabase::class.java,
                    "katarasa_live.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
